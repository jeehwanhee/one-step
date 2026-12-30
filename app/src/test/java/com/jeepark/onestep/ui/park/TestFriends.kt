package com.jeepark.onestep.ui.park

import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.Friend

/** 테스트용 친구. 따로 정하지 않으면 종류 id를 그대로 그 친구의 id로 쓴다. */
internal fun friend(animalId: String, id: String = animalId, name: String = animalId, spot: MapPoint? = null): Friend =
    Friend(
        pet = Pet(id = id, animalId = animalId, name = name, x = spot?.x?.toDouble(), y = spot?.y?.toDouble()),
        animal = checkNotNull(AnimalRegistry.get(animalId)),
    )

/** 동물마다 한 마리씩. */
internal fun List<Animal>.asFriends(): List<Friend> =
    map { Friend(Pet(id = it.id, animalId = it.id, name = it.name), it) }
