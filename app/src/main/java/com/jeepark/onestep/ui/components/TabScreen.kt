package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.PrimaryGreen

/**
 * 하단 탭으로 여는 화면의 틀: 위에 고정된 제목과 가진 발자국 수, 그 아래 본문.
 * @param pawPrints 아직 모르면 null.
 * @param tabs 제목 아래의 탭([HeaderTabs]). 없는 화면도 있다.
 */
@Composable
fun TabScreen(
    title: String,
    pawPrints: Int?,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(CreamBackground)) {
            Column(Modifier.fillMaxWidth().background(CreamSurface)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 24.dp, bottom = 8.dp)
                        .heightIn(min = 40.dp)
                ) {
                    Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HeadingText, modifier = Modifier.weight(1f))
                    pawPrints?.let { PawPrintCount(it, backgroundColor = Color.Transparent) }
                }
                tabs()
            }
            content()
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) { data ->
            Snackbar(snackbarData = data, containerColor = PrimaryGreen, contentColor = Color.White)
        }
    }
}

/** 불러오지 못했을 때 [message]를 알리고 다시 시도하게 한다. */
@Composable
fun LoadErrorEffect(message: String?, snackbarHostState: SnackbarHostState, onRetry: () -> Unit) {
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(message, actionLabel = "다시 시도")
        if (result == SnackbarResult.ActionPerformed) onRetry()
    }
}
