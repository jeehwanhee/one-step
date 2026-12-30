package com.jeepark.onestep.ui.screens.main

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.domain.model.Quest
import com.jeepark.onestep.domain.model.assessmentState
import com.jeepark.onestep.domain.rules.needsAssessment
import com.jeepark.onestep.ui.animal.friends
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.components.SecondaryPillButton
import com.jeepark.onestep.ui.components.StarRating
import com.jeepark.onestep.ui.components.pawPrintReward
import com.jeepark.onestep.ui.components.dialogs.GiveUpReasonDialog
import com.jeepark.onestep.ui.components.dialogs.QuestInputDialog
import com.jeepark.onestep.ui.components.dialogs.QuestSuggestDialog
import com.jeepark.onestep.ui.components.dialogs.QuestVerifyDialog
import com.jeepark.onestep.ui.park.AnimalCard
import com.jeepark.onestep.ui.park.AnimalListCard
import com.jeepark.onestep.ui.park.FindAnimalButton
import com.jeepark.onestep.ui.park.FullScreenButton
import com.jeepark.onestep.ui.park.ParkView
import com.jeepark.onestep.ui.park.ParkViewModel
import com.jeepark.onestep.ui.park.ZoomButtons
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import kotlinx.coroutines.launch

// ===== 메인 화면 =====

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    onNavigateToSetting: () -> Unit,
    onNavigateToInitQuestion: () -> Unit = {},
    onNavigateToMeet: () -> Unit = {},
    onNavigateToMembers: () -> Unit = {},
    isFullScreen: Boolean = false,
    onFullScreenChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val vm: MainViewModel = viewModel(factory = MainViewModel.Factory)
    val user by vm.user.collectAsState()
    val questList by vm.questList.collectAsState()
    val isLoadingQuests by vm.isLoadingQuests.collectAsState()
    val activeQuest by vm.activeQuest.collectAsState()
    val isSavingQuest by vm.isSavingQuest.collectAsState()
    val loadError by vm.loadError.collectAsState()
    val isWelcoming by vm.isWelcoming.collectAsState()
    val pets = user?.pets
    val park = viewModel<ParkViewModel>().park
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showInputDialog   by remember { mutableStateOf(false) }
    var showSuggestDialog by remember { mutableStateOf(false) }
    var showVerifyDialog  by remember { mutableStateOf(false) }
    var showGiveUpDialog  by remember { mutableStateOf(false) }
    var currentQuestIndex by remember { mutableStateOf(0) }
    var currentQuest      by remember { mutableStateOf<Quest?>(null) }
    var questCardHeight   by remember { mutableStateOf(0.dp) }

    LaunchedEffect(pets) {
        user?.let { current -> park.setFriends(current.friends().filter { it.pet.inPark }) }
    }

    if (isFullScreen) HideSystemBars()
    // 화면에 들어오거나 전체 화면을 켜고 끌 때는 버튼이 보이는 상태로 시작한다
    LaunchedEffect(isFullScreen) { park.showControls() }

    // 나중에 등록한 쪽이 먼저 받는다: 카드가 열려 있으면 카드부터 닫고, 그다음 전체 화면을 끝낸다
    BackHandler(enabled = isFullScreen) { onFullScreenChange(false) }
    BackHandler(enabled = park.isListOpen || park.selected != null) { park.closeCards() }

    LaunchedEffect(loadError) {
        if (loadError != null) {
            val result = snackbarHostState.showSnackbar(
                message    = loadError ?: "정보를 불러오지 못했어요",
                actionLabel = "다시 시도"
            )
            if (result == SnackbarResult.ActionPerformed) vm.loadUser()
        }
    }

    // 설문 후 퀘스트 10개를 채우면 재설문으로 이동. 카운트 리셋은 설문 제출(저장소)에서 한 번에 처리된다.
    // 완료 기록은 저장 확인 전에 사용자 상태로 먼저 돌아오므로, 저장이 끝난 뒤(완료 처리 후)에 이동한다.
    LaunchedEffect(user, isSavingQuest) {
        if (!isSavingQuest && user?.let { needsAssessment(it.assessmentState()) } == true) onNavigateToInitQuestion()
    }

    Box(modifier = modifier.fillMaxSize().background(CreamBackground)) {

        // 헤더(워드마크·설정) 아래에 공원. 헤더 높이는 글꼴 크기에 따라 늘어나고 공원은 그 아래에서 시작한다.
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isFullScreen) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "한걸음,",
                    color = PrimaryGreen,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Default,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick  = onNavigateToSetting,
                    colors   = IconButtonDefaults.iconButtonColors(
                        containerColor = CreamSurface,
                        contentColor   = HeadingText
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        imageVector        = Icons.Default.Menu,
                        contentDescription = "설정",
                        modifier           = Modifier.size(18.dp)
                    )
                }
            }

            // ===== 공원: 좌우 여백은 버튼(16dp)보다 좁게, 아래는 퀘스트 버튼 영역(PARK_BOTTOM_INSET) 위에서 끝난다. 버튼을 숨기면 그 자리까지, 전체 화면이면 끝까지 채운다 =====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = if (isFullScreen) 0.dp else 8.dp)
                    .padding(
                        bottom = when {
                            isFullScreen -> 0.dp
                            park.areControlsVisible -> PARK_BOTTOM_INSET
                            else -> 8.dp
                        }
                    )
                    .clip(if (isFullScreen) RectangleShape else ParkShape)
            ) {
                ParkView(park = park, modifier = Modifier.fillMaxSize(), onPetPlaced = vm::savePetPosition)
                // 퀘스트 카드는 공원 아래쪽을 덮으므로 버튼을 그 위로 올린다
                val coveredHeight =
                    if (activeQuest != null && !isFullScreen) questCardHeight - PARK_BOTTOM_INSET else 0.dp
                val controlsBottom = coveredHeight.coerceAtLeast(0.dp) + 16.dp
                if (park.areControlsVisible) Box(Modifier.fillMaxSize().displayCutoutPadding()) {
                    FullScreenButton(
                        isFullScreen = isFullScreen,
                        onClick = { onFullScreenChange(!isFullScreen) },
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    )
                    ZoomButtons(
                        park = park,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = controlsBottom)
                    )
                    FindAnimalButton(
                        onClick = { park.openList() },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = controlsBottom)
                    )
                }
            }
        }

        // 아래쪽 한 자리: 동물 목록 · 동물 카드 · 퀘스트 카드 · 퀘스트 버튼 중 하나. 전체 화면이거나 버튼을 숨겼으면 퀘스트도 숨긴다
        val selected = park.selected
        val quest = activeQuest
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            when {
                park.isListOpen -> AnimalListCard(
                    park     = park,
                    onChangeMembers = {
                        park.closeCards()
                        onNavigateToMembers()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                selected != null -> AnimalCard(
                    park     = park,
                    friend   = selected,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                isFullScreen || !park.areControlsVisible -> Unit
                quest != null -> Box(
                    Modifier.onSizeChanged { questCardHeight = with(density) { it.height.toDp() } }
                ) {
                    ActiveQuestCard(
                        quest      = quest,
                        onGiveUp   = { showGiveUpDialog = true },
                        onComplete = { showVerifyDialog = true }
                    )
                }
                else -> Box(Modifier.padding(horizontal = 16.dp, vertical = 22.dp)) {
                    QuestButton(limitReached = false) { showInputDialog = true }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 110.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = PrimaryGreen,
                contentColor = Color.White
            )
        }
    }

    // ---- 다이얼로그 ----
    if (isWelcoming) {
        WelcomeDialog(
            onMeet = {
                vm.finishWelcome()
                onNavigateToMeet()
            },
            onDismiss = vm::finishWelcome,
        )
    }

    if (showInputDialog) {
        QuestInputDialog(
            isLoading = isLoadingQuests,
            onDismiss = { if (!isLoadingQuests) showInputDialog = false },
            onSearch  = { mood ->
                vm.loadFilteredQuests(
                    mood    = mood,
                    onReady = { quests ->
                        showInputDialog   = false
                        currentQuestIndex = 0
                        currentQuest      = quests.firstOrNull()
                        if (currentQuest != null) showSuggestDialog = true
                        else Toast.makeText(context, "퀘스트를 찾지 못했어요", Toast.LENGTH_SHORT).show()
                    },
                    onError  = { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }

    currentQuest?.let { quest ->
        if (showSuggestDialog) {
            QuestSuggestDialog(
                quest     = quest,
                onDismiss = { showSuggestDialog = false },
                onSkip    = {
                    if (questList.isNotEmpty()) {
                        currentQuestIndex = (currentQuestIndex + 1) % questList.size
                        currentQuest = questList[currentQuestIndex]
                    }
                },
                onAccept  = {
                    showSuggestDialog = false
                    vm.startQuest(quest)
                }
            )
        }
    }

    activeQuest?.let { quest ->
        if (showVerifyDialog) {
            QuestVerifyDialog(
                quest     = quest,
                isSaving  = isSavingQuest,
                onDismiss = { showVerifyDialog = false },
                onSubmit  = { answer ->
                    vm.saveCompletedQuest(
                        quest     = quest,
                        answer    = answer,
                        onSuccess = {
                            showVerifyDialog = false
                            vm.clearActiveQuest()
                        },
                        onError = { msg ->
                            // activeQuest는 그대로 유지 → 카드가 남아있어 다시 시도 가능
                            showVerifyDialog = false
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }
            )
        }
        if (showGiveUpDialog) {
            GiveUpReasonDialog(
                onDismiss = { showGiveUpDialog = false },
                onSubmit  = { reason ->
                    showGiveUpDialog = false
                    vm.saveGiveUpQuest(
                        quest     = quest,
                        reason    = reason,
                        onSuccess = { vm.clearActiveQuest() },
                        onError   = { msg ->
                            // activeQuest는 그대로 유지 → 다시 포기를 시도할 수 있음
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }
            )
        }
    }
}

/** 화면에 있는 동안 상태 표시줄과 내비게이션 바를 숨긴다. 화면 끝을 쓸면 잠시 나타난다. */
@Composable
private fun HideSystemBars() {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private val ParkShape = RoundedCornerShape(24.dp)

// 퀘스트 버튼(58dp + 아래 여백 22dp)과 그 위 여유 16dp
private val PARK_BOTTOM_INSET = 96.dp

// ===== 하단 퀘스트 버튼 =====

@Composable
private fun QuestButton(limitReached: Boolean, onClick: () -> Unit) {
    PrimaryPillButton(
        text = if (limitReached) "오늘은 여기까지, 내일 시도해 주세요" else "새 퀘스트 받기",
        onClick = onClick,
        enabled = !limitReached
    )
}

// ===== 퀘스트 수행 카드 =====

@Composable
private fun ActiveQuestCard(
    quest: Quest,
    onGiveUp: () -> Unit,
    onComplete: () -> Unit
) {
    FlatCard(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 20.dp)
            .fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 24.dp, horizontal = 22.dp),
        ) {
            Text(
                quest.questName,
                fontSize   = 20.sp,
                fontWeight = FontWeight.Medium,
                color      = HeadingText,
                lineHeight = 28.sp,
                modifier   = Modifier.padding(bottom = 18.dp)
            )

            Row(
                modifier          = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarRating(quest.difficulty, starSize = 18.sp)
                Spacer(modifier = Modifier.weight(1f))
                Text(pawPrintReward(quest.questEXP), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AmberText)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryPillButton(
                    text = "포기",
                    onClick = onGiveUp,
                    modifier = Modifier.weight(1f),
                    minHeight = 52.dp
                )
                PrimaryPillButton(
                    text = "완료했어요",
                    onClick = onComplete,
                    modifier = Modifier.weight(2f),
                    minHeight = 52.dp
                )
            }
        }
    }
}
