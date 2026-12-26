package com.jeepark.onestep.ui.animal

/**
 * 앱에 나오는 동물 한 마리의 모든 정보. 목록은 [AnimalRegistry]에 있다.
 * 동물은 순서(인덱스)가 아니라 고정 문자열 [id]로 식별한다.
 *
 * @param unlockTier 이 티어에 도달하면 해금된다.
 * @param zone 공원에서 돌아다니고 놓일 수 있는 곳.
 * @param walkSpeed 공원에서 움직이는 빠르기(1초에 가는 맵 거리, dp).
 * @param spriteFacesRight 스프라이트 원본이 오른쪽을 보고 있는지. 반대쪽으로 갈 때 좌우로 뒤집어 그린다.
 * @param messages 눌렀을 때 말풍선으로 나오는 대사 중 하나가 무작위로 뽑힌다.
 * @param petLines 쓰다듬었을 때의 대사.
 * @param snackLines 간식을 줬을 때의 대사.
 */
data class Animal(
    val id: String,
    val name: String,
    val unlockTier: Int,
    val sprite: PixelSprite,
    val zone: AnimalZone,
    val walkSpeed: Float,
    val spriteFacesRight: Boolean,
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

/** 진척도 화면의 동물 프로필 카드에 표시되는 정보. */
data class AnimalProfile(
    val personality: String,
    val likes: String,
    val habitat: String,
)
