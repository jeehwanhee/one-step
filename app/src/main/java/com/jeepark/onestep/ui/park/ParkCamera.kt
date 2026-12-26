package com.jeepark.onestep.ui.park

// 넓은 공원에서 지금 보이는 부분(카메라)의 계산. 카메라 위치는 보이는 영역의 왼쪽 위 지점이다.

/** 한 화면에 보이는 지도의 크기(dp). */
internal data class ParkViewport(val width: Float, val height: Float)

/** 지도 밖이 보이지 않도록 카메라를 지도 안으로 밀어 넣는다. */
internal fun clampCamera(camera: MapPoint, viewport: ParkViewport): MapPoint = MapPoint(
    camera.x.coerceIn(0f, (ParkMap.WIDTH - viewport.width).coerceAtLeast(0f)),
    camera.y.coerceIn(0f, (ParkMap.HEIGHT - viewport.height).coerceAtLeast(0f)),
)

/**
 * [point]가 화면 가운데에 오는 카메라 위치.
 * @param verticalAnchor 화면 위에서부터 어느 높이에 둘지(0~1). 아래쪽이 카드로 가려질 때는 작게 준다.
 */
internal fun cameraCenteredOn(point: MapPoint, viewport: ParkViewport, verticalAnchor: Float = 0.5f): MapPoint =
    clampCamera(
        MapPoint(point.x - viewport.width / 2f, point.y - viewport.height * verticalAnchor),
        viewport,
    )

/** [zoom]을 범위 안으로 넣는다. 화면이 커도 지도 밖이 보일 만큼 축소되지는 않는다. */
internal fun clampZoom(zoom: Float, screen: ParkViewport): Float {
    val min = minZoom(screen)
    return zoom.coerceIn(min, maxOf(min, MAX_ZOOM))
}

internal fun minZoom(screen: ParkViewport): Float =
    maxOf(MIN_ZOOM, screen.width / ParkMap.WIDTH, screen.height / ParkMap.HEIGHT)

/** 동물을 화면 가장자리([EDGE_SCROLL_ZONE] 안)로 끌고 갔을 때 맵이 따라 움직이는 속도(dp/초). */
internal fun edgeScrollVelocity(onScreen: MapPoint, viewport: ParkViewport): MapPoint {
    fun axis(position: Float, length: Float): Float = when {
        position < EDGE_SCROLL_ZONE -> -(EDGE_SCROLL_ZONE - position.coerceAtLeast(0f)) / EDGE_SCROLL_ZONE
        position > length - EDGE_SCROLL_ZONE ->
            (position.coerceAtMost(length) - (length - EDGE_SCROLL_ZONE)) / EDGE_SCROLL_ZONE
        else -> 0f
    }
    return MapPoint(axis(onScreen.x, viewport.width), axis(onScreen.y, viewport.height)) * EDGE_SCROLL_SPEED
}

internal const val MAX_ZOOM = 2f
private const val MIN_ZOOM = 0.5f

private const val EDGE_SCROLL_ZONE = 56f
private const val EDGE_SCROLL_SPEED = 420f
