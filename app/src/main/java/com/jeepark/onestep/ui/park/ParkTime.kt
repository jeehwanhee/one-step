package com.jeepark.onestep.ui.park

import androidx.compose.ui.graphics.Color
import java.time.LocalTime

// 폰 시계에 따라 바뀌는 공원의 시간대와 색. 색은 Figma "공원 낮·저녁·밤" 시안과 같다.

internal enum class ParkTime {
    DAY, EVENING, NIGHT;

    /** 낮 그림의 색을 이 시간대의 색으로 바꾸는 표. */
    val colors: Map<Int, Int>
        get() = when (this) {
            DAY -> emptyMap()
            EVENING -> RECOLORS.associate { it.day to it.evening }
            NIGHT -> RECOLORS.associate { it.day to it.night }
        }

    /** 동물 그림에 곱하는 색. 흰색에 가까울수록 원래 색 그대로이고, 어두울수록 동물도 어두워진다. */
    val animalTint: Color
        get() = when (this) {
            DAY -> Color.White
            EVENING -> Color(0xFFFFEBD2)
            NIGHT -> Color(0xFFB4BEE1)
        }

    companion object {
        private const val DAY_STARTS = 6
        private const val EVENING_STARTS = 17
        private const val NIGHT_STARTS = 20

        fun at(time: LocalTime): ParkTime = when (time.hour) {
            in DAY_STARTS until EVENING_STARTS -> DAY
            in EVENING_STARTS until NIGHT_STARTS -> EVENING
            else -> NIGHT
        }
    }
}

private class Recolor(val day: Int, val evening: Int, val night: Int)

private val RECOLORS = listOf(
    Recolor(0xB0CCE8, 0xF3A57A, 0x1C2654), // 하늘
    Recolor(0xEAF3FB, 0xE6B3A9, 0x27346A), // 구름
    Recolor(0x8CBF6E, 0xA3995A, 0x26454F), // 언덕
    Recolor(0x6EB04A, 0x9AA64A, 0x2F5B4A), // 잔디
    Recolor(0x5FA641, 0x8A9A42, 0x2A5345), // 짙은 잔디
    Recolor(0x56A038, 0x7F913D, 0x264C41), // 더 짙은 잔디
    Recolor(0x468028, 0x66772F, 0x1F4240), // 풀·나뭇잎
    Recolor(0xCDB07A, 0xC99A62, 0x5F6470), // 길·모래 테두리
    Recolor(0xE3CB98, 0xEDBD84, 0x7C7F88), // 길
    Recolor(0x6FB3DC, 0xC98A8E, 0x2A4A80), // 연못 가장자리
    Recolor(0x86C4E8, 0xE3A690, 0x34599A), // 연못
    Recolor(0xC4E4F5, 0xFFE0B0, 0x6F96D2), // 물결
    Recolor(0x4E9440, 0x6F803A, 0x2B6050), // 연잎
    Recolor(0xEAD6A6, 0xF0C48E, 0x8D8C98), // 모래사장
    Recolor(0xF7B7C5, 0xF2A09C, 0xB48AB0), // 분홍 꽃·조개
    Recolor(0xF4FBFF, 0xFFE9D0, 0xB9CDF0), // 파도 거품
    Recolor(0x9BD3EE, 0xE7A893, 0x35609E), // 얕은 바다
    Recolor(0x7FC0E6, 0xC98A98, 0x294D87), // 바다
    Recolor(0x68AEDA, 0x9A74A0, 0x1F3C70), // 깊은 바다
    Recolor(0x8E9488, 0x8A7A78, 0x4C5670), // 돌 그늘
    Recolor(0xAEB4A6, 0xB59A88, 0x68738E), // 돌
    Recolor(0xE58A7B, 0xD9705F, 0x8A5468), // 돗자리 줄무늬
    Recolor(0xF6E3D3, 0xF7CFAE, 0xA9A3B8), // 돗자리
    Recolor(0x7A5230, 0x6E4430, 0x3B3440), // 나무줄기
    Recolor(0x3A6E22, 0x55652A, 0x17363A), // 나뭇잎 그늘·꽃줄기
    Recolor(0x5C9A3A, 0xA39A42, 0x3A6B58), // 나뭇잎 밝은 곳
    Recolor(0xFFF3D6, 0xFFE2B0, 0xC3C3D8), // 흰 꽃
    Recolor(0xF6D25C, 0xF5B94A, 0xB09A68), // 노란 꽃
    Recolor(0xE08A3C, 0xD06A30, 0x7D6058), // 꽃술
    Recolor(0xB08A5A, 0xA8754A, 0x5A5260), // 울타리 가로대
    Recolor(0x8A6236, 0x7D5030, 0x443E50), // 울타리 기둥
    Recolor(0x6B4A2A, 0x5D3C28, 0x332E3C), // 벤치 다리
    Recolor(0xB9834A, 0xB8733F, 0x625462), // 벤치
    Recolor(0x9A6A38, 0x955A32, 0x4E4454), // 벤치 그늘
)
