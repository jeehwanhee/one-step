package com.jeepark.onestep.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
// 글꼴은 모든 화면에서 기기 기본 글꼴을 쓴다.

// color를 지정하지 않으면 Unspecified가 되어, 이 스타일을 쓰는 Text/Button의 contentColor를
// 그대로 따른다 — 버튼마다 textColor 파라미터가 실제로 반영되도록 하기 위함.
val text_Bold_28 = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
)

val text_Bold_24 = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
)

val text_Bold_20 = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
)

val text_Bold_18 = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
)

val text_Bold_16 = TextStyle(
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
)

val text_regular_20 = TextStyle(
    fontSize = 20.sp,
)

val text_regular_16 = TextStyle(
    fontSize = 16.sp,
)

val text_regular_14 = TextStyle(
    fontSize = 14.sp,
)

val text_regular_12 = TextStyle(
    fontSize = 12.sp,
)

val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
)
