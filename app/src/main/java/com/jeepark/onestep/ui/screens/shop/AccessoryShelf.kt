package com.jeepark.onestep.ui.screens.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.Accessory
import com.jeepark.onestep.ui.animal.AccessoryRegistry
import com.jeepark.onestep.ui.animal.AccessorySlot
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.SpriteImage
import com.jeepark.onestep.ui.animal.wearing
import com.jeepark.onestep.ui.components.ActionPillButton
import com.jeepark.onestep.ui.components.BottomSheet
import com.jeepark.onestep.ui.components.FriendPicker
import com.jeepark.onestep.ui.components.FriendPreview
import com.jeepark.onestep.ui.components.PawPrintIcon
import com.jeepark.onestep.ui.components.dialogs.SaveProblemDialog
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground
import com.jeepark.onestep.ui.theme.SecondaryBorder

private const val COLUMNS = 3
private val SPACING = 9.dp

/** 가게의 악세서리 탭. 누르면 친구에게 씌워 보고 살 수 있다. */
@Composable
internal fun AccessoryShelf(state: ShopState, vm: ShopViewModel, modifier: Modifier = Modifier) {
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    // 마지막으로 씌워 본 친구. 다른 것을 열어도 그 친구로 시작한다
    var friendId by rememberSaveable { mutableStateOf<String?>(null) }
    val bought by vm.bought.collectAsState()
    LaunchedEffect(bought) { if (bought != null) openedId = null }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
        AccessorySlot.shelves.forEach { slot ->
            Text(slot.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HeadingText)
            Spacer(Modifier.height(10.dp))
            AccessoryRegistry.all.filter { it.slot == slot }.chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(SPACING), modifier = Modifier.padding(bottom = SPACING)) {
                    row.forEach { item ->
                        AccessoryCard(item, state.countOf(item), isOpened = item.id == openedId, Modifier.weight(1f)) { openedId = item.id }
                    }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Text(
            "하나를 한 친구가 써요. 같은 것을 여러 개 살 수도 있어요",
            fontSize = 12.sp,
            color = MutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    val opened = openedId?.let(AccessoryRegistry::get) ?: return
    val friend = state.friends.firstOrNull { it.id == friendId } ?: state.friends.lastOrNull() ?: return
    TryOnSheet(
        accessory = opened,
        state = state,
        friend = friend,
        vm = vm,
        onSelectFriend = { friendId = it },
        onDismiss = { openedId = null },
    )
}

/** @param count 이미 갖고 있는 개수. */
@Composable
private fun AccessoryCard(
    accessory: Accessory,
    count: Int,
    isOpened: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val description = "${accessory.name}, 발자국 ${accessory.price}개" + if (count > 0) ", ${count}개 갖고 있어요" else ""
    Box(
        modifier
            .flatShadow(shape = shape, color = SecondaryBackground, offset = 2.dp)
            .clip(shape)
            .background(CreamSurface)
            .let { if (isOpened) it.border(2.dp, PrimaryGreen, shape) else it }
            .clickable(onClickLabel = "입혀 보기", onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp).clearAndSetSemantics {}
        ) {
            SpriteImage(accessory.picture, Modifier.fillMaxWidth(0.56f).height(52.dp))
            Text(
                accessory.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = HeadingText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                PawPrintIcon(cell = 0.9.dp)
                Text("${accessory.price}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AmberText)
            }
        }
        if (count > 0) Text(
            "${count}개",
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MutedText,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
                .background(SecondaryBorder, RoundedCornerShape(50))
                .padding(horizontal = 7.dp, vertical = 1.dp)
                .clearAndSetSemantics {}
        )
    }
}

/** 사기 전에 친구에게 씌워 보는 창. 사면 씌워 본 친구가 바로 쓴다. */
@Composable
private fun TryOnSheet(
    accessory: Accessory,
    state: ShopState,
    friend: Friend,
    vm: ShopViewModel,
    onSelectFriend: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBuying by vm.isBuying.collectAsState()
    val problem by vm.problem.collectAsState()
    val needed = accessory.price - state.pawPrints

    BottomSheet(onDismiss) {
        FriendPreview(friend.copy(outfit = friend.outfit.wearing(accessory)))
        Text(accessory.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = HeadingText, modifier = Modifier.padding(top = 16.dp))
        Text(
            if (needed > 0) "발자국 ${needed}개를 더 모으면 살 수 있어요" else "누가 쓰면 어울릴까요?",
            fontSize = 12.5.sp,
            color = MutedText,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        FriendPicker(state.friends, selectedId = friend.id, onSelect = onSelectFriend)
        ActionPillButton(
            text = "발자국 ${accessory.price}개로 사기",
            enabled = needed <= 0 && !isBuying,
            onClick = { vm.buy(accessory, friend.id) },
            modifier = Modifier.padding(top = 20.dp),
        )
    }

    problem?.let {
        SaveProblemDialog(
            problem = it,
            failedTitle = "악세서리를 사지 못했어요",
            unchanged = "발자국은 그대로 있어요.",
            onRetry = { vm.buy(accessory, friend.id) },
            onDismiss = vm::dismissProblem,
        )
    }
}
