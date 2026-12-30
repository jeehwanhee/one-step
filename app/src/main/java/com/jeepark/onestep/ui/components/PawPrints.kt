package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamSurface

private val PAW_PRINTS = PixelPattern(
    "..........XX.XX..",
    "..........XX.XX..",
    "........XX.....XX",
    "........XX.XXX.XX",
    "..........XXXXX..",
    ".........XXXXXXX.",
    ".........XXXXXXX.",
    "..XX.XX...XX.XX..",
    "..XX.XX..........",
    "XX.....XX........",
    "XX.XXX.XX........",
    "..XXXXX..........",
    ".XXXXXXX.........",
    ".XXXXXXX.........",
    "..XX.XX..........",
)

/** 재화인 발자국 그림. */
@Composable
fun PawPrintIcon(cell: Dp, modifier: Modifier = Modifier) = PixelIcon(PAW_PRINTS, AmberText, cell, modifier)

/** 화면 오른쪽 위에 보여 주는, 지금 가진 발자국 수. */
@Composable
fun PawPrintCount(count: Int, modifier: Modifier = Modifier, backgroundColor: Color = CreamSurface) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(50))
            .heightIn(min = 40.dp)
            .padding(horizontal = 12.dp)
            .clearAndSetSemantics { contentDescription = "발자국 ${count}개" }
    ) {
        PawPrintIcon(cell = 1.4.dp)
        Text("$count", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AmberText)
    }
}

/** 퀘스트를 끝내면 받는 발자국. 퀘스트 카드마다 같은 말로 적는다. */
fun pawPrintReward(count: Int): String = "+$count 발자국"
