package com.jeepark.onestep.ui.screens.members

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.domain.rules.PARK_CAPACITY
import com.jeepark.onestep.ui.components.BackTitleBar
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.components.dialogs.SaveProblemDialog
import com.jeepark.onestep.ui.screens.collection.FriendCard
import com.jeepark.onestep.ui.screens.collection.FriendGrid
import com.jeepark.onestep.ui.screens.collection.FriendGridTitle
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.MutedText

/** 만난 친구 가운데 메인 화면에서 함께 지낼 친구를 고르는 화면. */
@Composable
fun MembersScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    vm: MembersViewModel = viewModel(factory = MembersViewModel.Factory),
) {
    val state by vm.state.collectAsState()
    LaunchedEffect(state.isSaved) { if (state.isSaved) onNavigateBack() }

    Column(modifier.fillMaxSize().background(CreamBackground).padding(horizontal = 16.dp)) {
        BackTitleBar("함께 지낼 친구 고르기", onBack = onNavigateBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp)
        ) {
            FriendGridTitle("만난 친구들", "함께 있는 친구 ${state.chosenIds.size} / ${PARK_CAPACITY}마리")
            // 눌러도 카드의 자리는 그대로이고 테두리만 바뀐다
            FriendGrid(state.friends) { friend ->
                val isTogether = friend.id in state.chosenIds
                FriendCard(
                    friend = friend,
                    isOutlined = isTogether,
                    onClickLabel = if (isTogether) "쉬게 하기" else "함께 지내기",
                    onClick = { vm.toggle(friend.id) },
                )
            }
        }
        Text(
            state.hint(),
            fontSize = 12.sp,
            color = if (state.isFullNotice) AmberText else MutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
        PrimaryPillButton(
            text = if (state.isSaving) "저장 중..." else "저장하기",
            onClick = vm::save,
            enabled = state.canSave,
            minHeight = 52.dp,
            modifier = Modifier.padding(bottom = 24.dp)
        )
    }

    state.problem?.let {
        SaveProblemDialog(
            problem = it,
            failedTitle = "친구들을 바꾸지 못했어요",
            unchanged = "고른 친구들은 그대로 있어요.",
            onRetry = vm::retry,
            onDismiss = vm::dismissProblem,
        )
    }
}

private fun MembersState.hint(): String = when {
    isFullNotice -> "자리가 다 찼어요. 쉬게 할 친구를 먼저 눌러 주세요"
    friends.isNotEmpty() && chosenIds.isEmpty() -> "한 마리는 함께 있어야 해요"
    else -> "초록 테두리 친구들과 함께 지내요. 눌러서 바꿀 수 있어요"
}
