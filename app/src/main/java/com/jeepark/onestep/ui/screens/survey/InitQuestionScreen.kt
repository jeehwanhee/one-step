package com.jeepark.onestep.ui.screens.survey

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.domain.rules.INIT_QUESTIONS
import com.jeepark.onestep.domain.rules.InitQuestionSpec
import com.jeepark.onestep.ui.components.ActionPillButton
import com.jeepark.onestep.ui.components.ChoiceButton
import com.jeepark.onestep.ui.components.SecondaryPillButton
import com.jeepark.onestep.ui.components.TextInput
import com.jeepark.onestep.ui.park.ParkBackground
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBorder
import kotlinx.coroutines.delay

@Composable
fun InitQuestionScreen(
    modifier: Modifier = Modifier,
    onNavigateToMain: () -> Unit,
    onNavigateToInit: () -> Unit,
    vm: InitQuestionViewModel = viewModel(factory = InitQuestionViewModel.Factory)
) {
    // 뒤로가기 완전 차단 — 설문 완료 전까지 이탈 불가
    BackHandler { /* 막기 */ }

    val state by vm.state.collectAsState()
    val pagerState = rememberPagerState(pageCount = { state.pageCount })

    // 현재 문항은 ViewModel이 정하고, 페이저는 그 문항으로 넘어가기만 한다
    LaunchedEffect(state.currentPage) {
        if (pagerState.currentPage != state.currentPage) pagerState.scrollToPage(state.currentPage)
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                InitQuestionEvent.Completed -> onNavigateToMain()
                InitQuestionEvent.Failed    -> onNavigateToInit()
            }
        }
    }

    // 헤더 · 문항 · 하단 네비게이션을 세로로 쌓는다. 키보드가 올라오면 문항 영역만 줄어들고(스크롤),
    // 다음 버튼은 항상 키보드 위에 남는다.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .imePadding()
    ) {

        // 상단 공원 헤더
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            ParkBackground(tier = 0, modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 28.dp, bottom = 20.dp)
            ) {
                Text(
                    text       = "나에 대해 알려주세요",
                    fontSize   = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text     = "${state.currentPage + 1} / ${state.pageCount}",
                    fontSize = 13.sp,
                    color    = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // 진행 바
        LinearProgressIndicator(
            progress          = { (state.currentPage + 1) / state.pageCount.toFloat() },
            modifier          = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color             = PrimaryGreen,
            trackColor        = SecondaryBorder,
            strokeCap         = StrokeCap.Butt,
            gapSize           = 0.dp,
            drawStopIndicator = {},
        )

        // 문항: 글꼴이 크거나 화면이 작아 넘치면 이 영역만 스크롤된다
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            HorizontalPager(
                state            = pagerState,
                userScrollEnabled = false,
            ) { pageIndex ->
                QuestionPage(
                    spec      = INIT_QUESTIONS[pageIndex],
                    answer    = state.answers[pageIndex],
                    isCurrent = pagerState.currentPage == pageIndex,
                    onAnswer  = { vm.onAnswerChange(pageIndex, it) },
                )
            }
        }

        // 이전 · 다음
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)
        ) {
            if (state.canGoBack) {
                SecondaryPillButton(
                    text = "이전",
                    onClick = vm::goBack,
                    enabled = !state.isSubmitting,
                    minHeight = 52.dp,
                    modifier = Modifier.weight(0.3f),
                )
            }
            ActionPillButton(
                text = when {
                    state.isSubmitting -> "저장하고 있어요…"
                    state.isLastPage   -> "완료"
                    else               -> "다음"
                },
                enabled = if (state.isLastPage) state.canSubmit else state.canGoNext,
                onClick = if (state.isLastPage) vm::submit else vm::goNext,
                modifier = Modifier.weight(0.7f),
            )
        }
    }
}

/** 문항 하나. 선택지가 있으면 고르고, 없으면 숫자로 적는다. */
@Composable
private fun QuestionPage(spec: InitQuestionSpec, answer: Int?, isCurrent: Boolean, onAnswer: (String) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 32.dp)
    ) {
        Text(
            text       = spec.title,
            fontSize   = 22.sp,
            fontWeight = FontWeight.Bold,
            color      = HeadingText,
            lineHeight = 30.sp,
            modifier   = Modifier.padding(start = 4.dp)
        )
        if (spec.choices.isEmpty()) {
            NumberAnswer(spec, answer, isCurrent, onAnswer)
        } else {
            ChoiceAnswer(spec, answer, isCurrent, onAnswer)
        }
    }
}

@Composable
private fun NumberAnswer(spec: InitQuestionSpec, answer: Int?, isCurrent: Boolean, onAnswer: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isCurrent) {
        if (isCurrent) {
            delay(100)
            focusRequester.requestFocus()
        }
    }
    TextInput(
        modifier      = Modifier.focusRequester(focusRequester),
        isDigit       = true,
        placeholder   = "숫자로 적어 주세요",
        unit          = spec.unit,
        onValueChange = onAnswer,
        text          = answer?.toString() ?: "",
    )
}

@Composable
private fun ChoiceAnswer(spec: InitQuestionSpec, answer: Int?, isCurrent: Boolean, onAnswer: (String) -> Unit) {
    // 앞 문항에서 올라와 있던 키보드를 내린다
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isCurrent) { if (isCurrent) focusManager.clearFocus() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        spec.choices.withIndex().chunked(CHOICES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (index, label) ->
                    val value = spec.min + index
                    ChoiceButton(
                        text = label,
                        isSelected = answer == value,
                        onClick = { onAnswer(value.toString()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private const val CHOICES_PER_ROW = 2

@Preview(showBackground = true)
@Composable
private fun PreviewInitQuestionScreen() {
    InitQuestionScreen(onNavigateToMain = {}, onNavigateToInit = {})
}
