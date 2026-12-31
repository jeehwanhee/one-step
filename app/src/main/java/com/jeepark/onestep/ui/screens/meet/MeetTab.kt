package com.jeepark.onestep.ui.screens.meet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.domain.rules.MEET_COST
import com.jeepark.onestep.domain.rules.pawPrintsNeeded
import com.jeepark.onestep.ui.components.ActionPillButton
import com.jeepark.onestep.ui.components.SecondaryPillButton
import com.jeepark.onestep.ui.components.dialogs.SaveProblemDialog
import com.jeepark.onestep.ui.park.BushSprite
import com.jeepark.onestep.ui.park.Meadow

/**
 * 친구들 화면의 만나기 탭: 발자국을 쓰고 새 친구를 만날지 고른다.
 * @param onMeetingStarted 만남이 시작됐을 때. 나머지는 [MeetScreen]이 같은 [vm]으로 이어서 보여 준다.
 */
@Composable
fun MeetTab(
    onMeetingStarted: () -> Unit,
    onGoToQuest: () -> Unit,
    modifier: Modifier = Modifier,
    vm: MeetViewModel = viewModel(factory = MeetViewModel.Factory),
) {
    val pawPrints by vm.pawPrints.collectAsState()
    val stage by vm.stage.collectAsState()
    val problem by vm.problem.collectAsState()

    val isMeeting = stage != MeetStage.Ready
    LaunchedEffect(isMeeting) { if (isMeeting) onMeetingStarted() }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Meadow(Modifier.fillMaxWidth().weight(1f)) {
            StandingSprite(BushSprite, width = BUSH_WIDTH, modifier = Modifier.offset(y = 32.dp))
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(top = 16.dp)
        ) {
            // 발자국 수를 아직 모르면 자리만 비워 둔다
            Title(pawPrints?.let(::readyTitle).orEmpty())
            ActionPillButton(
                text = "발자국 ${MEET_COST}개로 만나기",
                enabled = pawPrints?.let(::pawPrintsNeeded) == 0,
                onClick = vm::meet,
            )
            SecondaryPillButton(text = "퀘스트 하러 가기", onClick = onGoToQuest, minHeight = 52.dp)
        }
    }

    problem?.let {
        SaveProblemDialog(
            problem = it,
            failedTitle = "새 친구를 만나지 못했어요",
            unchanged = "발자국은 그대로 있어요.",
            onRetry = vm::retry,
            onDismiss = vm::dismissProblem,
        )
    }
}
