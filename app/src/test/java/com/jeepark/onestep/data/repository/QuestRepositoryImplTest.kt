package com.jeepark.onestep.data.repository

import com.jeepark.onestep.domain.model.Quest
import com.jeepark.onestep.domain.service.DIFFICULTY_LEVELS
import com.jeepark.onestep.domain.service.SAMPLE_SIZE
import com.jeepark.onestep.domain.service.SELECTION_SIZE
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestRepositoryImplTest {

    private val ratios = listOf(0.1, 0.2, 0.4, 0.2, 0.1)

    /** 난이도마다 [perLevel]개씩 이름이 모두 다른 퀘스트. */
    private fun quests(perLevel: Int = 10): List<Quest> =
        DIFFICULTY_LEVELS.flatMap { level ->
            (1..perLevel).map { n ->
                Quest(index = level * 100 + n, questName = "퀘스트 $level-$n", difficulty = level, questEXP = 10)
            }
        }

    private class Fixture(quests: List<Quest>) {
        val questSource = FakeCollectionSource(serverVersion = 1L, items = quests)
        val ranker = FakeQuestRanker()

        val repository = QuestRepositoryImpl(
            questsCache = VersionedCache(questSource, FakeVersionStore()),
            ranker = ranker,
            random = Random(1),
        )
    }

    // ===== 추천 서비스를 쓰는 경우 =====

    @Test
    fun `난이도 비율대로 후보 20개를 뽑아 추천 서비스에 넘기고 그 결과를 돌려준다`() = runTest {
        val f = Fixture(quests = quests())
        val chosen = quests().take(SELECTION_SIZE)
        f.ranker.result = { chosen }

        val result = f.repository.fetchFilteredQuests(ratios, useGemini = true)

        assertEquals(chosen, result)
        assertEquals(SAMPLE_SIZE, f.ranker.receivedQuests!!.size)
        assertEquals(
            listOf(2, 4, 8, 4, 2),
            DIFFICULTY_LEVELS.map { level -> f.ranker.receivedQuests!!.count { it.difficulty == level } },
        )
    }

    @Test
    fun `추천 서비스가 실패하면 무작위 8개로 대신한다`() = runTest {
        val f = Fixture(quests = quests())
        f.ranker.error = java.io.IOException("Gemini 오류")

        val result = f.repository.fetchFilteredQuests(ratios, useGemini = true)

        assertEquals(SELECTION_SIZE, result.size)
        assertTrue(f.ranker.receivedQuests!!.containsAll(result))
    }

    // ===== 일일 한도를 넘은 경우 =====

    @Test
    fun `추천을 쓰지 않으면 추천 서비스를 부르지 않고 무작위 8개를 돌려준다`() = runTest {
        val f = Fixture(quests = quests())

        val result = f.repository.fetchFilteredQuests(ratios, useGemini = false)

        assertEquals(SELECTION_SIZE, result.size)
        assertEquals(0, f.ranker.callCount)
    }

    // ===== 자리표시자 치환 =====

    @Test
    fun `고른 퀘스트의 자리표시자를 일반 이름으로 바꾸고 원래 문구를 남긴다`() = runTest {
        val parkQuest = Quest(index = 1, questName = "{공원}에서 산책하기", difficulty = 3, confirmQuestion = "{공원}은 어땠나요?")
        val f = Fixture(quests = listOf(parkQuest))

        listOf(true, false).forEach { useGemini ->
            val shown = f.repository.fetchFilteredQuests(ratios, useGemini).single()

            assertEquals("근처 공원에서 산책하기", shown.questName)
            assertEquals("{공원}에서 산책하기", shown.storedName)
        }
    }
}
