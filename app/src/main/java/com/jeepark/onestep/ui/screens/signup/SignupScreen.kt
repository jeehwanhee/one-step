package com.jeepark.onestep.ui.screens.signup

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.domain.model.Gender
import com.jeepark.onestep.domain.model.LegalLinks
import com.jeepark.onestep.ui.components.ActionPillButton
import com.jeepark.onestep.ui.components.ChoiceButton
import com.jeepark.onestep.ui.components.TextInput
import com.jeepark.onestep.ui.park.ParkBackground
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBorder
import com.jeepark.onestep.ui.theme.WarningText

@Composable
fun SignupScreen(
    modifier: Modifier = Modifier,
    onNavigateToInitQuestion: () -> Unit,
    onNavigateToInit: () -> Unit,
    vm: SignupViewModel = viewModel(factory = SignupViewModel.Factory)
) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                SignupEvent.Completed -> onNavigateToInitQuestion()
                is SignupEvent.Failed -> {
                    Toast.makeText(context, "회원가입에 실패했습니다: ${event.message}", Toast.LENGTH_SHORT).show()
                    onNavigateToInit()
                }
            }
        }
    }

    val warning = when (state.nicknameError) {
        NicknameError.InvalidCharacters -> "한글, 영어, 숫자만 가능합니다."
        null                            -> ""
    }

    // 화면이 작거나 글꼴이 커서 넘치면 스크롤된다. 공간이 남으면 약관·버튼은 지금처럼 아래에 붙는다
    // (스크롤 내용의 최소 높이를 화면 높이로 두면 weight 여백이 남은 공간을 차지하고, 넘치면 0이 된다).
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
        ) {
            // 상단 그린 헤더
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                ParkBackground(tier = 0, modifier = Modifier.fillMaxSize())

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 28.dp, bottom = 20.dp)
                ) {
                    Text(
                        text       = "프로필 만들기",
                        fontSize   = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color      = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text     = "나에 대해 알려주세요.",
                        fontSize = 13.sp,
                        color    = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            ProfileFields(state, vm, warning)

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(24.dp))

            // 약관 동의 + 가입 버튼
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
            ) {
                // 약관 동의
                ConsentRow(
                    checked  = state.agreeTerms,
                    onToggle = vm::onTermsToggled,
                    label    = "이용약관",
                    url      = LegalLinks.TERMS,
                    context  = context
                )
                Spacer(Modifier.height(8.dp))
                ConsentRow(
                    checked  = state.agreePrivacy,
                    onToggle = vm::onPrivacyToggled,
                    label    = "개인정보 처리방침",
                    url      = LegalLinks.PRIVACY,
                    context  = context
                )
                Spacer(Modifier.height(16.dp))

                ActionPillButton(text = "프로필 만들기", enabled = state.canSubmit, onClick = vm::submit)
            }
        }
    }
}

/** 닉네임 → 나이 → 성별. 앞 칸을 채우면 다음 칸이 나타난다. */
@Composable
private fun ProfileFields(state: SignupUiState, vm: SignupViewModel, warning: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp)
    ) {
        LabeledField("닉네임") {
            TextInput(
                placeholder = "어떻게 불러 드릴까요?",
                onValueChange = vm::onNicknameChange,
                text = state.nickname,
                isError = warning.isNotEmpty(),
            )
            if (warning.isNotEmpty()) {
                Text(
                    warning,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = WarningText,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
        if (state.showAgeField) {
            LabeledField("나이") {
                TextInput(
                    isDigit = true,
                    placeholder = "숫자로 적어 주세요",
                    unit = "살",
                    onValueChange = vm::onAgeChange,
                    text = state.age?.toString() ?: "",
                )
            }
        }
        if (state.showGenderField) {
            LabeledField("성별") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoiceButton("남자", state.gender == Gender.MALE, { vm.onGenderSelected(Gender.MALE) }, Modifier.weight(1f))
                    ChoiceButton("여자", state.gender == Gender.FEMALE, { vm.onGenderSelected(Gender.FEMALE) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LabeledField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MutedText,
            modifier = Modifier.padding(start = 4.dp)
        )
        content()
    }
}

@Composable
private fun ConsentRow(
    checked: Boolean,
    onToggle: () -> Unit,
    label: String,
    url: String,
    context: android.content.Context
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier          = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector        = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint               = if (checked) PrimaryGreen else SecondaryBorder,
            modifier           = Modifier
                .size(22.dp)
                .clickable(
                    indication        = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick           = onToggle
                )
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = buildAnnotatedString {
                append("(필수) ")
                withStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = PrimaryGreen)) {
                    append(label)
                }
                append("에 동의합니다.")
            },
            fontSize = 13.sp,
            color    = MutedText,
            modifier = Modifier.clickable(
                indication        = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick           = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            )
        )
    }
}
