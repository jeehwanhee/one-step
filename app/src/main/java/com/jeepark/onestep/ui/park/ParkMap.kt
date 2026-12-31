package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.AnimalZone
import com.jeepark.onestep.ui.animal.FavoriteSpot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// 메인 화면의 넓은 공원 지도: 크기, 물건이 놓인 자리, 동물이 설 수 있는 곳.
// 화면을 그리지 않는 순수 데이터·계산이다. 그림은 ParkMapArt.kt가 이 값을 보고 그린다.

/** 지도 위의 한 점. 단위는 dp이고 왼쪽 위가 (0, 0)이다. 동물의 위치는 발밑을 가리킨다. */
internal data class MapPoint(val x: Float, val y: Float) {
    operator fun plus(other: MapPoint) = MapPoint(x + other.x, y + other.y)
    operator fun minus(other: MapPoint) = MapPoint(x - other.x, y - other.y)
    operator fun times(factor: Float) = MapPoint(x * factor, y * factor)
    fun distanceTo(other: MapPoint): Float = hypot(x - other.x, y - other.y)
}

internal data class MapEllipse(val center: MapPoint, val radiusX: Float, val radiusY: Float) {
    fun contains(point: MapPoint, margin: Float = 0f): Boolean {
        val dx = (point.x - center.x) / (radiusX + margin)
        val dy = (point.y - center.y) / (radiusY + margin)
        return dx * dx + dy * dy <= 1f
    }
}

/** 나무처럼 동물이 앞뒤로 지나다닐 수 있는 물건. [topLeft]는 그림의 왼쪽 위. */
internal data class MapProp(val topLeft: MapPoint, val scale: Float = 1f)

internal object ParkMap {
    const val WIDTH = 1200f
    const val HEIGHT = 2200f

    const val TREE_WIDTH = 112f
    const val TREE_HEIGHT = 136f
    const val BENCH_WIDTH = 112f
    const val BENCH_HEIGHT = 56f

    private const val EDGE = 50f
    private const val LAND_TOP = 500f
    private const val LAND_BOTTOM = 1650f
    private const val SEA_TOP = 1760f
    private const val SEA_BOTTOM = 2170f
    private const val SKY_TOP = 130f
    private const val SAND_TOP = 1592f

    val trees: List<MapProp> = listOf(
        prop(900, 460), prop(1020, 500), prop(1100, 450, 1.1f), prop(840, 600), prop(960, 620),
        prop(1080, 640), prop(1010, 740), prop(1110, 790), prop(900, 760), prop(1050, 940),
        prop(70, 460), prop(250, 500, 0.9f), prop(400, 490), prop(30, 1280), prop(440, 1410),
    )
    val benches: List<MapProp> = listOf(prop(660, 1020), prop(60, 1380))

    val pond = MapEllipse(MapPoint(216f, 1080f), 168f, 96f)

    private val landObstacles: List<MapEllipse> =
        trees.map {
            MapEllipse(
                MapPoint(it.topLeft.x + TREE_WIDTH / 2 * it.scale, it.topLeft.y + (TREE_HEIGHT - 6f) * it.scale),
                30f, 18f,
            )
        } + benches.map {
            MapEllipse(MapPoint(it.topLeft.x + BENCH_WIDTH / 2, it.topLeft.y + 42f), 72f, 26f)
        } + listOf(
            // 돌
            MapEllipse(MapPoint(412f, 1074f), 44f, 24f),
            MapEllipse(MapPoint(62f, 1214f), 44f, 24f),
            MapEllipse(MapPoint(852f, 1084f), 44f, 24f),
            MapEllipse(MapPoint(1132f, 1124f), 44f, 24f),
            // 울타리: 가운데 길은 비어 있다
            MapEllipse(MapPoint(476f, 710f), 112f, 24f),
            MapEllipse(MapPoint(786f, 710f), 112f, 24f),
        )

    private val seaObstacles: List<MapEllipse> = listOf(
        MapEllipse(MapPoint(1060f, 1826f), 110f, 60f),
        MapEllipse(MapPoint(130f, 2026f), 96f, 48f),
    )

    /** 새로 온 동물이 먼저 서는 좋은 자리. 앞에 있는 곳부터 쓴다. */
    private val HOME_SPOTS: List<MapPoint> = listOf(
        MapPoint(675f, 908f), MapPoint(395f, 1278f), MapPoint(537f, 980f), MapPoint(560f, 820f),
        MapPoint(600f, 620f), MapPoint(840f, 840f), MapPoint(300f, 800f), MapPoint(640f, 1880f),
    )

