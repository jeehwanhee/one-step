package com.jeepark.onestep.ui.park

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// 넓은 공원의 그림. 작은 픽셀 판에 한 번 그려 두고 화면에서는 크게 늘려 쓴다(매 프레임 다시 그리지 않는다).
// 좌표는 모두 지도 단위(dp)이고 물건 위치는 Figma "1단계 넓은 공원" 시안과 같다.

/** 그림 한 칸이 지도에서 차지하는 크기(dp). */
internal const val ART_CELL = 2

/** 지도 단위 [mapWidth] × [mapHeight] 크기의 픽셀 판. 색은 ARGB이고 0은 투명이다. */
internal class PixelGrid(mapWidth: Int, mapHeight: Int) {
    val columns: Int = mapWidth / ART_CELL
    val rows: Int = mapHeight / ART_CELL
    val pixels = IntArray(columns * rows)

    fun rect(x: Int, y: Int, width: Int, height: Int, rgb: Int) {
        val color = OPAQUE or rgb
        val fromColumn = (x / ART_CELL).coerceIn(0, columns)
        val toColumn = ((x + width) / ART_CELL).coerceIn(0, columns)
        for (row in max(0, y / ART_CELL) until ((y + height) / ART_CELL).coerceAtMost(rows)) {
            pixels.fill(color, row * columns + fromColumn, row * columns + toColumn)
        }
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

internal fun paintParkGround(): PixelGrid =
    PixelGrid(ParkMap.WIDTH.toInt(), ParkMap.HEIGHT.toInt()).apply {
        rect(0, 0, 1200, 2000, 0x6EB04A)
        paintSkyAndHills()
        paintGrass()
        paintPaths()
        paintPond()
        paintSea()
        paintMat()
        ROCKS.forEach { (x, y) -> paintRock(x, y) }
        FENCES.forEach { (x, y) -> paintFence(x, y) }
        FLOWERS.forEach { (x, y) -> paintFlower(x, y) }
    }

internal fun paintTree(): PixelGrid = PixelGrid(ParkMap.TREE_WIDTH.toInt(), ParkMap.TREE_HEIGHT.toInt()).apply {
    rect(48, 88, 16, 48, 0x7A5230)
    blob(56, 56, 56, 48, 0x3A6E22)
    blob(48, 48, 40, 32, 0x468028)
    blob(40, 40, 20, 16, 0x5C9A3A)
}

internal fun paintBench(): PixelGrid = PixelGrid(ParkMap.BENCH_WIDTH.toInt(), ParkMap.BENCH_HEIGHT.toInt()).apply {
    rect(12, 32, 8, 24, 0x6B4A2A)
    rect(92, 32, 8, 24, 0x6B4A2A)
    rect(0, 0, 112, 10, 0xB9834A)
    rect(0, 14, 112, 10, 0xB9834A)
    rect(0, 28, 112, 10, 0x9A6A38)
}

private fun PixelGrid.paintSkyAndHills() {
    rect(0, 0, 1200, 216, 0xB0CCE8)
    listOf(
        intArrayOf(180, 64, 72, 16), intArrayOf(204, 48, 40, 24), intArrayOf(640, 96, 88, 16),
        intArrayOf(608, 80, 40, 24), intArrayOf(1010, 56, 64, 16), intArrayOf(1034, 40, 32, 16),
    ).forEach { (x, y, rx, ry) -> blob(x, y, rx, ry, 0xEAF3FB) }
    blob(200, 232, 280, 72, 0x8CBF6E)
    blob(700, 240, 320, 88, 0x8CBF6E)
    blob(1120, 232, 240, 96, 0x8CBF6E)
    rect(0, 216, 1200, 130, 0x6EB04A)
}

private fun PixelGrid.paintGrass() {
    blob(1000, 560, 264, 296, 0x5FA641)
    blob(200, 440, 232, 104, 0x5FA641)
    blob(560, 1160, 280, 136, 0x5FA641)
    blob(620, 440, 136, 56, 0x5FA641)
    blob(1040, 560, 176, 216, 0x56A038)
    blob(240, 1240, 200, 96, 0x56A038)
    repeat(70) { i ->
        val x = (i * 397) % 1160 / 8 * 8 + 16
        val y = (i * 613) % 1080 / 8 * 8 + 290
        rect(x, y, 4, 10, 0x468028)
        rect(x + 8, y + 4, 4, 6, 0x468028)
    }
}

private fun PixelGrid.paintPaths() {
    val points = buildList {
        for (i in 0..50) {
            val t = i / 50f
            add((600 + 30 * sin(t * 3)) to (940 + 500 * t))
            add(290f to (1320 + 120 * t))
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
    rect(120, 848, 48, 6, 0xC4E4F5)
    rect(240, 888, 64, 6, 0xC4E4F5)
    rect(176, 920, 40, 6, 0xC4E4F5)
    blob(312, 840, 24, 16, 0x4E9440)
    blob(128, 912, 24, 16, 0x4E9440)
}

private fun PixelGrid.paintSea() {
    shore(1392, 12f, 0.4f, 0xCDB07A)
    shore(1400, 12f, 0.4f, 0xEAD6A6)
    repeat(12) { i -> rect(40 + (i * 277) % 1120, 1424 + (i * 13) % 32, 8, 6, 0xF7B7C5) }
    shore(1480, 14f, 1.6f, 0xF4FBFF)
    shore(1492, 14f, 1.6f, 0x9BD3EE)
    shore(1600, 18f, 2.7f, 0x7FC0E6)
    shore(1760, 20f, 0.9f, 0x68AEDA)
    repeat(34) { i ->
        rect((i * 331) % 1110 / 8 * 8, 1530 + (i * 197) % 440 / 8 * 8, 32 + (i % 3) * 16, 6, 0xC4E4F5)
    }
    blob(1060, 1620, 72, 32, 0x8E9488)
    blob(1090, 1600, 40, 24, 0x8E9488)
    blob(1052, 1608, 48, 16, 0xAEB4A6)
    blob(130, 1820, 64, 24, 0x8E9488)
    blob(122, 1812, 40, 12, 0xAEB4A6)
}

/** 물결 모양 경계 [top] 아래를 끝까지 채운다. */
private fun PixelGrid.shore(top: Int, wave: Float, phase: Float, rgb: Int) {
    for (x in 0 until 1200 step 16) {
        val y = top + snap(wave * sin(x / 110f + phase) + wave * 0.5f * sin(x / 47f + phase * 2))
        rect(x, y, 16, 2000 - y, rgb)
    }
}

private fun PixelGrid.paintMat() {
    rect(200, 1240, 160, 96, 0xE58A7B)
    for (y in 1240..1304 step 32) rect(200, y, 160, 16, 0xF6E3D3)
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

// 길: 시작점, 휘는 지점, 끝점
private val PATH_CURVES: List<IntArray> = listOf(
    intArrayOf(600, 264, 640, 520, 600, 760),
    intArrayOf(600, 760, 520, 980, 380, 960),
    intArrayOf(600, 760, 720, 700, 900, 720),
    intArrayOf(600, 760, 600, 1020, 840, 1160),
    intArrayOf(380, 960, 300, 1120, 290, 1230),
)
private val ROCKS = listOf(380 to 850, 30 to 990, 820 to 860, 1100 to 900)
private val FENCES = listOf(380 to 480, 476 to 480, 690 to 480, 786 to 480)
private val FLOWERS = listOf(
    700 to 560, 748 to 584, 470 to 600, 440 to 700, 390 to 790, 720 to 1190, 780 to 1230, 850 to 1200, 910 to 1250,
    970 to 1200, 1030 to 1240, 820 to 1300, 890 to 1320, 960 to 1290, 1030 to 1320, 1090 to 1270, 760 to 1310,
)
