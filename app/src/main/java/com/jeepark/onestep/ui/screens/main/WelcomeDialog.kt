package com.jeepark.onestep.ui.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.domain.rules.STARTER_PAW_PRINTS
import com.jeepark.onestep.ui.animal.AnimalIds
import com.jeepark.onestep.ui.animal.AnimalImage
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.components.PawPrintIcon
import com.jeepark.onestep.ui.components.dialogs.MessageDialog

/** 첫 동물과 발자국을 받은 사용자에게 한 번 보여 주는 환영 안내. */
@Composable
fun WelcomeDialog(onMeet: () -> Unit, onDismiss: () -> Unit) = MessageDialog(
    title = "한걸음에 온 걸 환영해요!",
    message = "병아리가 먼저 와서 기다리고 있어요.\n첫 친구를 만날 발자국 ${STARTER_PAW_PRINTS}개도 드릴게요.",
    confirmText = "새 친구 만나러 가기",
    dismissText = "먼저 둘러보기",
    onConfirm = onMeet,
    onDismiss = onDismiss,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        AnimalRegistry.get(AnimalIds.CHICK)?.let { AnimalImage(it, Modifier.size(70.dp)) }
        PawPrintIcon(cell = 4.dp)
    }
}
