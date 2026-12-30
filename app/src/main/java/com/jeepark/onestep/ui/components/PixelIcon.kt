package com.jeepark.onestep.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/** 한 가지 색으로 그리는 작은 픽셀 그림. 'X'가 칠한 칸이다. */
class PixelPattern(vararg val rows: String) {
    val columns: Int = rows.maxOf { it.length }
}

/** [pattern]을 한 칸이 [cell] 크기가 되게 그린다. 뜻은 옆의 글자나 바깥 버튼이 알려 준다. */
@Composable
fun PixelIcon(pattern: PixelPattern, tint: Color, cell: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = cell * pattern.columns, height = cell * pattern.rows.size)) {
        // 칸의 경계를 화면 픽셀에 맞춰야 칸 사이에 가는 틈이 생기지 않는다
        fun edge(index: Int): Float = (index * cell.toPx()).roundToInt().toFloat()
        pattern.rows.forEachIndexed { row, cells ->
            cells.forEachIndexed { column, mark ->
                if (mark == 'X') {
                    val topLeft = Offset(edge(column), edge(row))
                    drawRect(tint, topLeft, Size(edge(column + 1) - topLeft.x, edge(row + 1) - topLeft.y))
                }
            }
        }
    }
}

/** 네 모서리를 [step]만큼 한 칸씩 파낸, 픽셀 그림 같은 사각형. */
class PixelCornerShape(private val step: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val notch = with(density) { step.toPx() }
        val path = Path().apply {
            addRect(Rect(notch, 0f, size.width - notch, notch))
            addRect(Rect(0f, notch, size.width, size.height - notch))
            addRect(Rect(notch, size.height - notch, size.width - notch, size.height))
        }
        return Outline.Generic(path)
    }
}
