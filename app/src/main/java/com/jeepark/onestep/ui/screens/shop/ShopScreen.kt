package com.jeepark.onestep.ui.screens.shop

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.ui.components.HeaderTabs
import com.jeepark.onestep.ui.components.LoadErrorEffect
import com.jeepark.onestep.ui.components.TabScreen
import com.jeepark.onestep.ui.screens.meet.MeetTab

/** 가게 화면 안에서 오가는 탭. */
enum class ShopTab(val label: String) {
    MEET("만나기"), ACCESSORIES("악세서리");

    /** 오른쪽 탭. 맨 오른쪽이면 처음으로 돌아간다. */
    fun next(): ShopTab = entries[(ordinal + 1) % entries.size]
}

/** 가게 화면: 모은 발자국으로 새 친구를 만나거나 악세서리를 산다. */
@Composable
fun ShopScreen(
    selectedTab: ShopTab,
    onSelectTab: (ShopTab) -> Unit,
    onMeetingStarted: () -> Unit,
    onNavigateToMain: () -> Unit,
    modifier: Modifier = Modifier,
    vm: ShopViewModel = viewModel(factory = ShopViewModel.Factory),
) {
    val state by vm.state.collectAsState()
    val loadError by vm.loadError.collectAsState()
    val bought by vm.bought.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LoadErrorEffect(loadError, snackbarHostState, onRetry = vm::loadUser)
    LaunchedEffect(bought) {
        val item = bought ?: return@LaunchedEffect
        vm.onBoughtShown()
        snackbarHostState.showSnackbar("${item.name}, 잘 샀어요!")
    }

    TabScreen(
        title = "가게",
        pawPrints = state?.pawPrints,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        tabs = { HeaderTabs(ShopTab.entries.map { it.label }, selectedTab.ordinal, onSelect = { onSelectTab(ShopTab.entries[it]) }) },
    ) {
        val content = Modifier.weight(1f)
        when (selectedTab) {
            ShopTab.MEET -> MeetTab(onMeetingStarted, onGoToQuest = onNavigateToMain, content)
            ShopTab.ACCESSORIES -> state?.let { AccessoryShelf(it, vm, content) }
        }
    }
}
