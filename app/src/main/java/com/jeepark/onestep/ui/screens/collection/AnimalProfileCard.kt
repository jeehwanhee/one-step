package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.domain.rules.QuestDate
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.FriendImage
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.PersonalityBadge
import com.jeepark.onestep.ui.components.SecondaryPillButton
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.SecondaryBackground

/**
 * 친구들 화면에서 고른 동물의 프로필을 보여주는 카드.
 * @param questCount 이 친구를 만난 뒤에 끝낸 퀘스트의 수.
 */
@Composable
fun AnimalProfileCard(
    friend: Friend,
    questCount: Int,
    onDressUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animal = friend.animal
    val metDate = remember(friend.pet.metAt) { QuestDate.formatDay(QuestDate.dayOf(friend.pet.metAt)) }
    val quote = animal.messages.firstOrNull() ?: ""

    FlatCard(modifier = modifier.fillMaxWidth(), cornerRadius = 26.dp) {
        Column(modifier = Modifier.padding(20.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {
                FriendImage(friend, Modifier.size(56.dp))
                Box(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = friend.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = HeadingText
                    )
                    Text(
                        text = "${animal.name} · 처음 만난 날 $metDate",
                        fontSize = 11.sp,
                        color = MutedText,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Box(modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SecondaryBackground)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(text = "\"$quote\"", fontSize = 13.sp, color = HeadingText)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            ) {
                Text(text = "성격", fontSize = 12.5.sp, color = MutedText, modifier = Modifier.weight(1f))
                PersonalityBadge(friend.personality)
            }
            ProfileInfoRow(label = "좋아하는 자리", value = friend.favoriteSpot.label)
            ProfileInfoRow(label = "함께한 퀘스트", value = "${questCount}개")
            SecondaryPillButton(text = "꾸미기", onClick = onDressUp, minHeight = 48.dp, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
internal fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.5.sp, color = MutedText, modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = HeadingText,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
