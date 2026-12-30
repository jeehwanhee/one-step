package com.jeepark.onestep.ui.animal

/**
 * 앱에 나오는 동물 한 마리의 모든 정보. 목록은 [AnimalRegistry]에, 내용은 animal_texts.txt에 있다.
 * 동물은 순서(인덱스)가 아니라 고정 문자열 [id]로 식별한다.
 *
 * @param unlockTier 동물을 늘어놓는 순서. 새 친구는 티어와 상관없이 [drawWeight]대로 만난다.
 * @param drawWeight 새 친구로 나올 비율. 전체 합에서 차지하는 만큼 나오고, 0이면 나오지 않는다.
 * @param zone 공원에서 돌아다니고 놓일 수 있는 곳.
 * @param walkSpeed 공원에서 움직이는 빠르기(1초에 가는 맵 거리, dp). 0이면 스스로 움직이지 않는다.
 * @param size 공원에서 그리는 크기의 배율. 1이면 다른 동물과 픽셀 크기가 같다.
 * @param messages 눌렀을 때 말풍선으로 나오는 대사 중 하나가 무작위로 뽑힌다.
 * @param petLines 쓰다듬었을 때의 대사.
 * @param snackLines 간식을 줬을 때의 대사.
 */
data class Animal(
    val id: String,
    val name: String,
    val unlockTier: Int,
    val drawWeight: Int,
    val sprite: PixelSprite,
    val zone: AnimalZone,
    val walkSpeed: Float,
    val size: Float = 1f,
    val messages: List<String>,
    val petLines: List<String>,
    val snackLines: List<String>,
    val profile: AnimalProfile,
)

/** 동물이 사는 곳. 이 밖에는 놓을 수 없다. */
enum class AnimalZone {
    LAND,
    SEA,
    /** 땅과 바다 위 어디든. */
    SKY,
    LAND_AND_POND,
}

/** 친구들 화면의 동물 프로필 카드에 표시되는 정보. */
data class AnimalProfile(
    val personality: String,
    val likes: String,
    val habitat: String,
)
