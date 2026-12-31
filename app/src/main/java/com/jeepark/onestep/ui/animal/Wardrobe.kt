package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.User
import java.util.UUID

/** 사용자가 가진 악세서리 하나([owned])와 그 종류([accessory]). */
data class Wearable(val owned: OwnedAccessory, val accessory: Accessory) {
    val id: String get() = owned.id
    /** 쓰고 있는 친구의 id. 아무도 안 쓰면 null. */
    val wearerId: String? get() = owned.petId
}

/** 산 순서대로 늘어놓은 악세서리. 이 버전의 앱이 모르는 종류는 뺀다. */
fun User.wardrobe(): List<Wearable> = accessories.values
    .sortedWith(compareBy({ it.boughtAt }, { it.id }))
    .mapNotNull { owned -> AccessoryRegistry.get(owned.accessoryId)?.let { Wearable(owned, it) } }

/** 지금 쓴 것들에 [accessory]를 더한 차림. 같은 곳에 쓰던 것은 벗는다. */
fun List<Accessory>.wearing(accessory: Accessory): List<Accessory> =
    (filter { it.slot != accessory.slot } + accessory).sortedBy { it.slot }

/** [petId]가 쓰고 있는 것들. 그리는 순서대로다. */
internal fun List<Wearable>.outfitOf(petId: String): List<Accessory> =
    filter { it.wearerId == petId }.fold(emptyList()) { outfit, item -> outfit.wearing(item.accessory) }

/**
 * [petId]가 [slot]에 [chosenId]만 쓰게 하려면 바꿔야 하는 것: 악세서리 id → 쓰는 친구 id(벗으면 null).
 * 다른 친구가 쓰던 것이면 이쪽으로 옮겨 온다.
 */
fun List<Wearable>.dressChanges(petId: String, slot: AccessorySlot, chosenId: String?): Map<String, String?> =
    filter { it.accessory.slot == slot }.mapNotNull { item ->
        when {
            item.id == chosenId && item.wearerId != petId -> item.id to petId
            item.id != chosenId && item.wearerId == petId -> item.id to null
            else -> null
        }
    }.toMap()

/** 방금 산 [accessory]. [petId]가 바로 쓴다. */
fun newOwnedAccessory(accessory: Accessory, boughtAt: Long, petId: String): OwnedAccessory = OwnedAccessory(
    id = UUID.randomUUID().toString().replace("-", ""),
    accessoryId = accessory.id,
    boughtAt = boughtAt,
    petId = petId,
)
