package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.AccessorySlot
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.FriendImage
import com.jeepark.onestep.ui.animal.SpriteImage
import com.jeepark.onestep.ui.animal.Wearable
import com.jeepark.onestep.ui.animal.wearing
import com.jeepark.onestep.ui.components.BottomSheet
import com.jeepark.onestep.ui.components.FriendPicker
import com.jeepark.onestep.ui.components.FriendPreview
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.SecondaryBackground

private val CARD_SHAPE = RoundedCornerShape(14.dp)

/**
 * 친구들 화면의 내 악세서리 탭: 가진 것과 쓰고 있는 친구를 보고, 쓸 친구를 바꾼다.
 * @param onDress 친구 id와, 쓰는 곳마다 고른 악세서리의 id(안 쓰면 null).
 */
@Composable
internal fun MyAccessoriesTab(
    friends: List<Friend>,
    wardrobe: List<Wearable>,
    onDress: (String, Map<AccessorySlot, String?>) -> Unit,
    onGoToShop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }

    if (wardrobe.isEmpty()) return EmptyWardrobe(onGoToShop, modifier)
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item { FriendGridTitle(title = "갖고 있는 악세서리", count = "${wardrobe.size}개") }
        items(wardrobe, key = { it.id }) { item ->
            AccessoryRow(item, wearer = friends.firstOrNull { it.id == item.wearerId }) { openedId = item.id }
        }
    }

    val opened = wardrobe.firstOrNull { it.id == openedId } ?: return
    if (friends.isEmpty()) return
    WearerSheet(
        item = opened,
        friends = friends,
        onDress = { friendId, itemId ->
            openedId = null
            onDress(friendId, mapOf(opened.accessory.slot to itemId))
        },
        onDismiss = { openedId = null },
    )
}

@Composable
private fun EmptyWardrobe(onGoToShop: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().padding(horizontal = 24.dp)
    ) {
        Text("아직 악세서리가 없어요", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HeadingText)
        Text("가게에서 모자와 안경을 살 수 있어요", fontSize = 13.sp, color = MutedText, modifier = Modifier.padding(top = 6.dp))
        PrimaryPillButton(text = "가게 가기", onClick = onGoToShop, minHeight = 52.dp, modifier = Modifier.padding(top = 20.dp))
    }
}

@Composable
private fun AccessoryRow(item: Wearable, wearer: Friend?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .flatShadow(shape = CARD_SHAPE, color = SecondaryBackground, offset = 2.dp)
            .clip(CARD_SHAPE)
            .background(CreamSurface)
            .clickable(onClickLabel = "쓸 친구 고르기", onClick = onClick)
            .padding(start = 9.dp, end = 16.dp, top = 9.dp, bottom = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(60.dp).background(SecondaryBackground, RoundedCornerShape(12.dp))
        ) {
            SpriteImage(item.accessory.picture, Modifier.size(46.dp))
        }
        Text(item.accessory.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HeadingText, modifier = Modifier.weight(1f))
        if (wearer == null) {
            Text("쓰는 친구 없음", fontSize = 12.5.sp, color = MutedText)
        } else {
            FriendImage(wearer, Modifier.size(30.dp))
            Text(wearer.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = HeadingText)
        }
    }
}

/**
 * [item]을 쓸 친구를 고르는 창. 지금 쓰는 친구를 고르면 벗길 수 있다.
 * @param onDress 친구 id와, 그 친구가 쓸 악세서리의 id(벗으면 null).
 */
@Composable
private fun WearerSheet(
    item: Wearable,
    friends: List<Friend>,
    onDress: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val wearer = friends.firstOrNull { it.id == item.wearerId }
    var selectedId by remember(item.id) { mutableStateOf((wearer ?: friends.last()).id) }
    val selected = friends.firstOrNull { it.id == selectedId } ?: friends.last()
    val isWearing = selected.id == wearer?.id

    BottomSheet(onDismiss) {
        FriendPreview(selected.copy(outfit = selected.outfit.wearing(item.accessory)))
        Text(item.accessory.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = HeadingText, modifier = Modifier.padding(top = 16.dp))
        Text(
            wearer?.let { "지금 쓰는 친구: ${it.name}" } ?: "누가 쓰면 어울릴까요?",
            fontSize = 12.5.sp,
            color = MutedText,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        FriendPicker(friends, selectedId = selected.id, onSelect = { selectedId = it })
        PrimaryPillButton(
            text = if (isWearing) "벗기기" else "${selected.name}에게 씌우기",
            onClick = { onDress(selected.id, item.id.takeUnless { isWearing }) },
            minHeight = 52.dp,
            modifier = Modifier.padding(top = 20.dp)
        )
    }
}
