package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.ui.animal.SpriteImage
import com.jeepark.onestep.ui.components.FlatCard
import com.jeepark.onestep.ui.components.PawPrintCount
import com.jeepark.onestep.ui.park.BushSprite
import com.jeepark.onestep.ui.theme.CreamBackground
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen

/** 친구들 화면: 새 친구를 만나러 가고, 지금까지 만난 동물을 한 마리씩 본다. */
@Composable
fun CollectionScreen(
    onNavigateToMeet: () -> Unit,
    modifier: Modifier = Modifier,
    vm: CollectionViewModel = viewModel(factory = CollectionViewModel.Factory),
) {
    val user      by vm.user.collectAsState()
    val friends   by vm.friends.collectAsState()
    val loadError by vm.loadError.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    // 기본값: 가장 최근에 만난 친구. 사용자가 직접 고르면 그 선택을 유지한다.
    var manuallySelectedId by remember { mutableStateOf<String?>(null) }
    val selected = friends.firstOrNull { it.id == manuallySelectedId } ?: friends.lastOrNull()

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
            CollectionHeader(pawPrints = user?.pawPrints)

            // 본문만 세로 스크롤
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                MeetCard(onClick = onNavigateToMeet)

                if (friends.isNotEmpty()) {
                    FriendGridTitle(
                        title    = "만난 친구들",
                        count    = "${friends.size}마리",
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 18.dp, bottom = 8.dp)
                    )
                    FriendGrid(friends, Modifier.padding(horizontal = 4.dp)) { friend ->
                        FriendCard(
                            friend     = friend,
                            isOutlined = friend.id == selected?.id,
                            onClick    = { manuallySelectedId = friend.id },
                        )
                    }
                }

                selected?.let { AnimalProfileCard(friend = it, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)) }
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
private fun CollectionHeader(pawPrints: Int?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(CreamSurface)
            .padding(start = 20.dp, end = 8.dp, top = 24.dp, bottom = 20.dp)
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
}

// ===== 새 친구 만나기 =====

@Composable
private fun MeetCard(onClick: () -> Unit) {
    FlatCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            SpriteImage(BushSprite, Modifier.size(width = 64.dp, height = 42.dp))
            Column(Modifier.weight(1f)) {
                Text("새 친구 만나기", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = HeadingText)
                Text("덤불 속에 누가 있는 것 같아요", fontSize = 12.sp, color = MutedText, lineHeight = 18.sp)
            }
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text("만나기", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
