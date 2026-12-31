package com.jeepark.onestep.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.firestore
import com.jeepark.onestep.domain.model.FirestorePaths
import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.OwnedAccessoryFields
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.PetFields
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.model.UserFields
import com.jeepark.onestep.domain.rules.BuyResult
import com.jeepark.onestep.domain.rules.MEET_COST
import com.jeepark.onestep.domain.rules.MeetResult
import com.jeepark.onestep.domain.rules.PARK_CAPACITY
import com.jeepark.onestep.domain.rules.STARTER_PAW_PRINTS
import com.jeepark.onestep.domain.rules.purchase
import com.jeepark.onestep.domain.rules.meetPet
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class PetRepositoryImpl(private val auth: AuthRepository) : PetRepository {
    private val db = Firebase.firestore

    private fun userDoc(): DocumentReference {
        val uid = auth.currentUid ?: throw IllegalStateException("로그인된 사용자가 없습니다")
        return db.collection(FirestorePaths.USERS).document(uid)
    }

    override suspend fun grantStarter(pet: Pet): Result<Boolean> = suspendRunCatching {
        changeUser { user, doc ->
            if (user.pets.isNotEmpty()) return@changeUser false
            update(doc, mapOf(
                petPath(pet.id) to pet,
                UserFields.PAW_PRINTS to FieldValue.increment(STARTER_PAW_PRINTS.toLong()),
            ))
            true
        }
    }

    override suspend fun meet(newcomer: Pet): Result<MeetResult> = suspendRunCatching {
        changeUser { user, doc ->
            val result = meetPet(user, newcomer)
            if (result is MeetResult.Met) {
                update(doc, mapOf(
                    petPath(result.pet.id) to result.pet,
                    UserFields.PAW_PRINTS to FieldValue.increment(-MEET_COST.toLong()),
                ))
            }
            result
        }
    }

    override suspend fun rename(petId: String, name: String): Result<Unit> = suspendRunCatching {
        userDoc().update(petPath(petId, PetFields.NAME), name).awaitCompletion()
    }

    override suspend fun savePosition(petId: String, x: Float, y: Float): Result<Unit> = suspendRunCatching {
        userDoc().update(
            mapOf(petPath(petId, PetFields.X) to x.toDouble(), petPath(petId, PetFields.Y) to y.toDouble())
        ).awaitCompletion()
    }

    override suspend fun setParkMembers(petIds: Set<String>): Result<Unit> = suspendRunCatching {
        require(petIds.size <= PARK_CAPACITY) { "공원에는 ${PARK_CAPACITY}마리까지 있을 수 있습니다" }
        changeUser { user, doc ->
            val changes = user.pets.values
                .filter { it.inPark != (it.id in petIds) }
                .associate { petPath(it.id, PetFields.IN_PARK) to (it.id in petIds) }
            if (changes.isNotEmpty()) update(doc, changes)
        }
    }

    override suspend fun buyAccessory(item: OwnedAccessory, price: Int, takenOff: Set<String>): Result<BuyResult> =
        suspendRunCatching {
            changeUser { user, doc ->
                purchase(user, item, price).also { result ->
                    if (result == BuyResult.BOUGHT) {
                        update(doc, takenOff.associate { wearerPath(it) to null } + mapOf(
                            "${UserFields.ACCESSORIES}.${item.id}" to item,
                            UserFields.PAW_PRINTS to FieldValue.increment(-price.toLong()),
                        ))
                    }
                }
            }
        }

    override suspend fun setWearers(changes: Map<String, String?>): Result<Unit> = suspendRunCatching {
        if (changes.isNotEmpty()) userDoc().update(changes.mapKeys { (id, _) -> wearerPath(id) }).awaitCompletion()
    }

    /**
     * 서버의 최신 사용자 문서를 읽고 [change]가 정한 대로 한 번에 바꾼다.
     * 그사이 다른 곳에서 문서가 바뀌면 Firestore가 [change]를 다시 부른다.
     */
    private suspend fun <T : Any> changeUser(change: Transaction.(User, DocumentReference) -> T): T {
        val doc = userDoc()
        val outcome = withTimeoutOrNull(TIMEOUT_MILLIS) {
            try {
                db.runTransaction { transaction ->
                    val user = checkNotNull(transaction.get(doc).toObject(User::class.java)) { "사용자 문서가 없습니다" }
                    transaction.change(user, doc)
                }.await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) throw OfflineException()
                throw e
            }
        }
        return outcome ?: throw OfflineException()
    }

    private fun petPath(petId: String, field: String? = null): String =
        listOfNotNull(UserFields.PETS, petId, field).joinToString(".")

    private fun wearerPath(accessoryId: String): String =
        "${UserFields.ACCESSORIES}.$accessoryId.${OwnedAccessoryFields.PET_ID}"

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
