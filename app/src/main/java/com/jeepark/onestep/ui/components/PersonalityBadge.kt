package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.Personality
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.SecondaryBorder

private val Gold = Color(0xFFF2B93B)

/** 친구의 성격 이름표. 드문 성격은 금색이다. */
@Composable
fun PersonalityBadge(personality: Personality, modifier: Modifier = Modifier) {
    Text(
        personality.label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = if (personality.isRare) HeadingText else MutedText,
        maxLines = 1,
        modifier = modifier
            .background(if (personality.isRare) Gold else SecondaryBorder, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 3.dp)
    )
}
