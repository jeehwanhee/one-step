package com.jeepark.onestep.ui.park

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// 넓은 공원의 그림. 작은 픽셀 판에 한 번 그려 두고 화면에서는 크게 늘려 쓴다(매 프레임 다시 그리지 않는다).
// 좌표는 모두 지도 단위(dp)이고 물건 위치는 Figma "1단계 넓은 공원" 시안과 같다. 색은 낮 기준으로 적고,
// 저녁과 밤에는 [ParkTime.colors]가 바꿔 준다("공원 낮·저녁·밤" 시안).

/** 그림 한 칸이 지도에서 차지하는 크기(dp). */
internal const val ART_CELL = 2

/**
 * 지도 단위 [mapWidth] × [mapHeight] 크기의 픽셀 판. 색은 ARGB이고 0은 투명이다.
 * @param colors 그릴 때 바꿔 칠할 색. 없는 색은 그대로 칠한다.
 */
internal class PixelGrid(mapWidth: Int, mapHeight: Int, private val colors: Map<Int, Int> = emptyMap()) {
    val columns: Int = mapWidth / ART_CELL
    val rows: Int = mapHeight / ART_CELL
    val pixels = IntArray(columns * rows)

    fun rect(x: Int, y: Int, width: Int, height: Int, rgb: Int) {
        val color = OPAQUE or (colors[rgb] ?: rgb)
        val fromColumn = (x / ART_CELL).coerceIn(0, columns)
        val toColumn = ((x + width) / ART_CELL).coerceIn(0, columns)
        for (row in max(0, y / ART_CELL) until ((y + height) / ART_CELL).coerceAtMost(rows)) {
            pixels.fill(color, row * columns + fromColumn, row * columns + toColumn)
        }
    }

    /** 이미 칠한 색 위에 [alpha]만큼만 비치게 칠한다. */
    fun blendRect(x: Int, y: Int, width: Int, height: Int, rgb: Int, alpha: Float) {
        for (row in y / ART_CELL until (y + height) / ART_CELL) {
            for (column in x / ART_CELL until (x + width) / ART_CELL) {
                val index = row * columns + column
                pixels[index] = OPAQUE or mix(pixels[index], rgb, alpha)
            }
        }
    }

    private fun mix(under: Int, over: Int, alpha: Float): Int = listOf(16, 8, 0).fold(0) { mixed, shift ->
        val from = under shr shift and 0xFF
        val to = over shr shift and 0xFF
        mixed or ((from + (to - from) * alpha).roundToInt() shl shift)
    }

    /** 계단처럼 각진 타원. */
    fun blob(centerX: Int, centerY: Int, radiusX: Int, radiusY: Int, rgb: Int) {
        for (dy in -radiusY until radiusY step BLOCK) {
            val ratio = (dy + BLOCK / 2f) / radiusY
            val half = (radiusX * sqrt(max(0f, 1f - ratio * ratio)) / BLOCK).roundToInt() * BLOCK
            rect(centerX - half, centerY + dy, half * 2, BLOCK, rgb)
        }
    }

    private companion object {
        const val OPAQUE = 0xFF shl 24
        const val BLOCK = 8
    }
}

internal fun paintParkGround(time: ParkTime): PixelGrid =
    PixelGrid(ParkMap.WIDTH.toInt(), ParkMap.HEIGHT.toInt(), time.colors).apply {
        rect(0, 0, 1200, 2200, 0x6EB04A)
        paintSkyAndHills(time)
        paintGrass()
        paintPaths()
        paintPond()
        paintSea()
        paintReflection(time)
        paintMat()
        ROCKS.forEach { (x, y) -> paintRock(x, y) }
        FENCES.forEach { (x, y) -> paintFence(x, y) }
        FLOWERS.forEach { (x, y) -> paintFlower(x, y) }
    }

internal fun paintTree(time: ParkTime): PixelGrid =
    PixelGrid(ParkMap.TREE_WIDTH.toInt(), ParkMap.TREE_HEIGHT.toInt(), time.colors).apply {
    rect(48, 88, 16, 48, 0x7A5230)
    blob(56, 56, 56, 48, 0x3A6E22)
    blob(48, 48, 40, 32, 0x468028)
    blob(40, 40, 20, 16, 0x5C9A3A)
}

internal fun paintBench(time: ParkTime): PixelGrid =
    PixelGrid(ParkMap.BENCH_WIDTH.toInt(), ParkMap.BENCH_HEIGHT.toInt(), time.colors).apply {
    rect(12, 32, 8, 24, 0x6B4A2A)
    rect(92, 32, 8, 24, 0x6B4A2A)
    rect(0, 0, 112, 10, 0xB9834A)
    rect(0, 14, 112, 10, 0xB9834A)
    rect(0, 28, 112, 10, 0x9A6A38)
}

