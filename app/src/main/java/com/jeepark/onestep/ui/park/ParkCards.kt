package com.jeepark.onestep.ui.park

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.FriendImage
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.PersonalityBadge
import com.jeepark.onestep.ui.components.SecondaryPillButton
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.SecondaryBorder

// 공원 위에 뜨는 카드들: 고른 동물과 놀기, 동물 찾기.

private val ItemShape = RoundedCornerShape(16.dp)

/** 동물을 눌렀을 때 아래에 열리는 카드. 동물의 말은 [ParkView]가 말풍선으로 보여 준다. */
@Composable
fun AnimalCard(park: ParkState, friend: Friend, modifier: Modifier = Modifier) {
    FlatCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(friend.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HeadingText)
                    Text(friend.animal.name, fontSize = 12.sp, color = MutedText)
                }
                PersonalityBadge(friend.personality)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayButton("쓰다듬기", Icons.Default.Favorite, Modifier.weight(1f)) { park.pet() }
                PlayButton("간식 주기", Icons.Default.Cookie, Modifier.weight(1f)) { park.giveSnack() }
            }
        }
    }
}

/** 지어 준 이름만으로는 어떤 동물인지 알 수 없어서 함께 적는 "고양이 · 느긋함". */
private fun Friend.introduction(): String = "${animal.name} · ${personality.label}"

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

/**
 * 공원에 있는 동물과 지금 있는 곳. 누르면 그 동물에게 간다.
 * @param onChangeMembers 공원에 있을 동물을 바꾸러 간다.
 */
@Composable
fun AnimalListCard(park: ParkState, onChangeMembers: () -> Unit, modifier: Modifier = Modifier) {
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
            SecondaryPillButton(
                text = "같이 지낼 친구 변경하기",
                onClick = onChangeMembers,
                minHeight = 48.dp,
                modifier = Modifier.padding(top = 12.dp)
            )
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
            FriendImage(resident.friend, Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                Text(resident.friend.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = HeadingText, lineHeight = 22.sp)
                Text(resident.friend.introduction(), fontSize = 12.sp, color = MutedText, lineHeight = 18.sp)
            }
            Text(ParkMap.areaName(resident.position), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = PrimaryGreen)
        }
    }
}
