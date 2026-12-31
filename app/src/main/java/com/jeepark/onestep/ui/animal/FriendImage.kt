package com.jeepark.onestep.ui.animal

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** 악세서리를 쓴 친구를 비율을 유지하며 가운데에 그린다. 크기는 동물에 맞추므로 모자는 영역 위로 나올 수 있다. */
@Composable
fun FriendImage(friend: Friend, modifier: Modifier = Modifier) = Canvas(modifier) {
    val sprite = friend.animal.sprite
    val cell = minOf(size.width / sprite.width, size.height / sprite.height)
    val topLeft = Offset((size.width - sprite.width * cell) / 2, (size.height - sprite.height * cell) / 2)
    drawFriend(friend, topLeft, cell)
}

/** @param cell 동물 그림 한 칸의 크기(px). */
internal fun DrawScope.drawFriend(friend: Friend, topLeft: Offset, cell: Float, colorFilter: ColorFilter? = null) {
    drawSprite(friend.animal.sprite, topLeft, cell, colorFilter)
    val fit = AccessoryRegistry.fitOf(friend.animal.id) ?: return
    val half = cell / 2
    friend.outfit.forEach { accessory ->
        val sprite = fit.spriteOf(accessory)
        val spot = fit.spotOf(accessory)
        drawSprite(sprite, topLeft + Offset(spot.x * half, (spot.bottom - sprite.height) * half), half, colorFilter)
    }
}

/** 네 변을 따로 반올림해서, 겹쳐 그린 그림들의 칸이 서로 어긋나지 않는다. */
private fun DrawScope.drawSprite(sprite: PixelSprite, topLeft: Offset, cell: Float, colorFilter: ColorFilter?) {
    val left = topLeft.x.roundToInt()
    val top = topLeft.y.roundToInt()
    drawImage(
        image = sprite.image,
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(
            (topLeft.x + sprite.width * cell).roundToInt() - left,
            (topLeft.y + sprite.height * cell).roundToInt() - top,
        ),
        colorFilter = colorFilter,
        filterQuality = FilterQuality.None,
    )
}
