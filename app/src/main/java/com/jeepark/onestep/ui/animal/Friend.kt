package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.model.petsInOrder
import java.util.UUID

/**
 * 사용자가 만난 동물 한 마리([pet])와 그 종류의 그림·대사([animal]).
 * @param outfit 쓰고 있는 악세서리. 그리는 순서대로다.
 */
data class Friend(val pet: Pet, val animal: Animal, val outfit: List<Accessory> = emptyList()) {
    val id: String get() = pet.id
    val name: String get() = pet.name
    val personality: Personality = Personality.of(pet)
    val favoriteSpot: FavoriteSpot = FavoriteSpot.of(pet, animal.zone)

    /** 모자가 동물 그림보다 위로 올라온 높이(동물 그림의 칸). */
    val hatRise: Float
        get() {
            val fit = AccessoryRegistry.fitOf(animal.id) ?: return 0f
            return outfit.maxOfOrNull { (fit.spriteOf(it).height - fit.spotOf(it).bottom) / 2f }?.coerceAtLeast(0f) ?: 0f
        }

    // 종류의 대사와 성격의 대사가 섞여 나온다
    val messages: List<String> get() = animal.messages + personality.messages
    val petLines: List<String> get() = animal.petLines + personality.petLines
    val snackLines: List<String> get() = animal.snackLines + personality.snackLines
}

/** 만난 순서대로 늘어놓은 친구들. 이 버전의 앱이 모르는 종류는 뺀다. */
fun User.friends(): List<Friend> {
    val wardrobe = wardrobe()
    return petsInOrder().mapNotNull { pet ->
        AnimalRegistry.get(pet.animalId)?.let { Friend(pet, it, wardrobe.outfitOf(pet.id)) }
    }
}

/** 방금 만난 [animal]. 성격과 좋아하는 자리는 이때 정해진다. 이름을 지어 주기 전까지는 종류 이름으로 부른다. */
fun newPet(
    animal: Animal,
    metAt: Long,
    personality: Personality = Personality.drawRandom(),
    favoriteSpot: FavoriteSpot = FavoriteSpot.drawRandom(animal.zone),
): Pet = Pet(
    id = UUID.randomUUID().toString().replace("-", ""),
    animalId = animal.id,
    name = animal.name,
    metAt = metAt,
    personality = personality.id,
    favoriteSpot = favoriteSpot.id,
)
