package com.jeepark.onestep.domain.service

import com.jeepark.onestep.domain.model.Quest
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestRankingTest {

    private fun quests(count: Int = 20) = (0 until count).map { i ->
        Quest(index = 1000 + i, questName = "퀘스트 $i", difficulty = i % 5 + 1, questEXP = 10)
    }

    /** 프롬프트에 들어간 퀘스트 목록(JSON)을 다시 읽는다. */
    private fun questsInPrompt(prompt: String): JSONArray {
        val json = prompt.substringAfter("퀘스트 목록(JSON):\n").substringBefore("\n\n응답 형식")
        return JSONArray(json)
    }

    // ===== 프롬프트 =====

    @Test
    fun `프롬프트의 퀘스트 목록은 위치를 id로 하는 올바른 JSON이다`() {
        val list = quests(3)

        val array = questsInPrompt(buildRankingPrompt(list, "정보 없음"))

        assertEquals(3, array.length())
        list.forEachIndexed { i, quest ->
            val item = array.getJSONObject(i)
            assertEquals(i, item.getInt("id"))
            assertEquals(quest.index, item.getInt("index"))
            assertEquals(quest.questName, item.getString("name"))
            assertEquals(quest.difficulty, item.getInt("difficulty"))
        }
    }

    @Test
    fun `프롬프트에는 자리표시자 대신 위치와 무관한 일반 이름이 들어간다`() {
        val list = listOf(Quest(index = 1, questName = "{공원}에서 산책하기", difficulty = 2))

        val prompt = buildRankingPrompt(list, "정보 없음")

        assertEquals("근처 공원에서 산책하기", questsInPrompt(prompt).getJSONObject(0).getString("name"))
        assertFalse(prompt.contains("{공원}"))
    }

    // ===== 응답 해석 =====

    @Test
    fun `마크다운 코드 블록으로 감싸여 있어도 읽는다`() {
        val list = quests()

        assertEquals(listOf(list[1], list[2]), parseRankedSelection("```json\n[1,2]\n```", list, Random(1)))
        assertEquals(listOf(list[3]), parseRankedSelection("```\n[3]\n```", list, Random(1)))
        assertEquals(listOf(list[4]), parseRankedSelection("  \n [4] \n ", list, Random(1)))
    }

    @Test
    fun `JSON이 아니거나 숫자가 아닌 값이 섞여 있으면 무작위 선택으로 대신한다`() {
        val list = quests(20)

        listOf("골라봤어요!", "", "{\"ids\":[1,2]}", "[\"a\",\"b\"]", "[1,").forEach { raw ->
            val result = parseRankedSelection(raw, list, Random(1))
            assertEquals("raw=$raw", SELECTION_SIZE, result.size)
            assertTrue("raw=$raw", list.containsAll(result))
        }
    }
}
