package com.jeepark.onestep.ui.park

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.AnimalZone
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.SecondaryBorder

/**
 * 메인 화면의 넓은 공원. 끌어서 둘러보고, 동물을 눌러 고르고, 길게 눌러 옮긴다.
 * 고른 동물의 카드와 동물 목록은 화면(MainScreen)이 [park]의 상태를 보고 그린다.
 */
@Composable
fun ParkView(park: ParkState, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    val images = remember { ParkImages() }
    var clock by remember { mutableFloatStateOf(0f) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // 큰 태블릿에서도 지도 밖이 보이지 않도록, 화면이 지도보다 크면 지도를 늘린다
    val scale = maxOf(density, size.width / ParkMap.WIDTH, size.height / ParkMap.HEIGHT)

    LaunchedEffect(size, scale) {
        if (size != IntSize.Zero) park.resize(ParkViewport(size.width / scale, size.height / scale))
    }
    LaunchedEffect(park) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                // 앱이 잠시 멈췄다 돌아와도 동물이 순간이동하지 않게 한 프레임의 길이를 제한한다
                val seconds = ((now - last) / 1_000_000_000f).coerceAtMost(MAX_FRAME_SECONDS)
                last = now
                clock += seconds
                park.tick(seconds)
            }
        }
    }

    Box(modifier = modifier.onSizeChanged { size = it }) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "공원. 동물 찾기 버튼으로 동물을 만날 수 있어요" }
                .pointerInput(park, scale) {
                    detectParkGestures(park, scale) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
                }
        ) {
            park.viewport?.let { drawPark(images, park, it, scale, clock) }
        }

        if (park.isMinimapVisible) {
            Minimap(images, park, Modifier.align(Alignment.TopEnd).padding(12.dp))
        }

        val hint by remember(park) { derivedStateOf { park.held?.let(::dropHint) } }
        hint?.let { DropHint(it, Modifier.align(Alignment.TopCenter).padding(top = 16.dp)) }
    }
}

@Composable
private fun DropHint(text: String, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = HeadingText,
        modifier = modifier
            .flatShadow(shape, SecondaryBorder, 2.dp)
            .background(CreamSurface, shape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun Minimap(images: ParkImages, park: ParkState, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Canvas(
        modifier = modifier
            .size(width = 96.dp, height = 160.dp)
            .clip(shape)
            .border(3.dp, CreamSurface, shape)
    ) {
        val ratio = size.width / ParkMap.WIDTH
        drawImage(images.ground, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
        park.residents.forEach {
            val center = Offset(it.position.x * ratio, it.position.y * ratio)
            drawCircle(Color.White, 4.dp.toPx(), center)
            drawCircle(AmberText, 3.dp.toPx(), center)
        }
        park.viewport?.let {
            drawRect(
                color = Color.White,
                topLeft = Offset(park.camera.x * ratio, park.camera.y * ratio),
                size = Size(it.width * ratio, it.height * ratio),
                style = Stroke(2.dp.toPx()),
            )
        }
    }
}

private fun dropHint(resident: ParkResident): String =
    if (ParkMap.canStand(resident.animal.zone, resident.position)) "놓으면 여기서 놀아요"
    else homeHint(resident.animal)

/** 살 수 없는 곳으로 끌고 갔을 때의 안내. 예: "돌고래는 바다에서 놀아요" */
internal fun homeHint(animal: Animal): String {
    val place = when (animal.zone) {
        AnimalZone.LAND -> "땅에서"
        AnimalZone.SEA -> "바다에서"
        AnimalZone.SKY -> "공원 안에서"
        AnimalZone.LAND_AND_POND -> "땅과 연못에서"
    }
    val hasFinalConsonant = (animal.name.last() - '가') % 28 != 0
    return "${animal.name}${if (hasFinalConsonant) "은" else "는"} $place 놀아요"
}

private const val MAX_FRAME_SECONDS = 0.05f
