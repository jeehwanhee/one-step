package com.jeepark.onestep.ui.park

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.animal.PixelSprite
import com.jeepark.onestep.ui.animal.loadSprite
import java.time.LocalTime

// 새 친구를 만나는 풀밭. 공원과 같은 나무·꽃을 쓰고, 공원처럼 폰 시계에 맞춰 색이 바뀐다.

/** 누군가 숨어 있는 덤불. */
internal val BushSprite: PixelSprite by lazy { loadSprite("scenes/bush.png") }

private class MeadowImages(val time: ParkTime) {
    val tree: ImageBitmap = paintTree(time).toImage()
    val flowers: ImageBitmap = paintFlowers(time).toImage()

    /** 낮 기준 색 [day]를 이 시간대의 색으로. */
    fun color(day: Int): Color = Color(0xFF000000L or (time.colors[day] ?: day).toLong())
}

@Composable
internal fun Meadow(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val images = remember { MeadowImages(ParkTime.at(LocalTime.now())) }
    Box(modifier.clip(RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(images.color(GRASS))
            drawRect(images.color(FOREST_FLOOR), size = Size(size.width, FOREST_DEPTH.dp.toPx()))
            TREES.forEach { (x, bottom) ->
                val left = size.width * x - ParkMap.TREE_WIDTH.dp.toPx() / 2
                drawPixels(images.tree, left, (bottom - ParkMap.TREE_HEIGHT).dp.toPx())
            }
            FLOWERS.forEach { (x, y) -> drawPixels(images.flowers, size.width * x, size.height * y) }
        }
        content()
    }
}

/** 공원 그림을 공원에서와 같은 크기로 그린다. */
private fun DrawScope.drawPixels(image: ImageBitmap, left: Float, top: Float) {
    val cell = ART_CELL.dp.toPx()
    drawImage(
        image = image,
        dstOffset = IntOffset(left.toInt(), top.toInt()),
        dstSize = IntSize((image.width * cell).toInt(), (image.height * cell).toInt()),
        filterQuality = FilterQuality.None,
    )
}

private const val GRASS = 0x6EB04A
private const val FOREST_FLOOR = 0x5FA641
private const val FOREST_DEPTH = 110

// 나무: 가운데의 가로 위치(너비에 대한 비율), 밑동의 세로 위치(dp)
private val TREES = listOf(0.17f to 116f, 0.5f to 76f, 0.83f to 104f)

// 꽃: 왼쪽 위의 위치(너비·높이에 대한 비율)
private val FLOWERS = listOf(0.83f to 0.38f, 0.09f to 0.82f, 0.80f to 0.86f)

/** 나무 없이 풀만 있는 작은 풀밭. */
@Composable
internal fun GrassPatch(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.clip(RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = ART_CELL.dp.toPx()
            drawRect(Color(0xFF000000L or GRASS.toLong()))
            TUFTS.forEach { (x, y) ->
                val left = size.width * x
                val top = size.height * y
                drawRect(TUFT_COLOR, Offset(left, top), Size(cell, cell * 2))
                drawRect(TUFT_COLOR, Offset(left + cell * 2, top + cell), Size(cell, cell))
            }
        }
        content()
    }
}

private val TUFT_COLOR = Color(0xFF4F9438)

// 풀: 왼쪽 위의 위치(너비·높이에 대한 비율)
private val TUFTS = listOf(0.09f to 0.15f, 0.19f to 0.78f, 0.82f to 0.18f, 0.90f to 0.72f, 0.69f to 0.86f, 0.33f to 0.10f)
