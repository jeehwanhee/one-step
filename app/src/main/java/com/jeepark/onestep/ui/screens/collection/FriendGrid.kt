package com.jeepark.onestep.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeepark.onestep.ui.animal.AnimalImage
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.components.flatShadow
import com.jeepark.onestep.ui.theme.AmberText
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.HeadingText
import com.jeepark.onestep.ui.theme.PrimaryGreen
import com.jeepark.onestep.ui.theme.SecondaryBackground

// 동물을 카드로 늘어놓는 격자. 내 친구, 도감, 함께 지낼 친구 고르기 화면이 함께 쓴다.

/** 격자 위의 제목과 마리 수. */
@Composable
internal fun FriendGridTitle(title: String, count: String, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HeadingText)
        Text(count, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AmberText)
    }
}

@Composable
internal fun <T> FriendGrid(items: List<T>, modifier: Modifier = Modifier, card: @Composable (T) -> Unit) {
    // 카드는 화면 폭에 맞춰 커지는 정사각형이라 높이를 고정하면 넓은 화면에서 아랫줄이 잘린다. 내용 높이를 그대로 쓴다.
    Column(verticalArrangement = Arrangement.spacedBy(GRID_SPACING), modifier = modifier) {
        items.chunked(GRID_COLUMNS).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(GRID_SPACING)) {
                rowItems.forEach { item -> Box(Modifier.weight(1f)) { card(item) } }
                repeat(GRID_COLUMNS - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * @param isOutlined 초록 테두리로 눈에 띄게 한다.
 * @param onClickLabel 누르면 무엇을 하는지(화면 읽기용).
 */
@Composable
internal fun FriendCard(
    friend: Friend,
    isOutlined: Boolean,
    onClick: () -> Unit,
    onClickLabel: String? = null,
) = GridCard(friend.name, isOutlined, onClick, onClickLabel = onClickLabel) {
    AnimalImage(friend.animal, Modifier.size(36.dp))
}

/**
 * 그림 아래에 [name]을 적은 정사각형 카드.
 * @param description 이름 대신 읽어 줄 말(화면 읽기용).
 */
@Composable
internal fun GridCard(
    name: String,
    isOutlined: Boolean,
    onClick: () -> Unit,
    onClickLabel: String? = null,
    description: String? = null,
    backgroundColor: Color = CreamSurface,
    picture: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    // 기본은 정사각형, 글꼴이 커서 이름이 들어가지 않으면 세로로 늘어난다
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxWidth)
                .flatShadow(shape = shape, color = SecondaryBackground, offset = 2.dp)
                .clip(shape)
                .background(backgroundColor)
                .let { if (isOutlined) it.border(2.dp, PrimaryGreen, shape) else it }
                .clickable(onClickLabel = onClickLabel, onClick = onClick)
                .semantics {
                    selected = isOutlined
                    description?.let { contentDescription = it }
                }
                .padding(horizontal = 4.dp)
        ) {
            picture()
            Spacer(Modifier.height(2.dp))
            Text(
                name,
                fontSize = 10.sp,
                color = HeadingText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (description == null) Modifier else Modifier.clearAndSetSemantics {}
            )
        }
    }
}

private const val GRID_COLUMNS = 4
private val GRID_SPACING = 6.dp