/** 꽃 세 송이. */
internal fun paintFlowers(time: ParkTime): PixelGrid =
    PixelGrid(48, 36, time.colors).apply { paintFlower(0, 0) }

private fun PixelGrid.paintSkyAndHills(time: ParkTime) {
    rect(0, 0, 1200, 416, 0xB0CCE8)
    when (time) {
        ParkTime.DAY -> Unit
        ParkTime.EVENING -> paintSunset()
        ParkTime.NIGHT -> paintNightSky()
    }
    listOf(
        intArrayOf(180, 104, 72, 16), intArrayOf(204, 88, 40, 24), intArrayOf(640, 224, 88, 16),
        intArrayOf(608, 208, 40, 24), intArrayOf(1010, 152, 64, 16), intArrayOf(1034, 136, 32, 16),
    ).forEach { (x, y, rx, ry) -> blob(x, y, rx, ry, 0xEAF3FB) }
    blob(200, 432, 280, 72, 0x8CBF6E)
    blob(700, 440, 320, 88, 0x8CBF6E)
    blob(1120, 432, 240, 96, 0x8CBF6E)
    rect(0, 416, 1200, 130, 0x6EB04A)
}

private fun PixelGrid.paintSunset() {
    rect(0, 0, 1200, 184, 0xCF939D)
    rect(0, 184, 1200, 128, 0xEAA78A)
    rect(0, 312, 1200, 104, 0xFAC793)
    blob(SUN_X, 368, 48, 48, 0xFFF3C0)
}

private fun PixelGrid.paintNightSky() {
    rect(0, 264, 1200, 152, 0x222E62)
    STARS.forEach { (x, y) -> rect(x, y, 4, 4, 0xB3BDE6) }
    blob(MOON_X, 144, 40, 40, 0xFFF3C9)
    rect(848, 128, 16, 8, MOON_MARK)
    rect(848, 136, 8, 8, MOON_MARK)
    rect(872, 152, 16, 16, MOON_MARK)
    rect(856, 160, 8, 8, MOON_MARK)
}

/** 해나 달 바로 아래 바다에 비친 옅은 빛. */
private fun PixelGrid.paintReflection(time: ParkTime) {
    val (centerX, color, alpha) = when (time) {
        ParkTime.DAY -> return
        ParkTime.EVENING -> Triple(SUN_X, 0xFFE9C0, 0.45f)
        ParkTime.NIGHT -> Triple(MOON_X, 0xDFE6FF, 0.35f)
    }
    REFLECTION.forEach { (x, y, width) -> blendRect(centerX + x, y, width, 8, color, alpha) }
}

private fun PixelGrid.paintGrass() {
    blob(1000, 760, 264, 296, 0x5FA641)
    blob(200, 640, 232, 104, 0x5FA641)
    blob(560, 1360, 280, 136, 0x5FA641)
    blob(620, 640, 136, 56, 0x5FA641)
    blob(1040, 760, 176, 216, 0x56A038)
    blob(240, 1440, 200, 96, 0x56A038)
    repeat(70) { i ->
        val x = (i * 397) % 1160 / 8 * 8 + 16
        val y = (i * 613) % 1080 / 8 * 8 + 490
        rect(x, y, 4, 10, 0x468028)
        rect(x + 8, y + 4, 4, 6, 0x468028)
    }
}

private fun PixelGrid.paintPaths() {
    val points = buildList {
        for (i in 0..50) {
            val t = i / 50f
            add((600 + 30 * sin(t * 3)) to (1140 + 500 * t))
            add(290f to (1520 + 120 * t))
        }
        PATH_CURVES.forEach { c ->
            for (i in 0..50) {
                val t = i / 50f
                val u = 1 - t
                add((u * u * c[0] + 2 * u * t * c[2] + t * t * c[4]) to (u * u * c[1] + 2 * u * t * c[3] + t * t * c[5]))
            }
        }
    }
    listOf(64 to 0xCDB07A, 48 to 0xE3CB98).forEach { (size, color) ->
        points.forEach { (x, y) -> rect(snap(x - size / 2), snap(y - size / 2), size, size, color) }
    }
}

private fun snap(value: Float): Int = (value / 8).roundToInt() * 8

private fun PixelGrid.paintPond() {
    val (cx, cy) = ParkMap.pond.center.x.toInt() to ParkMap.pond.center.y.toInt()
    blob(cx, cy, 184, 112, 0xCDB07A)
    blob(cx, cy, 168, 96, 0x6FB3DC)
    blob(cx - 8, cy - 8, 136, 64, 0x86C4E8)
    rect(120, 1048, 48, 6, 0xC4E4F5)
    rect(240, 1088, 64, 6, 0xC4E4F5)
    rect(176, 1120, 40, 6, 0xC4E4F5)
    blob(312, 1040, 24, 16, 0x4E9440)
    blob(128, 1112, 24, 16, 0x4E9440)
}

