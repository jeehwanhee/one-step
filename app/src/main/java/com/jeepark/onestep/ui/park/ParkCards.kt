package com.jeepark.onestep.ui.park

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.PixelAnimalRenderer
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.SecondaryBorder

// 공원 위에 뜨는 카드들: 고른 동물과 놀기, 동물 찾기.

private val ItemShape = RoundedCornerShape(16.dp)

/** 동물을 눌렀을 때 아래에 열리는 카드. */
@Composable
fun AnimalCard(park: ParkState, animal: Animal, modifier: Modifier = Modifier) {
    FlatCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(animal.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HeadingText)
                Text(
                    animal.profile.personality,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MutedText,
                    modifier = Modifier
                        .background(SecondaryBackground, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
            Text(
                "\"${park.line}\"",
                fontSize = 14.sp,
                color = HeadingText,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayButton("쓰다듬기", Icons.Default.Favorite, Modifier.weight(1f)) { park.pet() }
                PlayButton("간식 주기", Icons.Default.Cookie, Modifier.weight(1f)) { park.giveSnack() }
                PlayButton("말 걸기", Icons.Default.ChatBubble, Modifier.weight(1f)) { park.talk() }
            }
        }
    }
}

@Composable
private fun PlayButton(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ItemShape,
        color = SecondaryBackground,
        border = BorderStroke(1.dp, SecondaryBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(24.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = HeadingText)
        }
    }
}

/** 동물 목록을 여는 발바닥 버튼. */
@Composable
fun FindAnimalButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = CreamSurface, contentColor = PrimaryGreen),
        modifier = modifier
            .size(48.dp)
            .flatShadow(CircleShape, SecondaryBorder, 3.dp)
    ) {
        Icon(Icons.Default.Pets, contentDescription = "동물 찾기", modifier = Modifier.size(24.dp))
    }
}

/** 공원에 있는 동물과 지금 있는 곳. 누르면 그 동물에게 간다. */
@Composable
fun AnimalListCard(park: ParkState, modifier: Modifier = Modifier) {
    // 동물이 계속 움직이므로, 목록을 연 순간의 위치로 고정한다
    val residents = remember(park) { park.residents }
    FlatCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text("누구를 만나러 갈까요?", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HeadingText)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                residents.forEach { AnimalRow(it) { park.select(it.id) } }
            }
        }
    }
}

@Composable
private fun AnimalRow(resident: ParkResident, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = ItemShape, color = SecondaryBackground, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Canvas(Modifier.size(40.dp)) {
                with(PixelAnimalRenderer) { drawSpriteInBox(resident.animal.sprite, Offset.Zero, size.width) }
            }
            Column(Modifier.weight(1f)) {
                Text(resident.animal.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = HeadingText, lineHeight = 22.sp)
                Text(resident.animal.profile.personality, fontSize = 12.sp, color = MutedText, lineHeight = 18.sp)
            }
            Text(ParkMap.areaName(resident.position), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = PrimaryGreen)
        }
    }
}
