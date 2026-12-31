package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.AnimalImage
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.SecondaryBackground

private val SHADOW_FILTER = ColorFilter.tint(Color(0xFFCDBF9F))

/** 못 만난 동물의 이름 대신 쓰는 글. */
internal const val UNKNOWN_NAME = "???"

/** 친구들 화면의 도감 탭: 모든 동물을 보여 주고, 아직 못 만난 동물은 그림자로 가린다. */
@Composable
internal fun GuideTab(guide: List<GuideEntry>, onMeet: () -> Unit, modifier: Modifier = Modifier) {
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
        FriendGridTitle(
            title = "지금까지 만난 동물",
            count = "${guide.size}종 중 ${guide.count { it.isMet }}종",
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FriendGrid(guide) { entry ->
            GridCard(
                name = if (entry.isMet) entry.animal.name else UNKNOWN_NAME,
                isOutlined = entry.animal.id == openedId,
                onClick = { openedId = entry.animal.id },
                description = if (entry.isMet) null else "아직 만나지 못한 동물",
                backgroundColor = if (entry.isMet) CreamSurface else SecondaryBackground,
            ) {
                GuideImage(entry.animal, entry.isMet, Modifier.size(36.dp))
            }
        }
    }

    guide.firstOrNull { it.animal.id == openedId }?.let { entry ->
        GuideSheet(
            entry = entry,
            onMeet = {
                openedId = null
                onMeet()
            },
            onDismiss = { openedId = null },
        )
    }
}

/** 못 만난 동물은 모양만 보이는 그림자로 그린다. */
@Composable
internal fun GuideImage(animal: Animal, isMet: Boolean, modifier: Modifier = Modifier) =
    AnimalImage(animal, modifier, colorFilter = if (isMet) null else SHADOW_FILTER)
