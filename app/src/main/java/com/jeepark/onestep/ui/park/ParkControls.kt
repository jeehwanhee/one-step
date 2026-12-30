package com.jeepark.onestep.ui.park

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.components.PixelCornerShape
import com.jeepark.onestep.ui.components.PixelIcon
import com.jeepark.onestep.ui.components.PixelPattern
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen

// 공원 가장자리에 떠 있는 버튼들. 공원 그림에 어울리게 픽셀로 그린다.

/** 동물 목록을 여는 발바닥 버튼. */
@Composable
fun FindAnimalButton(onClick: () -> Unit, modifier: Modifier = Modifier) =
    ParkButton(PAW, "동물 찾기", onClick, modifier, cell = 2.5.dp)

/** 공원만 크게 보기와 원래대로 돌아오기. */
@Composable
fun FullScreenButton(isFullScreen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) =
    ParkButton(
        icon = if (isFullScreen) SHRINK else EXPAND,
        description = if (isFullScreen) "전체 화면 끝내기" else "전체 화면으로 보기",
        onClick = onClick,
        modifier = modifier,
    )

@Composable
fun ZoomButtons(park: ParkState, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ParkButton(PLUS, "확대", park::zoomIn, isEnabled = park.canZoomIn)
        ParkButton(MINUS, "축소", park::zoomOut, isEnabled = park.canZoomOut)
    }
}

@Composable
private fun ParkButton(
    icon: PixelPattern,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    cell: Dp = 3.dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .flatShadow(ButtonPlate, ButtonPlateShadow, 3.dp)
            .clip(ButtonPlate)
            .background(CreamSurface)
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        PixelIcon(icon, tint = if (isEnabled) PrimaryGreen else MutedText.copy(alpha = 0.4f), cell = cell)
    }
}

private val ButtonPlate = PixelCornerShape(3.dp)
private val ButtonPlateShadow = Color(0xFFD9C9A3)

private val EXPAND = PixelPattern(
    "XXX..XXX",
    "XX....XX",
    "X......X",
    "........",
    "........",
    "X......X",
    "XX....XX",
    "XXX..XXX",
)
private val SHRINK = PixelPattern(
    "..X..X..",
    ".XX..XX.",
    "XXX..XXX",
    "........",
    "........",
    "XXX..XXX",
    ".XX..XX.",
    "..X..X..",
)
private val PLUS = PixelPattern(
    "...XX...",
    "...XX...",
    "...XX...",
    "XXXXXXXX",
    "XXXXXXXX",
    "...XX...",
    "...XX...",
    "...XX...",
)
private val MINUS = PixelPattern(
    "XXXXXXXX",
    "XXXXXXXX",
)
private val PAW = PixelPattern(
    "...XX..XX...",
    "...XX..XX...",
    "XX.XX..XX.XX",
    "XX........XX",
    "XX..XXXX..XX",
    "...XXXXXX...",
    "..XXXXXXXX..",
    "..XXXXXXXX..",
    "...XX..XX...",
)
