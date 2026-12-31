package com.jeepark.onestep.ui.park

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamSurface
import java.time.LocalTime

/**
 * 메인 화면의 넓은 공원. 끌어서 둘러보고, 두 손가락으로 확대·축소하고, 동물을 눌러 고르고, 길게 눌러 옮긴다.
 * 배경은 [now]가 알려 주는 폰 시계에 맞춰 낮·저녁·밤으로 바뀐다.
 * 고른 동물의 카드와 동물 목록은 화면(MainScreen)이 [park]의 상태를 보고 그린다.
 *
 * @param onPetPlaced 동물을 끌어다 놓으면 그 동물의 id와 자리(지도 좌표)를 알린다.
 */
@Composable
fun ParkView(
    park: ParkState,
    modifier: Modifier = Modifier,
    onPetPlaced: (petId: String, x: Float, y: Float) -> Unit = { _, _, _ -> },
    now: () -> LocalTime = LocalTime::now,
) {
    val currentOnPetPlaced by rememberUpdatedState(onPetPlaced)
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    var time by remember { mutableStateOf(ParkTime.at(now())) }
    val images = remember(time) { ParkImages(time) }
    var clock by remember { mutableFloatStateOf(0f) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(size, density) {
        if (size != IntSize.Zero) park.resize(ParkViewport(size.width / density, size.height / density))
    }
    LaunchedEffect(park) {
        var last = withFrameNanos { it }
        var secondsSinceTimeCheck = 0f
        while (true) {
            withFrameNanos { frame ->
                // 앱이 잠시 멈췄다 돌아와도 동물이 순간이동하지 않게 한 프레임의 길이를 제한한다
                val seconds = ((frame - last) / 1_000_000_000f).coerceAtMost(MAX_FRAME_SECONDS)
                last = frame
                clock += seconds
                park.tick(seconds)
                secondsSinceTimeCheck += seconds
                if (secondsSinceTimeCheck >= TIME_CHECK_SECONDS) {
                    secondsSinceTimeCheck = 0f
                    time = ParkTime.at(now())
                }
            }
        }
    }

    Box(modifier = modifier.onSizeChanged { size = it }) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "공원. 동물 찾기 버튼으로 동물을 만날 수 있어요" }
                .pointerInput(park, density) {
                    detectParkGestures(
                        park = park,
                        density = density,
                        onLift = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                        onPlace = { currentOnPetPlaced(it.petId, it.spot.x, it.spot.y) },
                    )
                }
        ) {
            park.viewport?.let { drawPark(images, park, it, density * park.zoom, clock) }
        }

        AnimalSpeech(park, size)

        if (park.isMinimapVisible) {
            Minimap(images, park, Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(12.dp))
        }
    }
}

/** 고른 동물 머리 위의 말풍선. 동물이 화면 밖에 있으면(그 동물에게 가는 중 등) 보이지 않는다. */
@Composable
private fun AnimalSpeech(park: ParkState, size: IntSize) {
    val speech = park.speech ?: return
    val resident = park.residents.firstOrNull { it.id == park.selected?.id } ?: return
    val scale = LocalDensity.current.density * park.zoom
    val head = (resident.position - MapPoint(0f, resident.altitude + resident.height + resident.friend.hatRise * resident.pixelSize) - park.camera) * scale
    if (head.x !in 0f..size.width.toFloat() || head.y !in 0f..size.height.toFloat()) return
    val slideStart = with(LocalDensity.current) { 12.dp.toPx() }

    SpeechBubble(
        text = speech.text,
        anchorCenterX = head.x,
        anchorTopY = head.y,
        containerWidthPx = size.width.toFloat(),
        alpha = { speech.alpha },
        slideY = { speech.slide * slideStart },
    )
}

@Composable
private fun Minimap(images: ParkImages, park: ParkState, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Canvas(
        modifier = modifier
            .size(width = 96.dp, height = 176.dp)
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

private const val TIME_CHECK_SECONDS = 1f
private const val MAX_FRAME_SECONDS = 0.05f
