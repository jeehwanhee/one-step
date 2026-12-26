package com.jeepark.onestep.ui.park

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import kotlin.math.hypot

// 공원의 손가락 동작: 빈 곳 끌기(맵 이동), 동물 누르기, 고른 동물 문지르기, 동물 길게 눌러 끌기.

private enum class Press { TAP, MOVED, CANCELED }

/**
 * @param pxPerDp 화면 px을 지도 단위(dp)로 바꾸는 비율.
 * @param onLift 동물을 들어 올린 순간(진동용).
 */
internal suspend fun PointerInputScope.detectParkGestures(park: ParkState, pxPerDp: Float, onLift: () -> Unit) {
    fun Offset.toMap() = MapPoint(x / pxPerDp, y / pxPerDp)

    awaitEachGesture {
        val down = awaitFirstDown()
        park.stopCamera()
        val resident = park.residentAt(down.position.toMap())

        // 정해진 시간 안에 떼거나 움직이지 않으면 길게 누른 것이다
        val press = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitPress(down) }
        when {
            press == Press.CANCELED -> Unit
            press == Press.TAP -> if (resident != null) park.select(resident.id) else park.closeCards()
            press == Press.MOVED && resident != null && resident.id == park.selectedAnimal?.id ->
                rub(down.id) { park.pet() }
            press == null && resident != null -> {
                onLift()
                park.lift(resident.id, down.position.toMap())
                try {
                    followPointer(down.id) { park.dragTo(it.position.toMap()) }
                } finally {
                    // 화면이 사라지는 등 동작이 끊겨도 동물이 허공에 남지 않게 한다
                    park.drop()
                }
            }
            else -> pan(down) { move, isEnd -> if (isEnd) park.fling(move.toMap()) else park.panBy(move.toMap()) }
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitPress(down: PointerInputChange): Press {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return Press.CANCELED
        if (change.isConsumed) return Press.CANCELED
        if (change.changedToUp()) {
            change.consume()
            return Press.TAP
        }
        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) return Press.MOVED
    }
}

/** 손가락을 뗄 때까지 움직임을 [onMove]로 알린다. */
private suspend fun AwaitPointerEventScope.followPointer(id: PointerId, onMove: (PointerInputChange) -> Unit) {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return
        if (change.changedToUp()) {
            change.consume()
            return
        }
        onMove(change)
        change.consume()
    }
}

/** 끄는 동안은 움직인 거리를, 뗄 때는 속도(px/초)를 [onPan]에 넘긴다. */
private suspend fun AwaitPointerEventScope.pan(down: PointerInputChange, onPan: (Offset, isEnd: Boolean) -> Unit) {
    val tracker = VelocityTracker().apply { addPointerInputChange(down) }
    followPointer(down.id) {
        tracker.addPointerInputChange(it)
        onPan(it.positionChange(), false)
    }
    val velocity = tracker.calculateVelocity()
    onPan(Offset(velocity.x, velocity.y), true)
}

/** 동물 위에서 손가락을 문지른 거리가 [RUB_DISTANCE_DP]를 넘을 때마다 [onRub]을 부른다. */
private suspend fun AwaitPointerEventScope.rub(id: PointerId, onRub: () -> Unit) {
    val threshold = RUB_DISTANCE_DP * density
    var rubbed = threshold / 2
    followPointer(id) {
        val move = it.positionChange()
        rubbed += hypot(move.x, move.y)
        if (rubbed >= threshold) {
            rubbed = 0f
            onRub()
        }
    }
}

private const val RUB_DISTANCE_DP = 160f