private fun PixelGrid.paintSea() {
    shore(1592, 12f, 0.4f, 0xCDB07A)
    shore(1600, 12f, 0.4f, 0xEAD6A6)
    repeat(12) { i -> rect(40 + (i * 277) % 1120, 1624 + (i * 13) % 32, 8, 6, 0xF7B7C5) }
    shore(1680, 14f, 1.6f, 0xF4FBFF)
    shore(1692, 14f, 1.6f, 0x9BD3EE)
    shore(1800, 18f, 2.7f, 0x7FC0E6)
    shore(1960, 20f, 0.9f, 0x68AEDA)
    repeat(34) { i ->
        rect((i * 331) % 1110 / 8 * 8, 1730 + (i * 197) % 440 / 8 * 8, 32 + (i % 3) * 16, 6, 0xC4E4F5)
    }
    blob(1060, 1820, 72, 32, 0x8E9488)
    blob(1090, 1800, 40, 24, 0x8E9488)
    blob(1052, 1808, 48, 16, 0xAEB4A6)
    blob(130, 2020, 64, 24, 0x8E9488)
    blob(122, 2012, 40, 12, 0xAEB4A6)
}

/** 물결 모양 경계 [top] 아래를 끝까지 채운다. */
private fun PixelGrid.shore(top: Int, wave: Float, phase: Float, rgb: Int) {
    for (x in 0 until 1200 step 16) {
        val y = top + snap(wave * sin(x / 110f + phase) + wave * 0.5f * sin(x / 47f + phase * 2))
        rect(x, y, 16, ParkMap.HEIGHT.toInt() - y, rgb)
    }
}

private fun PixelGrid.paintMat() {
    rect(200, 1440, 160, 96, 0xE58A7B)
    for (y in 1440..1504 step 32) rect(200, y, 160, 16, 0xF6E3D3)
}

private fun PixelGrid.paintRock(x: Int, y: Int) {
    blob(x + 32, y + 24, 32, 16, 0x8E9488)
    blob(x + 28, y + 20, 20, 12, 0xAEB4A6)
}

private fun PixelGrid.paintFence(x: Int, y: Int) {
    rect(x, y + 10, 96, 6, 0xB08A5A)
    rect(x, y + 24, 96, 6, 0xB08A5A)
    for (post in intArrayOf(8, 42, 78)) rect(x + post, y, 10, 40, 0x8A6236)
}

private fun PixelGrid.paintFlower(x: Int, y: Int) {
    rect(x + 8, y + 16, 4, 16, 0x3A6E22)
    rect(x + 24, y + 8, 4, 20, 0x3A6E22)
    rect(x + 38, y + 20, 4, 16, 0x3A6E22)
    rect(x + 4, y + 8, 12, 12, 0xF7B7C5)
    rect(x + 20, y, 12, 12, 0xFFF3D6)
    rect(x + 34, y + 12, 12, 12, 0xF6D25C)
    rect(x + 8, y + 12, 4, 4, 0xE08A3C)
    rect(x + 24, y + 4, 4, 4, 0xE08A3C)
    rect(x + 38, y + 16, 4, 4, 0xE08A3C)
}

private const val SUN_X = 432
private const val MOON_X = 864
private const val MOON_MARK = 0xE6D6A2
private val STARS = listOf(
    56 to 56, 212 to 184, 316 to 72, 404 to 272, 472 to 128, 548 to 48, 744 to 96, 760 to 288, 944 to 56, 1000 to 248,
    1124 to 64, 1148 to 216, 96 to 300, 300 to 236,
)

// 해·달의 가로 위치에서 떨어진 거리, 세로 위치, 너비
private val REFLECTION = listOf(
    Triple(-24, 1704, 48), Triple(-8, 1736, 40), Triple(-40, 1776, 64),
    Triple(-16, 1824, 48), Triple(-32, 1880, 72), Triple(8, 1944, 40),
)

// 길: 시작점, 휘는 지점, 끝점
private val PATH_CURVES: List<IntArray> = listOf(
    intArrayOf(600, 464, 640, 720, 600, 960),
    intArrayOf(600, 960, 520, 1180, 380, 1160),
    intArrayOf(600, 960, 720, 900, 900, 920),
    intArrayOf(600, 960, 600, 1220, 840, 1360),
    intArrayOf(380, 1160, 300, 1320, 290, 1430),
)
private val ROCKS = listOf(380 to 1050, 30 to 1190, 820 to 1060, 1100 to 1100)
private val FENCES = listOf(380 to 680, 476 to 680, 690 to 680, 786 to 680)
private val FLOWERS = listOf(
    700 to 760, 748 to 784, 470 to 800, 440 to 900, 390 to 990, 720 to 1390, 780 to 1430, 850 to 1400, 910 to 1450,
    970 to 1400, 1030 to 1440, 820 to 1500, 890 to 1520, 960 to 1490, 1030 to 1520, 1090 to 1470, 760 to 1510,
)
