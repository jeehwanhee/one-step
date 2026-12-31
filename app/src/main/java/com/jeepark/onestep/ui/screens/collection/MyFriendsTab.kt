package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.domain.model.PrevQuest
import com.jeepark.onestep.domain.rules.questsTogether
import com.jeepark.onestep.ui.animal.AccessorySlot
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.Wearable

/**
 * 친구들 화면의 내 친구 탭: 지금까지 만난 동물을 한 마리씩 보고 꾸민다.
 * @param onDress 친구 id와, 쓰는 곳마다 고른 악세서리의 id(안 쓰면 null).
 */
@Composable
internal fun MyFriendsTab(
    friends: List<Friend>,
    wardrobe: List<Wearable>,
    completedQuests: List<PrevQuest>,
    onDress: (String, Map<AccessorySlot, String?>) -> Unit,
    onGoToShop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDressingUp by rememberSaveable { mutableStateOf(false) }
    // 기본값: 가장 최근에 만난 친구. 사용자가 직접 고르면 그 선택을 유지한다.
    var manuallySelectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = friends.firstOrNull { it.id == manuallySelectedId } ?: friends.lastOrNull() ?: return

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        FriendGridTitle(
            title = "만난 친구들",
            count = "${friends.size}마리",
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp)
        )
        FriendGrid(friends, Modifier.padding(horizontal = 4.dp)) { friend ->
            FriendCard(
                friend = friend,
                isOutlined = friend.id == selected.id,
                onClick = { manuallySelectedId = friend.id },
            )
        }
        AnimalProfileCard(
            friend = selected,
            questCount = questsTogether(selected.pet, completedQuests),
            onDressUp = { isDressingUp = true },
            modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
        )
    }

    if (isDressingUp) DressUpSheet(
        friend = selected,
        friends = friends,
        wardrobe = wardrobe,
        onDone = {
            isDressingUp = false
            onDress(selected.id, it)
        },
        onGoToShop = {
            isDressingUp = false
            onGoToShop()
        },
        onDismiss = { isDressingUp = false },
    )
}
