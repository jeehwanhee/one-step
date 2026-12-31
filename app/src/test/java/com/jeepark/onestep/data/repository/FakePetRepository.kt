package com.jeepark.onestep.data.repository

import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.rules.BuyResult
import com.jeepark.onestep.domain.rules.MEET_COST
import com.jeepark.onestep.domain.rules.MeetResult
import com.jeepark.onestep.domain.rules.PARK_CAPACITY
import com.jeepark.onestep.domain.rules.STARTER_PAW_PRINTS
import com.jeepark.onestep.domain.rules.meetPet
import com.jeepark.onestep.domain.rules.purchase

/** 테스트용 가짜 PetRepository. 실제처럼 [users]와 같은 사용자 문서를 바꿔서 구독자에게도 전달된다. */
class FakePetRepository(
    private val users: FakeUserRepository,
    var failure: Exception? = null,
) : PetRepository {

    private fun <T> change(block: (User) -> T): Result<T> {
        failure?.let { return Result.failure(it) }
        val user = users.user ?: return Result.failure(IllegalStateException("사용자 문서가 없습니다"))
        return runCatching { block(user) }
    }

    private fun changePet(petId: String, edit: (Pet) -> Pet): Result<Unit> = change { user ->
        users.user = user.copy(pets = user.pets + (petId to edit(user.pets.getValue(petId))))
    }

    override suspend fun grantStarter(pet: Pet): Result<Boolean> = change { user ->
        if (user.pets.isNotEmpty()) return@change false
        users.user = user.copy(pets = mapOf(pet.id to pet), pawPrints = user.pawPrints + STARTER_PAW_PRINTS)
        true
    }

    override suspend fun meet(newcomer: Pet): Result<MeetResult> = change { user ->
        meetPet(user, newcomer).also { result ->
            if (result is MeetResult.Met) {
                users.user = user.copy(
                    pets = user.pets + (result.pet.id to result.pet),
                    pawPrints = user.pawPrints - MEET_COST,
                )
            }
        }
    }

    override suspend fun rename(petId: String, name: String) = changePet(petId) { it.copy(name = name) }

    override suspend fun savePosition(petId: String, x: Float, y: Float) =
        changePet(petId) { it.copy(x = x.toDouble(), y = y.toDouble()) }

    override suspend fun setParkMembers(petIds: Set<String>): Result<Unit> = change { user ->
        require(petIds.size <= PARK_CAPACITY)
        users.user = user.copy(pets = user.pets.mapValues { (id, pet) -> pet.copy(inPark = id in petIds) })
    }

    override suspend fun buyAccessory(item: OwnedAccessory, price: Int, takenOff: Set<String>): Result<BuyResult> = change { user ->
        purchase(user, item, price).also { result ->
            if (result == BuyResult.BOUGHT) {
                val others = user.accessories.mapValues { (id, owned) -> if (id in takenOff) owned.copy(petId = null) else owned }
                users.user = user.copy(accessories = others + (item.id to item), pawPrints = user.pawPrints - price)
            }
        }
    }

    override suspend fun setWearers(changes: Map<String, String?>): Result<Unit> = change { user ->
        users.user = user.copy(
            accessories = user.accessories + changes.mapValues { (id, petId) -> user.accessories.getValue(id).copy(petId = petId) }
        )
    }
}
