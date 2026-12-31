package com.jeepark.onestep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.FriendImage
import com.jeepark.onestep.ui.park.GrassPatch
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground

// 악세서리를 입혀 보는 창들이 함께 쓰는 부품.

/** 풀밭에 서 있는 [friend]를 크게 보여 준다. */
@Composable
fun FriendPreview(friend: Friend, modifier: Modifier = Modifier) {
    GrassPatch(modifier.fillMaxWidth().height(190.dp)) {
        FriendImage(friend, Modifier.size(126.dp).offset(y = 14.dp))
    }
}

/** 옆으로 늘어놓은 친구 가운데 한 마리를 고른다. */
@Composable
fun FriendPicker(friends: List<Friend>, selectedId: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    // 친구가 많아도 처음 고른 친구가 보이는 데서 시작한다
    val start = friends.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    LazyRow(
        state = rememberLazyListState(initialFirstVisibleItemIndex = (start - 1).coerceAtLeast(0)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().selectableGroup(),
    ) {
        items(friends, key = { it.id }) { friend ->
            PickTile(isSelected = friend.id == selectedId, size = 54.dp, description = friend.name, onClick = { onSelect(friend.id) }) {
                FriendImage(friend, Modifier.size(34.dp).offset(y = 2.dp))
            }
        }
    }
}

/**
 * 여럿 가운데 하나를 고르는 네모 칸. 고른 칸은 초록 테두리가 생긴다.
 * @param description 화면 읽기용 이름.
 */
@Composable
fun PickTile(
    isSelected: Boolean,
    size: Dp,
    description: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(if (isSelected) CreamBackground else SecondaryBackground)
            .let { if (isSelected) it.border(2.dp, PrimaryGreen, shape) else it }
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        content = content,
    )
}
