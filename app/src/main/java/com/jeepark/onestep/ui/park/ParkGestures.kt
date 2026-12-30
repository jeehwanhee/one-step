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

// 공원의 손가락 동작: 빈 곳 끌기(맵 이동), 빈 곳 누르기(버튼 숨기기), 두 손가락 벌리기(확대·축소), 동물 누르기, 고른 동물 문지르기, 동물 길게 눌러 끌기.

private enum class Press { TAP, MOVED, PINCHED, CANCELED }

/**
 * @param density 화면 1dp의 px 수. 여기에 공원의 확대 배율을 곱해 px을 지도 거리로 바꾼다.
 * @param onLift 동물을 들어 올린 순간(진동용).
 * @param onPlace 동물을 옮겨 놓은 순간(자리 저장용).
 */
internal suspend fun PointerInputScope.detectParkGestures(
    park: ParkState,
    density: Float,
    onLift: () -> Unit,
    onPlace: (Placement) -> Unit,
) {
    fun Offset.toMap() = (density * park.zoom).let { MapPoint(x / it, y / it) }

    awaitEachGesture {
        val down = awaitFirstDown()
        val wasMoving = park.stopCamera()
        val resident = park.residentAt(down.position.toMap())

        // 정해진 시간 안에 떼거나 움직이지 않으면 길게 누른 것이다
        val press = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitPress(down) }
        when {
            press == Press.CANCELED -> Unit
            press == Press.TAP -> if (resident != null) park.select(resident.id) else park.tapGround(wasMoving)
            press == Press.MOVED && resident != null && resident.id == park.selected?.id ->
                rub(down.id) { park.pet() }
            press == null && resident != null -> {
                onLift()
                park.lift(resident.id, down.position.toMap())
                try {
                    followPointer(down.id) { park.dragTo(it.position.toMap()) }
                } finally {
                    // 화면이 사라지는 등 동작이 끊겨도 동물이 허공에 남지 않게 한다
                    park.drop()?.let(onPlace)
                }
            }
            else -> moveMap(park, down) { it.toMap() }
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitPress(down: PointerInputChange): Press {
    while (true) {
        val changes = awaitPointerEvent().changes
        if (changes.count { it.pressed } > 1) return Press.PINCHED
        val change = changes.firstOrNull { it.id == down.id } ?: return Press.CANCELED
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

/** 벌리기 시작한 순간의 두 손가락 간격(px)과 배율. */
private data class Pinch(val first: PointerId, val second: PointerId, val spread: Float, val zoom: Float)

/** 모든 손가락을 뗄 때까지, 한 손가락이면 맵을 끌고 두 손가락이면 끌면서 확대·축소한다. */
private suspend fun AwaitPointerEventScope.moveMap(
    park: ParkState,
    down: PointerInputChange,
    toMap: (Offset) -> MapPoint,
) {
    val tracker = VelocityTracker().apply { addPointerInputChange(down) }
    var pinch: Pinch? = null
    var hasPinched = false
    while (true) {
        val changes = awaitPointerEvent().changes
        val pressed = changes.filter { it.pressed }
        if (pressed.isEmpty()) break
        if (pressed.size == 1) {
            pinch = null
            tracker.addPointerInputChange(pressed[0])
            park.panBy(toMap(pressed[0].positionChange()))
        } else {
            val (a, b) = pressed
            hasPinched = true
            val spread = (a.position - b.position).getDistance().coerceAtLeast(1f)
            val start = pinch?.takeIf { it.first == a.id && it.second == b.id } ?: Pinch(a.id, b.id, spread, park.zoom)
            pinch = start
            park.panBy(toMap((a.positionChange() + b.positionChange()) / 2f))
            park.zoomTo(start.zoom * spread / start.spread, toMap((a.position + b.position) / 2f))
        }
        changes.forEach { it.consume() }
    }
    // 확대·축소 뒤에는 손가락을 떼는 순간의 작은 움직임에 맵이 미끄러지지 않게 한다
    if (hasPinched) return
    val velocity = tracker.calculateVelocity()
    park.fling(toMap(Offset(velocity.x, velocity.y)))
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
