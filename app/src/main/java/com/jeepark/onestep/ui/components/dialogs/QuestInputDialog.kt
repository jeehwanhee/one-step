package com.jeepark.onestep.ui.components.dialogs

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeepark.onestep.domain.model.Mood
import com.jeepark.onestep.ui.components.ButtonShape
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.SecondaryBorder

// ===== 퀘스트 조건 다이얼로그 =====

@Composable
fun QuestInputDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSearch: (mood: Mood) -> Unit
) {
    var selectedMood  by remember { mutableStateOf<Mood?>(null) }
    var visible       by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val scale by animateFloatAsState(if (visible) 1f else 0.94f, animationSpec = tween(200), label = "scale")
    val alpha by animateFloatAsState(if (visible) 1f else 0f,    animationSpec = tween(200), label = "alpha")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        FlatCard(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha },
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    "퀘스트 조건 설정",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color      = HeadingText,
                    modifier   = Modifier.padding(bottom = 18.dp)
                )

                // 기분 섹션
                Text("지금 기분", fontSize = 10.sp, color = MutedText, letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(bottom = 7.dp))
                // 칩은 같은 폭으로 나누고, 글꼴이 크거나 화면이 좁으면 칩 안에서 줄바꿈한다
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Mood.entries.forEach { mood ->
                        MoodChip(
                            text     = mood.label(),
                            selected = selectedMood == mood,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        ) { if (!isLoading) selectedMood = mood }
                    }
                }

                // 퀘스트 찾기 버튼
                Button(
                    onClick  = { selectedMood?.let { if (!isLoading) onSearch(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    enabled  = selectedMood != null && !isLoading,
                    shape    = ButtonShape,
                    colors   = ButtonDefaults.buttonColors(
                        containerColor         = PrimaryGreen,
                        disabledContainerColor = PrimaryGreen.copy(alpha = 0.4f)
                    ),
                    contentPadding = PaddingValues(13.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(18.dp),
                            color       = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "퀘스트 찾기",
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color      = Color.White
                        )
                    }
                }

                // 취소
                Text(
                    "취소",
                    modifier  = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clickable(
                            indication        = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { if (!isLoading) onDismiss() },
                    textAlign = TextAlign.Center,
                    fontSize  = 12.sp,
                    color     = MutedText
                )
            }
        }
    }
}

private fun Mood.label(): String = when (this) {
    Mood.VERY_BAD  -> "매우 나쁨"
    Mood.BAD       -> "나쁨"
    Mood.NEUTRAL   -> "보통"
    Mood.GOOD      -> "좋음"
    Mood.VERY_GOOD -> "매우 좋음"
}

@Composable
private fun MoodChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PrimaryGreen.copy(alpha = 0.14f) else SecondaryBackground)
            .border(1.dp, if (selected) PrimaryGreen else SecondaryBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color      = if (selected) PrimaryGreen else MutedText,
            fontSize   = 10.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            textAlign  = TextAlign.Center
        )
    }
}