    /** [spot]이라고 부르는 곳들. 여러 마리가 좋아해도 겹치지 않게 몇 군데씩 있다. */
    fun placesOf(spot: FavoriteSpot): List<MapPoint> = when (spot) {
        FavoriteSpot.BENCH -> listOf(MapPoint(622f, 1066f), MapPoint(730f, 1112f), MapPoint(206f, 1424f), MapPoint(116f, 1474f))
        FavoriteSpot.PICNIC_MAT -> listOf(MapPoint(230f, 1484f), MapPoint(332f, 1512f))
        FavoriteSpot.POND_SIDE -> listOf(MapPoint(216f, 1212f), MapPoint(420f, 1126f), MapPoint(216f, 948f), MapPoint(92f, 976f))
        FavoriteSpot.FLOWERS -> listOf(MapPoint(800f, 1480f), MapPoint(930f, 1470f), MapPoint(1060f, 1500f), MapPoint(740f, 1570f))
        FavoriteSpot.TREE_SHADE -> listOf(MapPoint(956f, 930f), MapPoint(1016f, 790f), MapPoint(456f, 656f), MapPoint(496f, 1580f))
        FavoriteSpot.SAND -> listOf(MapPoint(450f, 1634f), MapPoint(700f, 1630f), MapPoint(200f, 1630f), MapPoint(950f, 1630f))
        FavoriteSpot.POND -> listOf(MapPoint(216f, 1080f), MapPoint(110f, 1080f), MapPoint(322f, 1080f))
        FavoriteSpot.HILL -> listOf(MapPoint(200f, 410f), MapPoint(700f, 410f), MapPoint(1100f, 410f))
        FavoriteSpot.CLOUD -> listOf(MapPoint(250f, 170f), MapPoint(720f, 280f), MapPoint(960f, 210f))
        FavoriteSpot.BIG_ROCK -> listOf(MapPoint(930f, 1850f), MapPoint(1050f, 1910f))
        FavoriteSpot.SMALL_ROCK -> listOf(MapPoint(250f, 2030f), MapPoint(130f, 2100f))
        FavoriteSpot.SHALLOWS -> listOf(MapPoint(600f, 1776f), MapPoint(300f, 1776f), MapPoint(850f, 1776f))
        FavoriteSpot.DEEP_SEA -> listOf(MapPoint(600f, 2130f), MapPoint(850f, 2110f), MapPoint(400f, 2110f))
    }

    /**
     * 새로 온 [zone] 동물이 설 자리. [taken]은 이미 있는 동물들의 자리다.
     * 좋아하는 자리([favorites])가 비어 있으면 거기에 서고, 그다음은 [HOME_SPOTS]다. 그곳에도 빈 곳이 없으면
     * 다른 동물들과 가장 멀리 떨어진 곳을 고른다.
     */
    fun homeSpot(zone: AnimalZone, taken: List<MapPoint>, favorites: List<MapPoint> = emptyList()): MapPoint {
        fun room(point: MapPoint): Float = taken.minOfOrNull { it.distanceTo(point) } ?: Float.MAX_VALUE
        return (favorites + HOME_SPOTS).firstOrNull { canStand(zone, it) && room(it) >= HOME_SPACING }
            ?: standableGrid(zone).maxBy(::room)
    }

    private fun standableGrid(zone: AnimalZone): List<MapPoint> =
        (0..(HEIGHT / GRID_STEP).toInt()).flatMap { row ->
            (0..(WIDTH / GRID_STEP).toInt()).map { column -> MapPoint(column * GRID_STEP, row * GRID_STEP) }
        }.filter { canStand(zone, it) }

    /** [zone]에 사는 동물이 [point]에 서 있을 수 있는지. */
    fun canStand(zone: AnimalZone, point: MapPoint): Boolean {
        if (point.x !in EDGE..(WIDTH - EDGE)) return false
        return when (zone) {
            AnimalZone.LAND -> isOpenLand(point) && !pond.contains(point, margin = 20f)
            AnimalZone.LAND_AND_POND -> isOpenLand(point)
            AnimalZone.SEA -> point.y in SEA_TOP..SEA_BOTTOM && seaObstacles.none { it.contains(point) }
            AnimalZone.SKY -> point.y in SKY_TOP..SEA_BOTTOM
        }
    }

    /** [from]에서 [to]까지 곧게 갈 때 줄곧 설 수 있는 곳인지. */
    fun isClearPath(zone: AnimalZone, from: MapPoint, to: MapPoint): Boolean {
        val steps = (from.distanceTo(to) / PATH_CHECK_STEP).toInt() + 1
        return (1..steps).all { canStand(zone, from + (to - from) * (it / steps.toFloat())) }
    }

    /** [point]에서 가장 가까운, [zone] 동물이 설 수 있는 곳. */
    fun nearestStandable(zone: AnimalZone, point: MapPoint): MapPoint {
        if (canStand(zone, point)) return point
        var radius = SEARCH_STEP
        while (radius < HEIGHT) {
            val candidates = (0 until SEARCH_DIRECTIONS).map { i ->
                val angle = 2 * PI * i / SEARCH_DIRECTIONS
                point + MapPoint(cos(angle).toFloat(), sin(angle).toFloat()) * radius
            }.filter { canStand(zone, it) }
            // 같은 거리에 여러 곳이 있으면 그 가운데를 골라 한쪽으로 치우치지 않게 한다
            if (candidates.isNotEmpty()) return candidates[candidates.size / 2]
            radius += SEARCH_STEP
        }
        return point
    }

    /** 동물 목록에서 "지금 어디 있는지" 보여 주는 이름. */
    fun areaName(point: MapPoint): String = when {
        point.y >= SEA_TOP - 90f -> "바다"
        point.y >= SAND_TOP -> "모래사장"
        pond.contains(point, margin = 60f) -> "연못가"
        point.x >= 800f && point.y < 1120f -> "숲"
        point.x >= 660f && point.y >= 1320f -> "꽃밭"
        point.x <= 440f && point.y >= 1380f -> "쉼터"
        point.x in 380f..820f && point.y in 680f..1280f -> "공원 한가운데"
        else -> "잔디밭"
    }

    private fun isOpenLand(point: MapPoint): Boolean =
        point.y in LAND_TOP..LAND_BOTTOM && landObstacles.none { it.contains(point) }

    private fun prop(x: Int, y: Int, scale: Float = 1f) = MapProp(MapPoint(x.toFloat(), y.toFloat()), scale)

    private const val HOME_SPACING = 100f
    private const val GRID_STEP = 40f
    private const val PATH_CHECK_STEP = 8f
    private const val SEARCH_STEP = 8f
    private const val SEARCH_DIRECTIONS = 48
}
