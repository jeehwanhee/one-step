package com.jeepark.onestep.ui.park

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBorder

// 공원 가장자리에 떠 있는 둥근 버튼들.

/** 동물 목록을 여는 발바닥 버튼. */
@Composable
fun FindAnimalButton(onClick: () -> Unit, modifier: Modifier = Modifier) =
    ParkButton(Icons.Default.Pets, "동물 찾기", onClick, modifier)

/** 공원만 크게 보기와 원래대로 돌아오기. */
@Composable
fun FullScreenButton(isFullScreen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) =
    ParkButton(
        icon = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
        description = if (isFullScreen) "전체 화면 끝내기" else "전체 화면으로 보기",
        onClick = onClick,
        modifier = modifier,
    )

@Composable
fun ZoomButtons(park: ParkState, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ParkButton(Icons.Default.Add, "확대", park::zoomIn, isEnabled = park.canZoomIn)
        ParkButton(Icons.Default.Remove, "축소", park::zoomOut, isEnabled = park.canZoomOut)
    }
}

@Composable
private fun ParkButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = isEnabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = CreamSurface,
            contentColor = PrimaryGreen,
            disabledContainerColor = CreamSurface,
            disabledContentColor = MutedText.copy(alpha = 0.4f),
        ),
        modifier = modifier
            .size(48.dp)
            .flatShadow(CircleShape, SecondaryBorder, 3.dp)
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(24.dp))
    }
}
