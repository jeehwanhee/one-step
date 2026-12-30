package com.jeepark.onestep.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.snapshots
import com.jeepark.onestep.domain.model.FirestorePaths
import com.jeepark.onestep.domain.model.Gender
import com.jeepark.onestep.domain.model.InitQuestions
import com.jeepark.onestep.domain.model.IsolatedRecordFields
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.model.UserFields
import com.jeepark.onestep.domain.service.isolationScore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val NO_USER_DOCUMENT = "사용자 문서가 없습니다"

/**
 * 문서가 없다고 나왔지만 아직 서버가 확인해 주지 않았는지. 이때는 곧 문서가 다시 나올 수 있으므로 오류로 보지 않는다.
 *  - 기기에 저장된 내용만 보고 먼저 알려 준 경우([isFromCache])
 *  - 계정을 삭제하는 중인 경우([hasPendingWrites]). 삭제가 거절되면 되살아난다.
 */
internal fun isUnconfirmedAbsence(exists: Boolean, isFromCache: Boolean, hasPendingWrites: Boolean): Boolean =
    !exists && (isFromCache || hasPendingWrites)

class UserRepositoryImpl(private val auth: AuthRepository) : UserRepository {
    private val db = Firebase.firestore

    private fun requireUid(): String =
        auth.currentUid ?: throw IllegalStateException("로그인된 사용자가 없습니다")

    private fun userDoc(uid: String) = db.collection(FirestorePaths.USERS).document(uid)

    override suspend fun saveInitUser(nickname: String, age: Int, gender: Gender): Result<Unit> = suspendRunCatching {
        val uid = requireUid()
        val email = auth.currentEmail ?: throw IllegalStateException("사용자 이메일을 가져올 수 없습니다")

        val user = User(
            uid = uid,
            email = email,
            nickname = nickname,
            age = age,
            gender = gender.storedValue,
        )
        userDoc(uid).set(user).awaitCompletion()
    }

    override suspend fun getUser(): Result<User> = suspendRunCatching {
        val uid = requireUid()
        val document = userDoc(uid).get().await()
        document.toObject(User::class.java) ?: throw IllegalStateException(NO_USER_DOCUMENT)
    }

    override fun observeUser(): Flow<User> = flow {
        val uid = requireUid()
        emitAll(
            // 문서가 없다는 것을 서버가 확인하면 메타데이터만 바뀌므로, 그 변화도 받아야 정말 없는 경우를 알 수 있다
            userDoc(uid).snapshots(MetadataChanges.INCLUDE)
                .filterNot { isUnconfirmedAbsence(it.exists(), it.metadata.isFromCache, it.metadata.hasPendingWrites()) }
                .map { snapshot -> snapshot.toObject(User::class.java) ?: throw IllegalStateException(NO_USER_DOCUMENT) }
                .distinctUntilChanged()
        )
    }

    override suspend fun saveInitQuestions(data: InitQuestions): Result<Unit> = suspendRunCatching {
        val uid = requireUid()
        val user = getUser().getOrThrow()

        val score = isolationScore(user.age, Gender.fromStored(user.gender), data)
        val now = System.currentTimeMillis()
        val historyEntry = mapOf(
            IsolatedRecordFields.SCORE to score,
            IsolatedRecordFields.RECORDED_AT to now
        )

        userDoc(uid)
            .update(
                UserFields.INIT_QUESTIONS, data,
                UserFields.ISOLATED, score,
                UserFields.ISOLATED_LAST_MODIFIED, now,
                UserFields.QUESTS_SINCE_ASSESSMENT, 0,
                UserFields.ISOLATED_HISTORY, FieldValue.arrayUnion(historyEntry)
            )
            .awaitCompletion()
    }

    override suspend fun getUserFromServer(uid: String): Result<User?> = suspendRunCatching {
        val doc = userDoc(uid).get(Source.SERVER).await()
        // 문서가 없으면 null(신규 사용자). 문서를 읽지 못한 경우(예: 모델 변환 실패)는 예외로 실패 처리해서
        // 기존 사용자를 신규 사용자로 착각해 가입 화면으로 보내지 않는다.
        if (doc.exists()) doc.toObject(User::class.java) else null
    }

    override suspend fun updateLastAccessDate(uid: String, timestamp: Long): Result<Unit> = suspendRunCatching {
        userDoc(uid).update(UserFields.LAST_ACCESS_DATE, timestamp).awaitCompletion()
    }

    override suspend fun incrementDailyQuestCount(
        uid: String,
        sameDayAsLast: Boolean,
        today: String
    ): Result<Unit> = suspendRunCatching {
        val update: Map<String, Any> = if (sameDayAsLast) {
            mapOf(UserFields.DAILY_QUEST_COUNT to FieldValue.increment(1))
        } else {
            mapOf(UserFields.DAILY_QUEST_COUNT to 1, UserFields.DAILY_QUEST_DATE to today)
        }
        userDoc(uid).update(update).awaitCompletion()
    }

    override suspend fun applyQuestCompletion(
        uid: String,
        progress: Int,
        tier: Int,
        difficultyQueue: List<Double>,
        resultsQueue: List<Int>,
        prevQuestMap: Map<String, Any>,
        earnedPawPrints: Int,
    ): Result<Unit> = suspendRunCatching {
        userDoc(uid).update(
            mapOf(
                UserFields.PROGRESS to progress,
                UserFields.TIER to tier,
                UserFields.DIFFICULTY_QUEUE to difficultyQueue,
                UserFields.QUEST_RESULTS_QUEUE to resultsQueue,
                UserFields.PAW_PRINTS to FieldValue.increment(earnedPawPrints.toLong()),
                UserFields.PREV_QUESTS to FieldValue.arrayUnion(prevQuestMap),
                UserFields.QUESTS_SINCE_ASSESSMENT to FieldValue.increment(1)
            )
        ).awaitCompletion()
    }

    override suspend fun applyGiveUp(
        uid: String,
        resultsQueue: List<Int>,
        giveUpEntry: Map<String, Any>
    ): Result<Unit> = suspendRunCatching {
        userDoc(uid).update(
            mapOf(
                UserFields.QUEST_RESULTS_QUEUE to resultsQueue,
                UserFields.GIVE_UP_REASONS to FieldValue.arrayUnion(giveUpEntry)
            )
        ).awaitCompletion()
    }

    override suspend fun updateNotificationAgreed(uid: String, agreed: Boolean): Result<Unit> = suspendRunCatching {
        userDoc(uid).update(UserFields.NOTIFICATION_AGREED, agreed).awaitCompletion()
    }

    override suspend fun deleteUser(uid: String): Result<Unit> = suspendRunCatching {
        userDoc(uid).delete().awaitCompletion()
    }
}
