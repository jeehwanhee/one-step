package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.Accessory
import com.jeepark.onestep.ui.animal.AccessorySlot
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.SpriteImage
import com.jeepark.onestep.ui.animal.Wearable
import com.jeepark.onestep.ui.animal.wearing
import com.jeepark.onestep.ui.components.BottomSheet
import com.jeepark.onestep.ui.components.FriendPreview
import com.jeepark.onestep.ui.components.PickTile
import com.jeepark.onestep.ui.components.PrimaryPillButton
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText

private val TILE_SIZE = 66.dp

/**
 * 가진 악세서리로 [friend]를 꾸미는 창. "다 됐어요"를 눌러야 바뀐다.
 * @param friends 다른 친구가 쓰고 있는 것에 그 이름을 적는다.
 * @param onDone 쓰는 곳마다 고른 악세서리의 id. 안 쓰면 null.
 */
@Composable
internal fun DressUpSheet(
    friend: Friend,
    friends: List<Friend>,
    wardrobe: List<Wearable>,
    onDone: (Map<AccessorySlot, String?>) -> Unit,
    onGoToShop: () -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by remember(friend.id) {
        mutableStateOf(AccessorySlot.shelves.associateWith { slot ->
            wardrobe.lastOrNull { it.accessory.slot == slot && it.wearerId == friend.id }?.id
        })
    }
    val outfit = wardrobe.filter { it.id in chosen.values }.fold(emptyList<Accessory>()) { worn, item -> worn.wearing(item.accessory) }

    BottomSheet(onDismiss) {
        Text("${friend.name} 꾸미기", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = HeadingText)
        FriendPreview(friend.copy(outfit = outfit), Modifier.padding(top = 14.dp))
        AccessorySlot.shelves.forEach { slot ->
            Text(slot.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HeadingText, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            SlotRow(
                items = wardrobe.filter { it.accessory.slot == slot },
                chosenId = chosen[slot],
                otherWearer = { item -> friends.firstOrNull { it.id == item.wearerId && it.id != friend.id }?.name },
                onChoose = { chosen = chosen + (slot to it) },
                onGoToShop = onGoToShop,
            )
        }
        PrimaryPillButton(text = "다 됐어요", onClick = { onDone(chosen) }, minHeight = 52.dp, modifier = Modifier.padding(top = 20.dp))
    }
}

/** 한 곳에 쓸 것을 고르는 줄. 맨 앞은 아무것도 안 쓰기, 맨 뒤는 가게. */
@Composable
private fun SlotRow(
    items: List<Wearable>,
    chosenId: String?,
    otherWearer: (Wearable) -> String?,
    onChoose: (String?) -> Unit,
    onGoToShop: () -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
        item { PickTile(chosenId == null, TILE_SIZE, "안 써요", onClick = { onChoose(null) }) { TileText("안 써요") } }
        items(items, key = { it.id }) { item ->
            val wearer = otherWearer(item)
            val description = item.accessory.name + wearer?.let { ", 지금 쓰는 친구 $it" }.orEmpty()
            PickTile(item.id == chosenId, TILE_SIZE, description, onClick = { onChoose(item.id) }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SpriteImage(item.accessory.picture, Modifier.size(width = 46.dp, height = 36.dp))
                    if (wearer != null) Text(wearer, fontSize = 10.sp, color = MutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item { PickTile(false, TILE_SIZE, "가게 가기", onClick = onGoToShop) { TileText("가게 가기") } }
    }
}

@Composable
private fun TileText(text: String) = Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MutedText)
