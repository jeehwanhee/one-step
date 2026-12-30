package com.jeepark.onestep.ui.components.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText

/** 짧은 안내와 버튼 두 개가 있는 창. 바깥을 누르거나 뒤로 가면 [onDismiss]이다. */
@Composable
fun MessageDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    picture: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        FlatCard(modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(), cornerRadius = 22.dp) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)
            ) {
                picture?.invoke()
                Text(
                    title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = HeadingText,
                    textAlign = TextAlign.Center,
                )
                Text(message, fontSize = 13.sp, color = MutedText, lineHeight = 21.sp, textAlign = TextAlign.Center)
                PrimaryPillButton(text = confirmText, onClick = onConfirm, minHeight = 52.dp)
                TextButton(onClick = onDismiss) {
                    Text(dismissText, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MutedText)
                }
            }
        }
    }
}
