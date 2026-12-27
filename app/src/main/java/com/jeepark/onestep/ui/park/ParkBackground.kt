package com.jeepark.onestep.ui.park

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.animal.AnimalIds
import com.jeepark.onestep.ui.animal.AnimalRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// 앱을 켤 때마다 자리 하나가 무작위로 골라진다 (자리 데이터는 ParkLayouts.kt)
private val chickPlacement = CHICK_PLACEMENTS.random()

// ===== 공원 배경 Canvas =====
// 장면 그리기는 ParkScenery.kt, 말풍선은 SpeechBubble.kt. 여기서는 병아리의 자리·탭·애니메이션 상태를 다룬다.

/**
 * @param bottomInset 아래쪽에서 버튼 등이 덮는 높이. 장면과 병아리는 이 위쪽에만 배치하고, 이 영역은 잔디만 이어진다.
 */
@Composable
internal fun ParkBackground(tier: Int, modifier: Modifier = Modifier, bottomInset: Dp = 0.dp) {
    val density = LocalDensity.current
    val insetPx = with(density) { bottomInset.toPx() }
    val chick = requireNotNull(AnimalRegistry.get(AnimalIds.CHICK))
    val pxSz = with(density) { SPRITE_PIXEL.dp.toPx() }
    val chickW = chick.sprite.width * pxSz
    val chickH = chick.sprite.height * pxSz

    var canvasSize    by remember { mutableStateOf(Size.Zero) }
    var isTalking     by remember { mutableStateOf(false) }
    var bubbleText    by remember { mutableStateOf("") }
    var tapTrigger    by remember { mutableStateOf(0) }
    var lastTapTime   by remember { mutableStateOf(0L) }
    val bounceY       = remember { Animatable(0f) }
    val bubbleAlpha   = remember { Animatable(0f) }
    val bubbleSlideY  = remember { Animatable(0f) }
    val bouncePeak    = with(density) { 12.dp.toPx() }
    val slideStartPx  = with(density) { 12.dp.toPx() }

    LaunchedEffect(tapTrigger) {
        if (tapTrigger == 0) return@LaunchedEffect
        val triggered = tapTrigger
        bounceY.snapTo(0f)
        bubbleAlpha.snapTo(0f)
        bubbleSlideY.snapTo(slideStartPx)

        launch {
            bounceY.animateTo(-bouncePeak, animationSpec = tween(120))
            bounceY.animateTo(0f, animationSpec = spring(dampingRatio = 0.5f))
        }
        launch { bubbleSlideY.animateTo(0f, animationSpec = tween(220)) }
        bubbleAlpha.animateTo(1f, animationSpec = tween(220))

        delay(2000)
        if (tapTrigger == triggered) {
            bubbleAlpha.animateTo(0f, animationSpec = tween(180))
            if (tapTrigger == triggered) isTalking = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    canvasSize = Size(it.size.width.toFloat(), it.size.height.toFloat())
                }
                .pointerInput(insetPx) {
                    detectTapGestures { offset ->
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 1000L) return@detectTapGestures
                        val w = size.width.toFloat()
                        val h = size.height.toFloat() - insetPx
                        val xPx = w * chickPlacement.x
                        val yPx = animalTopY(chickPlacement, h, chickH)
                        if (offset.x in xPx..(xPx + chickW) && offset.y in yPx..(yPx + chickH)) {
                            lastTapTime = now
                            isTalking   = true
                            bubbleText  = chick.messages.random()
                            tapTrigger += 1
                        }
                    }
                }
        ) {
            val sceneH = size.height - insetPx
            drawParkScenery(tier, density, sceneH)

            // 병아리 그리기 (탭하면 점프)
            val xPx = size.width * chickPlacement.x
            val yPx = animalTopY(chickPlacement, sceneH, chickH) + bounceY.value
            drawImage(
                image = chick.sprite.image,
                dstOffset = IntOffset(xPx.roundToInt(), yPx.roundToInt()),
                dstSize = IntSize(chickW.roundToInt(), chickH.roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }

        // 말풍선 오버레이
        if (isTalking && canvasSize.width > 0f) {
            SpeechBubble(
                text             = bubbleText,
                anchorCenterX    = canvasSize.width * chickPlacement.x + chickW / 2f,
                anchorTopY       = animalTopY(chickPlacement, canvasSize.height - insetPx, chickH) + bounceY.value,
                containerWidthPx = canvasSize.width,
                alpha            = { bubbleAlpha.value },
                slideY           = { bubbleSlideY.value },
            )
        }
    }
}
