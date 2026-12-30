package com.jeepark.onestep.ui.components.dialogs

import androidx.compose.runtime.Composable
import com.jeepark.onestep.data.repository.OfflineException

/** 서버에 저장하지 못한 까닭. 사용자가 할 수 있는 일이 달라서 나눈다. */
enum class SaveProblem {
    OFFLINE, FAILED;

    companion object {
        fun of(error: Throwable): SaveProblem = if (error is OfflineException) OFFLINE else FAILED
    }
}

/**
 * 저장하지 못했다고 알리고 다시 시도하게 하는 창.
 *
 * @param failedTitle 인터넷 문제가 아닐 때의 제목.
 * @param unchanged 인터넷이 없을 때, 무엇이 그대로인지 안심시키는 말.
 */
@Composable
fun SaveProblemDialog(
    problem: SaveProblem,
    failedTitle: String,
    unchanged: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isOffline = problem == SaveProblem.OFFLINE
    MessageDialog(
        title = if (isOffline) "인터넷에 연결되어 있지 않아요" else failedTitle,
        message = if (isOffline) "연결한 뒤 다시 시도해 주세요.\n$unchanged" else "잠시 뒤 다시 시도해 주세요.",
        confirmText = "다시 시도",
        dismissText = "닫기",
        onConfirm = onRetry,
        onDismiss = onDismiss,
    )
}
