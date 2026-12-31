package com.jeepark.onestep.ui.screens.collection

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.ui.components.HeaderTabs
import com.jeepark.onestep.ui.components.LoadErrorEffect
import com.jeepark.onestep.ui.components.TabScreen

/** 친구들 화면 안에서 오가는 탭. */
enum class FriendsTab(val label: String) {
    FRIENDS("내 친구"), ACCESSORIES("내 악세서리");

    /** 오른쪽 탭. 맨 오른쪽이면 처음으로 돌아간다. */
    fun next(): FriendsTab = entries[(ordinal + 1) % entries.size]
}

/** 친구들 화면: 만난 친구들을 보고, 가진 악세서리로 꾸며 준다. */
@Composable
fun CollectionScreen(
    selectedTab: FriendsTab,
    onSelectTab: (FriendsTab) -> Unit,
    onNavigateToShop: () -> Unit,
    modifier: Modifier = Modifier,
    vm: CollectionViewModel = viewModel(factory = CollectionViewModel.Factory),
) {
    val user by vm.user.collectAsState()
    val friends by vm.friends.collectAsState()
    val wardrobe by vm.wardrobe.collectAsState()
    val completedQuests by vm.completedQuests.collectAsState()
    val loadError by vm.loadError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    LoadErrorEffect(loadError, snackbarHostState, onRetry = vm::retry)

    TabScreen(
        title = "친구들",
        pawPrints = user?.pawPrints,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        tabs = { HeaderTabs(FriendsTab.entries.map { it.label }, selectedTab.ordinal, onSelect = { onSelectTab(FriendsTab.entries[it]) }) },
    ) {
        val content = Modifier.weight(1f)
        when (selectedTab) {
            FriendsTab.FRIENDS -> MyFriendsTab(friends, wardrobe, completedQuests, vm::dress, onNavigateToShop, content)
            // 불러오기 전에 "아직 없어요"가 잠깐 보이지 않게 기다린다
            FriendsTab.ACCESSORIES -> if (user != null) MyAccessoriesTab(friends, wardrobe, vm::dress, onNavigateToShop, content)
        }
    }
}
