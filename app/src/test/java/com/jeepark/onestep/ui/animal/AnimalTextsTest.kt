package com.jeepark.onestep.ui.animal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalTextsTest {

    private val sample = """
        # 설명
        [chick]
        이름: 병아리
        성격: 호기심 많음
        좋아하는 것: 햇볕
        사는 곳: 언덕 위

        말 걸기:
        - 안녕: 반가워!
        - 뭐 해?
        쓰다듬기:
        - 헤헤
        간식 주기:
        - 냠냠
    """.trimIndent()

    private fun errorOf(text: String): String =
        assertThrows(IllegalArgumentException::class.java) { parseAnimalTexts(text) }.message.orEmpty()

    @Test
    fun `앱에 들어가는 글 파일에는 등록된 동물이 모두 있다`() {
        assertEquals(AnimalRegistry.all.map { it.id }.toSet(), loadAnimalTexts().keys)
    }

    @Test
    fun `이름과 소개와 대사를 읽는다`() {
        val expected = AnimalTexts(
            name = "병아리",
            messages = listOf("안녕: 반가워!", "뭐 해?"),
            petLines = listOf("헤헤"),
            snackLines = listOf("냠냠"),
            profile = AnimalProfile(personality = "호기심 많음", likes = "햇볕", habitat = "언덕 위"),
        )
        assertEquals(mapOf("chick" to expected), parseAnimalTexts(sample))
    }

    @Test
    fun `메모장으로 저장한 파일도 똑같이 읽는다`() {
        val savedByNotepad = "\uFEFF" + sample.replace("\n", "\r\n")
        assertEquals(parseAnimalTexts(sample), parseAnimalTexts(savedByNotepad))
    }

    @Test
    fun `잘못 적은 줄은 몇 번째 줄인지 알려 준다`() {
        assertTrue(errorOf(sample.replace("- 헤헤", "헤헤")).contains("12번째 줄"))
        assertTrue(errorOf(sample.replace("성격:", "성겪:")).contains("4번째 줄"))
        assertTrue(errorOf("이름: 병아리").contains("1번째 줄"))
        assertTrue(errorOf("$sample\n[chick]").contains("두 번"))
    }

    @Test
    fun `빠진 항목은 어느 동물의 무엇인지 알려 준다`() {
        assertTrue(errorOf(sample.replace("- 냠냠", "")).contains("[chick]: '간식 주기'"))
        assertTrue(errorOf(sample.replace("사는 곳: 언덕 위", "")).contains("[chick]: '사는 곳'"))
    }
}
