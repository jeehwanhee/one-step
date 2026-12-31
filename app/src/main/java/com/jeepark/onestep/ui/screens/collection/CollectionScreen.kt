package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.ui.components.HeaderTabs
import com.jeepark.onestep.ui.components.PawPrintCount
import com.jeepark.onestep.ui.screens.meet.MeetTab
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.PrimaryGreen

/** 친구들 화면 안에서 오가는 탭. */
enum class FriendsTab(val label: String) {
    FRIENDS("내 친구"), GUIDE("도감"), MEET("만나기");

    /** 오른쪽 탭. 맨 오른쪽이면 처음으로 돌아간다. */
    fun next(): FriendsTab = entries[(ordinal + 1) % entries.size]
}

/** 친구들 화면: 만난 친구들을 보고, 도감을 채우고, 새 친구를 만나러 간다. */
@Composable
fun CollectionScreen(
    selectedTab: FriendsTab,
    onSelectTab: (FriendsTab) -> Unit,
    onMeetingStarted: () -> Unit,
    onNavigateToMain: () -> Unit,
    modifier: Modifier = Modifier,
    vm: CollectionViewModel = viewModel(factory = CollectionViewModel.Factory),
) {
    val user            by vm.user.collectAsState()
    val friends         by vm.friends.collectAsState()
    val guide           by vm.guide.collectAsState()
    val completedQuests by vm.completedQuests.collectAsState()
    val loadError       by vm.loadError.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(loadError) {
        if (loadError != null) {
            val result = snackbarHostState.showSnackbar(
                message     = loadError ?: "정보를 불러오지 못했어요",
                actionLabel = "다시 시도"
            )
            if (result == SnackbarResult.ActionPerformed) vm.loadUser()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CreamBackground)
        ) {
            // 헤더는 고정 (스크롤 영향 없음)
            CollectionHeader(pawPrints = user?.pawPrints, selectedTab = selectedTab, onSelectTab = onSelectTab)

            val content = Modifier.weight(1f)
            when (selectedTab) {
                FriendsTab.FRIENDS -> MyFriendsTab(friends, completedQuests, content)
                FriendsTab.GUIDE   -> GuideTab(guide, onMeet = { onSelectTab(FriendsTab.MEET) }, content)
                FriendsTab.MEET    -> MeetTab(onMeetingStarted, onGoToQuest = onNavigateToMain, content)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = PrimaryGreen,
                contentColor = Color.White
            )
        }
    }
}

// ===== 헤더 =====

@Composable
private fun CollectionHeader(pawPrints: Int?, selectedTab: FriendsTab, onSelectTab: (FriendsTab) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CreamSurface)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 24.dp, bottom = 8.dp)
                .heightIn(min = 40.dp)
        ) {
            Text(
                text       = "친구들",
                fontSize   = 20.sp,
                fontWeight = FontWeight.Bold,
                color      = HeadingText,
                modifier   = Modifier.weight(1f)
            )
            pawPrints?.let { PawPrintCount(it, backgroundColor = Color.Transparent) }
        }
        HeaderTabs(
            labels        = FriendsTab.entries.map { it.label },
            selectedIndex = selectedTab.ordinal,
            onSelect      = { onSelectTab(FriendsTab.entries[it]) }
        )
    }
}
