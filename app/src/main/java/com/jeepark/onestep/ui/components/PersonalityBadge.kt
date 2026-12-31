package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.Personality
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.SecondaryBorder

private val Gold = Color(0xFFF2B93B)
private val DashColor = Color(0xFFCDBF9F)

/** 친구의 성격 이름표. 드문 성격은 금색이다. */
@Composable
fun PersonalityBadge(personality: Personality, modifier: Modifier = Modifier) {
    Text(
        personality.label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = personality.textColor,
        maxLines = 1,
        modifier = modifier
            .background(personality.badgeColor, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 3.dp)
    )
}

/** 도감에서 성격마다 정해진 칸. 아직 못 만난 성격은 점선 테두리에 물음표만 보인다. */
@Composable
fun PersonalitySlot(personality: Personality, isMet: Boolean, modifier: Modifier = Modifier) {
    val look = if (isMet) Modifier.background(personality.badgeColor, RoundedCornerShape(50)) else Modifier.dashedBorder()
    Box(modifier.then(look).heightIn(min = 24.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            if (isMet) personality.label else "?",
            autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
            fontWeight = FontWeight.Bold,
            color = if (isMet) personality.textColor else MutedText,
            maxLines = 1,
            softWrap = false,
            modifier = if (isMet) Modifier else Modifier.semantics { contentDescription = "아직 못 만난 성격" }
        )
    }
}

private val Personality.badgeColor: Color get() = if (isRare) Gold else SecondaryBorder

private val Personality.textColor: Color get() = if (isRare) HeadingText else MutedText

private fun Modifier.dashedBorder(): Modifier = drawBehind {
    val line = 1.dp.toPx()
    val dash = 3.dp.toPx()
    drawRoundRect(
        color = DashColor,
        topLeft = Offset(line / 2, line / 2),
        size = Size(size.width - line, size.height - line),
        cornerRadius = CornerRadius(size.height / 2),
        style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}
