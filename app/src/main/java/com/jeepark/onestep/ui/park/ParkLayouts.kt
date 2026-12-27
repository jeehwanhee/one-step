package com.jeepark.onestep.ui.park

// 로그인·가입·설문 화면의 배경(ParkBackground)에서 병아리가 놓이는 자리와 그 계산.
// 화면을 그리지 않는 순수 데이터·계산이다. 메인 화면의 공원은 ParkMap.kt에 있다.

/**
 * 병아리의 자리. 값은 모두 영역에 대한 비율(0..1)이다.
 * @param x 가로 위치(그림 왼쪽 끝 기준).
 * @param y 지면 영역 안에서의 세로 위치.
 */
internal data class AnimalPlacement(val x: Float, val y: Float)

/** 병아리 자리 4곳. 앱을 켤 때마다 하나가 무작위로 골라진다. */
internal val CHICK_PLACEMENTS: List<AnimalPlacement> = listOf(
    AnimalPlacement(0.68f, 0.42f),
    AnimalPlacement(0.48f, 0.58f),
    AnimalPlacement(0.63f, 0.10f),
    AnimalPlacement(0.06f, 0.0f),
)

/**
 * 그림 윗변의 y 좌표(px). 영역의 1/3 ~ 88% 사이에서 [AnimalPlacement.y] 비율만큼 내려온다.
 * @param areaHeight 공원 영역의 높이(px)
 * @param animalHeight 그림의 높이(px)
 */
internal fun animalTopY(placement: AnimalPlacement, areaHeight: Float, animalHeight: Float): Float {
    val top = areaHeight / 3f
    val range = (areaHeight * 0.88f - animalHeight - top).coerceAtLeast(0f)
    return top + placement.y * range
}
