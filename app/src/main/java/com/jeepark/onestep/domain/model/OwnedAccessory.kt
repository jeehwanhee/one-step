package com.jeepark.onestep.domain.model

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * 사용자가 산 악세서리 하나. `users.accessories` 맵에 [id]를 키로 저장한다([OwnedAccessoryFields]).
 * 같은 종류를 여러 개 살 수 있어서 종류([accessoryId])가 아니라 [id]로 구분한다.
 * 쓰는 친구를 악세서리 쪽에 적으므로, 하나를 두 마리가 함께 쓸 수 없다.
 *
 * @param accessoryId 악세서리 종류. accessory_texts.txt의 [제목]과 같다.
 * @param boughtAt 산 시각(epoch ms). 목록은 이 순서다.
 * @param petId 쓰고 있는 친구의 [Pet.id]. 아무도 안 쓰면 null.
 */
@IgnoreExtraProperties
data class OwnedAccessory(
    val id: String = "",
    val accessoryId: String = "",
    val boughtAt: Long = 0L,
    val petId: String? = null,
)
