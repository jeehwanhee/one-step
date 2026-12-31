package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.SecondaryBorder

/** 아래에서 올라오는 창. 내용이 길면 스크롤된다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = CreamSurface,
        contentColor = HeadingText,
        scrimColor = HeadingText.copy(alpha = 0.45f),
        dragHandle = { Handle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            content = content,
        )
    }
}

@Composable
private fun Handle() = Box(
    Modifier
        .padding(top = 12.dp, bottom = 18.dp)
        .size(width = 36.dp, height = 4.dp)
        .background(SecondaryBorder, RoundedCornerShape(2.dp))
)
