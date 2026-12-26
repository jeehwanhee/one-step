package com.jeepark.onestep.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.domain.model.LegalLinks
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.SecondaryBorder

/** 되돌릴 수 없는 동작(로그아웃·탈퇴)의 글자색. */
private val DangerText = Color(0xFFE05050)

@Composable
fun SettingScreen(
    modifier: Modifier = Modifier,
    onNavigateToMain: () -> Unit,
    onNavigateToInitQuestion: () -> Unit,
    onNavigateBack: () -> Unit,
    vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                SettingsEvent.LeftAccount -> onNavigateToMain()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .verticalScroll(rememberScrollState())
    ) {
        // 헤더
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector        = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "뒤로가기",
                    tint               = HeadingText
                )
            }
            Text(
                text       = "설정",
                fontSize   = 18.sp,
                fontWeight = FontWeight.Bold,
                color      = HeadingText
            )
        }

        // 프로필 카드
        Card(
            modifier  = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape     = RoundedCornerShape(16.dp),
            colors    = CardDefaults.cardColors(containerColor = CreamSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text       = state.nickname.ifEmpty { "이름 없음" },
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color      = HeadingText
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text     = state.email,
                    fontSize = 13.sp,
                    color    = MutedText
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SettingCard {
            SwitchRow(
                label           = "알림",
                checked         = state.notificationsEnabled,
                onCheckedChange = vm::onNotificationsToggled
            )
        }

        Spacer(Modifier.height(36.dp))

        SettingCard {
            ArrowRow("초기 질문 다시 받기") { onNavigateToInitQuestion() }
        }

        Spacer(Modifier.height(36.dp))

        SettingCard {
            ArrowRow("이용약관 및 개인정보 처리방침") {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LegalLinks.ALL))
                context.startActivity(intent)
            }
        }

        Spacer(Modifier.height(36.dp))

        SettingCard {
            PlainRow("로그아웃") { vm.showLogoutDialog() }
        }

        Spacer(Modifier.height(36.dp))

        SettingCard {
            PlainRow(label = "계정 탈퇴", textColor = DangerText) { vm.showDeleteDialog() }
        }

        Spacer(Modifier.height(40.dp))
    }

    if (state.showLogoutDialog) {
        ConfirmDialog(
            title       = "로그아웃",
            message     = "로그아웃 하시겠어요?",
            confirmText = "로그아웃",
            onConfirm   = vm::confirmLogout,
            onDismiss   = vm::dismissLogoutDialog
        )
    }

    if (state.showDeleteDialog) {
        ConfirmDialog(
            title       = "계정 탈퇴",
            message     = "탈퇴하면 모든 데이터가 삭제되며\n복구할 수 없어요. 정말 탈퇴하시겠어요?",
            confirmText = "탈퇴하기",
            onConfirm   = vm::confirmDelete,
            onDismiss   = vm::dismissDeleteDialog
        )
    }
}

// ───── 재사용 컴포넌트 ─────────────────────────────────

/** 퀘스트 창과 같은 크림색 카드 모양의 확인 창. */
@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier         = Modifier.flatShadow(shape = shape, color = SecondaryBorder, offset = 3.dp),
        shape            = shape,
        containerColor   = CreamSurface,
        tonalElevation   = 0.dp,
        title            = {
            Text(title, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = HeadingText)
        },
        text             = { Text(message, fontSize = 14.sp, lineHeight = 20.sp, color = MutedText) },
        confirmButton    = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = DangerText)
            }
        },
        dismissButton    = {
            TextButton(onClick = onDismiss) {
                Text("취소", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = PrimaryGreen)
            }
        }
    )
}

@Composable
private fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier  = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = CreamSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column { content() }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 15.sp, color = HeadingText, modifier = Modifier.weight(1f))
        Switch(
            checked         = checked,
            onCheckedChange = onCheckedChange,
            colors          = SwitchDefaults.colors(
                checkedThumbColor  = Color.White,
                checkedTrackColor  = PrimaryGreen,
                uncheckedThumbColor = MutedText,
                uncheckedTrackColor = SecondaryBackground,
                uncheckedBorderColor = MutedText
            )
        )
    }
}

@Composable
private fun ArrowRow(label: String, onClick: () -> Unit) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .clickable(
                indication        = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick           = onClick
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 15.sp, color = HeadingText, modifier = Modifier.weight(1f))
        Icon(
            imageVector        = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint               = MutedText,
            modifier           = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PlainRow(
    label: String,
    textColor: Color = HeadingText,
    onClick: () -> Unit
) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .clickable(
                indication        = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick           = onClick
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 15.sp, color = textColor)
    }
}
