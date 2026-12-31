package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.domain.rules.QuestDate
import com.jeepark.onestep.ui.animal.Personality
import com.jeepark.onestep.ui.components.PersonalitySlot
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.SecondaryBorder

/** 도감에서 고른 동물의 소개. 아직 못 만난 동물은 이름을 감추고 사는 곳만 알려 준다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuideSheet(entry: GuideEntry, onMeet: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = CreamSurface,
        contentColor = HeadingText,
        scrimColor = HeadingText.copy(alpha = 0.45f),
        dragHandle = { Handle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
        ) {
            GuideHeader(entry)
            Spacer(Modifier.height(12.dp))
            ProfileInfoRow(label = "사는 곳", value = entry.animal.habitat)
            if (entry.isMet) {
                ProfileInfoRow(label = "만난 친구", value = "${entry.friends.size}마리")
                PersonalityPanel(entry, Modifier.padding(top = 12.dp))
            } else {
                PrimaryPillButton(
                    text = "새 친구 만나러 가기",
                    onClick = onMeet,
                    minHeight = 52.dp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun Handle() = Box(
    Modifier
        .padding(top = 12.dp, bottom = 18.dp)
        .size(width = 36.dp, height = 4.dp)
        .background(SecondaryBorder, RoundedCornerShape(2.dp))
)

@Composable
private fun GuideHeader(entry: GuideEntry) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        GuideImage(entry.animal, entry.isMet, Modifier.size(72.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (entry.isMet) entry.animal.name else UNKNOWN_NAME,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = HeadingText
            )
            Text(
                text = entry.firstMetAt?.let { "처음 만난 날 ${QuestDate.formatDay(QuestDate.dayOf(it))}" }
                    ?: "아직 만나지 못한 친구예요",
                fontSize = 12.5.sp,
                color = MutedText
            )
        }
    }
}

/** 이 동물로 만나 본 성격. 성격마다 자리가 정해져 있고, 드문 성격이 맨 오른쪽이다. */
@Composable
private fun PersonalityPanel(entry: GuideEntry, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(CreamBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            "만나 본 ${entry.animal.name} 성격",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = HeadingText
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Personality.entries.forEach { personality ->
                PersonalitySlot(
                    personality = personality,
                    isMet = personality in entry.personalities,
                    // 이름이 긴 성격은 칸도 넓다
                    modifier = Modifier.weight(if (personality.label.length > SHORT_LABEL_LENGTH) 1.5f else 1f)
                )
            }
        }
    }
}

private const val SHORT_LABEL_LENGTH = 4
