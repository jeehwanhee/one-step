package com.jeepark.onestep.ui.screens.meet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.ui.animal.AnimalImage
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.components.dialogs.MessageDialog
import com.jeepark.onestep.ui.components.dialogs.SaveProblemDialog
import com.jeepark.onestep.ui.theme.CreamBackground
import kotlinx.coroutines.delay

/** 발자국을 쓰고 새 친구를 만나는 화면. 고르기 → 덤불이 흔들림 → 만나서 이름 짓기. */
@Composable
fun MeetScreen(
    onNavigateBack: () -> Unit,
    onNavigateToMain: () -> Unit,
    onNavigateToMembers: () -> Unit,
    modifier: Modifier = Modifier,
    vm: MeetViewModel = viewModel(factory = MeetViewModel.Factory),
) {
    val pawPrints by vm.pawPrints.collectAsState()
    val stage by vm.stage.collectAsState()
    val problem by vm.problem.collectAsState()
    // 이름을 지어 준 뒤, 자리가 없어 쉬게 된 친구
    var waitingFriend by remember { mutableStateOf<Friend?>(null) }

    // 동물이 덤불에서 다 나온 뒤에 이름 짓기로 넘어간다
    var hasEmerged by rememberSaveable { mutableStateOf(false) }
    val met = stage as? MeetStage.Met
    val scene = when (stage) {
        MeetStage.Ready -> MeetScene.READY
        MeetStage.Rustling -> MeetScene.BUSH
        is MeetStage.Met -> if (hasEmerged) MeetScene.NAMING else MeetScene.BUSH
    }

    AnimatedContent(
        targetState = scene,
        transitionSpec = { sceneTransition(isForward = targetState > initialState) },
        label = "meetScene",
        modifier = modifier.fillMaxSize().background(CreamBackground),
    ) { shown ->
        Box(Modifier.fillMaxSize().background(CreamBackground).imePadding().padding(horizontal = 16.dp)) {
            when (shown) {
                MeetScene.READY -> ReadyContent(
                    pawPrints = pawPrints,
                    onBack = onNavigateBack,
                    onMeet = vm::meet,
                    onGoToQuest = onNavigateToMain,
                )
                MeetScene.BUSH -> {
                    // 이미 발자국을 썼으므로, 뒤로 가기는 나가기가 아니라 바로 보기로 받는다
                    BackHandler { vm.reveal() }
                    LaunchedEffect(Unit) {
                        delay(RUSTLE_MILLIS)
                        vm.reveal()
                    }
                    BushContent(emerging = met?.friend?.animal, onSkip = vm::reveal, onEmerged = { hasEmerged = true })
                }
                MeetScene.NAMING -> if (met != null) MetContent(
                    met = met,
                    onDone = { name ->
                        val friend = vm.nameFriend(name)
                        if (friend == null || friend.pet.inPark) onNavigateBack() else waitingFriend = friend
                    },
                )
            }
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
    waitingFriend?.let { NoRoomDialog(it, onChoose = onNavigateToMembers, onDismiss = onNavigateBack) }
}

private enum class MeetScene { READY, BUSH, NAMING }

/** 앞으로 갈 때는 다음 장면이 지금 장면 위로 서서히 덮인다. 둘 다 흐려지면 같은 풀밭이 깜빡여 보인다. */
private fun sceneTransition(isForward: Boolean): ContentTransform {
    if (!isForward) return fadeIn() togetherWith fadeOut()
    return ContentTransform(
        targetContentEnter = fadeIn(tween(SCENE_FADE_MILLIS)),
        initialContentExit = fadeOut(tween(durationMillis = 1, delayMillis = SCENE_FADE_MILLIS)),
        targetContentZIndex = 1f,
    )
}

/** 공원이 가득 차서 방금 만난 친구가 쉬고 있다는 안내. */
@Composable
private fun NoRoomDialog(friend: Friend, onChoose: () -> Unit, onDismiss: () -> Unit) = MessageDialog(
    title = "지금은 자리가 없어요",
    message = noRoomMessage(friend.name),
    confirmText = "함께 지낼 친구 고르기",
    dismissText = "나중에 하기",
    onConfirm = onChoose,
    onDismiss = onDismiss,
    picture = { AnimalImage(friend.animal, Modifier.size(72.dp)) },
)

private const val SCENE_FADE_MILLIS = 450
private const val RUSTLE_MILLIS = 2400L
