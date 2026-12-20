package com.jeepark.onestep.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import com.jeepark.onestep.domain.model.FirestorePaths
import com.jeepark.onestep.domain.model.GiveUpReason
import com.jeepark.onestep.domain.model.Quest
import com.jeepark.onestep.domain.model.QuestFields
import com.jeepark.onestep.domain.service.SAMPLE_SIZE
import com.jeepark.onestep.domain.service.randomSelection
import com.jeepark.onestep.domain.service.resolvePlaceholders
import com.jeepark.onestep.domain.service.sampleByRatio
import kotlinx.coroutines.CancellationException
import kotlin.random.Random

/**
 * 퀘스트 후보를 모아 사용자에게 보여줄 목록을 만든다. 각 단계의 규칙은 순수 함수(QuestSelection·PlaceholderResolver 등)에,
 * 외부 접근은 주입받은 구성요소(캐시·추천)에 있고, 이 클래스는 순서를 조립한다.
 */
class QuestRepositoryImpl(
    private val questsCache: VersionedCache<Quest>,
    private val ranker: QuestRanker,
    private val random: Random = Random.Default,
) : QuestRepository {

    // 포기 사유 기록에만 쓰므로 그 기능을 실제로 쓸 때까지 Firebase에 접근하지 않는다
    private val db by lazy { Firebase.firestore }

    override suspend fun fetchFilteredQuests(
        ratios: List<Double>,
        useGemini: Boolean
    ): List<Quest> {
        // 1. quests 컬렉션 로드 (버전 키 캐싱)
        val allQuests = questsCache.load().filter { it.questName.isNotEmpty() }
        if (allQuests.isEmpty()) throw Exception("quests 컬렉션이 비어 있습니다")

        // 2. 비율에 맞게 SAMPLE_SIZE개 샘플링
        val sampled = sampleByRatio(allQuests, ratios, SAMPLE_SIZE, random)

        // 3. 고르기: 일일 한도 초과면 무작위, 아니면 추천 서비스
        val selected = if (useGemini) rank(sampled) else randomSelection(sampled, random)

        // 4. {공원}/{도서관} 등 자리표시자를 "근처 공원" 같은 일반 이름으로 치환
        return resolvePlaceholders(selected)
    }

    /** 추천 서비스로 선별한다. 실패하면 무작위 선택으로 대신한다. */
    private suspend fun rank(candidates: List<Quest>): List<Quest> = try {
        ranker.select(candidates)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.e("QuestRepo", "추천 선별 실패, 무작위로 대신함", e)
        randomSelection(candidates, random)
    }

    /** 해당 퀘스트 문서에 포기 사유를 기록 (통계용, 실패해도 유저 쪽 기록에는 영향 없음). */
    override fun recordGiveUp(questIndex: Int, reason: GiveUpReason, onFailure: (Exception) -> Unit) {
        db.collection(FirestorePaths.QUESTS)
            .whereEqualTo(QuestFields.INDEX, questIndex)
            .get()
            .addOnSuccessListener { snapshot ->
                snapshot.documents.firstOrNull()?.reference?.update(
                    QuestFields.GIVE_UP_REASONS, FieldValue.arrayUnion(reason.code)
                )?.addOnFailureListener { onFailure(it) }
            }.addOnFailureListener { onFailure(it) }
    }
}
