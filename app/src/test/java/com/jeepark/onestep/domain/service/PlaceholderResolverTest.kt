package com.jeepark.onestep.domain.service

import com.jeepark.onestep.domain.model.Quest
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceholderResolverTest {

    @Test
    fun `자리표시자를 종류별 일반 이름으로 바꾼다`() {
        assertEquals(
            "근처 공원, 근처 도서관, 근처 청년공간, 가까운 정신건강복지센터, 근처 체육시설",
            withGenericNames("{공원}, {도서관}, {청년공간}, {정신건강센터}, {체육시설}"),
        )
    }

    @Test
    fun `이름과 확인 질문을 바꿔도 저장용으로는 원래 문구를 남긴다`() {
        val quest = Quest(index = 1, questName = "{공원}에서 산책하기", confirmQuestion = "{공원}에서 무엇을 봤나요?")

        val result = resolvePlaceholders(listOf(quest)).single()

        assertEquals("근처 공원에서 산책하기", result.questName)
        assertEquals("근처 공원에서 무엇을 봤나요?", result.confirmQuestion)
        assertEquals("{공원}에서 산책하기", result.storedName)
        assertEquals("{공원}에서 무엇을 봤나요?", result.storedQuestion)
    }

    @Test
    fun `자리표시자가 없는 퀘스트는 그대로 둔다`() {
        val quest = Quest(index = 1, questName = "물 한 잔 마시기", confirmQuestion = "물맛은 어땠나요?")

        assertEquals(quest, resolvePlaceholders(listOf(quest)).single())
    }
}
