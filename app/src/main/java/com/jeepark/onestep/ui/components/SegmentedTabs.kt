package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.SecondaryBorder

/** 한 화면 안에서 내용을 바꾸는, 나란히 붙은 전환 버튼. */
@Composable
fun <T> SegmentedTabs(
    tabs: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(SecondaryBackground, RoundedCornerShape(14.dp))
            .padding(4.dp)
            .selectableGroup()
    ) {
        tabs.forEach { tab ->
            Segment(label(tab), isSelected = tab == selected, onClick = { onSelect(tab) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun Segment(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(11.dp)
    val raised =
        if (isSelected) Modifier.flatShadow(shape = shape, color = SecondaryBorder, offset = 2.dp).background(CreamSurface, shape)
        else Modifier
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(raised)
            .clip(shape)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) PrimaryGreen else MutedText,
            maxLines = 1,
        )
    }
}
