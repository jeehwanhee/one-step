package com.jeepark.onestep.domain.model

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * 사용자가 만난 동물 한 마리. `users.pets` 맵에 [id]를 키로 저장한다([PetFields]).
 * 같은 종류를 여러 마리 만날 수 있어서 종류([animalId])가 아니라 [id]로 구분한다.
 *
 * @param animalId 동물 종류. animal_texts.txt의 [제목]과 같다.
 * @param name 사용자가 지어 준 이름.
 * @param metAt 만난 시각(epoch ms). 목록은 이 순서다.
 * @param inPark 공원에 나와 있는지. false면 쉬고 있다.
 * @param x 사용자가 옮겨 놓은 자리(지도 좌표, dp). 옮긴 적이 없으면 null이고 앱이 자리를 정한다.
 * @param personality 성격. personality_texts.txt의 [제목]과 같다. 성격이 생기기 전에 만난 동물은 비어 있다.
 * @param favoriteSpot 좋아하는 자리의 이름(FavoriteSpot). 이 필드가 생기기 전에 만난 동물은 비어 있다.
 */
@IgnoreExtraProperties
data class Pet(
    val id: String = "",
    val animalId: String = "",
    val name: String = "",
    val metAt: Long = 0L,
    val inPark: Boolean = true,
    val x: Double? = null,
    val y: Double? = null,
    val personality: String = "",
    val favoriteSpot: String = "",
)

/** 만난 순서대로 늘어놓은 동물들. */
fun User.petsInOrder(): List<Pet> = pets.values.sortedWith(compareBy({ it.metAt }, { it.id }))
