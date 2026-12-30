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
        해금 레벨: 0
        뽑기 확률: 10
        사는 곳 종류: 땅과 연못
        빠르기: 34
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

    private val sprite = loadAnimalSprite("chick")

    private fun parse(text: String): List<Animal> = parseAnimals(text) { sprite }

    private fun errorOf(text: String): String =
        assertThrows(IllegalArgumentException::class.java) { parse(text) }.message.orEmpty()

    @Test
    fun `동물의 모든 정보를 읽는다`() {
        val expected = Animal(
            id = "chick",
            name = "병아리",
            unlockTier = 0,
            drawWeight = 10,
            sprite = sprite,
            zone = AnimalZone.LAND_AND_POND,
            walkSpeed = 34f,
            messages = listOf("안녕: 반가워!", "뭐 해?"),
            petLines = listOf("헤헤"),
            snackLines = listOf("냠냠"),
            profile = AnimalProfile(personality = "호기심 많음", likes = "햇볕", habitat = "언덕 위"),
        )
        assertEquals(listOf(expected), parse(sample))
    }

    @Test
    fun `크기는 퍼센트로 적고 적지 않으면 원래 크기다`() {
        assertEquals(1f, parse(sample).single().size)
        assertEquals(0.75f, parse(sample.replace("빠르기: 34", "빠르기: 34\n크기: 75")).single().size)
        assertTrue(errorOf(sample.replace("빠르기: 34", "빠르기: 34\n크기: 0")).contains("10부터 200까지"))
    }

    @Test
    fun `메모장으로 저장한 파일도 똑같이 읽는다`() {
        val savedByNotepad = "\uFEFF" + sample.replace("\n", "\r\n")
        assertEquals(parse(sample), parse(savedByNotepad))
    }

    @Test
    fun `잘못 적은 줄은 몇 번째 줄인지 알려 준다`() {
        assertTrue(errorOf(sample.replace("- 헤헤", "헤헤")).contains("16번째 줄"))
        assertTrue(errorOf(sample.replace("성격:", "성겪:")).contains("8번째 줄"))
        assertTrue(errorOf("이름: 병아리").contains("1번째 줄"))
        assertTrue(errorOf("$sample\n[chick]").contains("두 번"))
    }

    @Test
    fun `알 수 없는 값은 어떻게 적어야 하는지 알려 준다`() {
        assertTrue(errorOf(sample.replace("땅과 연못", "숲")).contains("땅 / 바다 / 하늘 / 땅과 연못"))
        assertTrue(errorOf(sample.replace("해금 레벨: 0", "해금 레벨: 8")).contains("0부터 7까지"))
        assertTrue(errorOf(sample.replace("뽑기 확률: 10", "뽑기 확률: 10%")).contains("0부터 1000까지"))
        assertTrue(errorOf(sample.replace("빠르기: 34", "빠르기: -1")).contains("0 이상의 숫자"))
        assertTrue(errorOf(sample.replace("[chick]", "[병아리]")).contains("영어 소문자"))
    }

    @Test
    fun `빠진 항목은 어느 동물의 무엇인지 알려 준다`() {
        assertTrue(errorOf(sample.replace("- 냠냠", "")).contains("[chick]: '간식 주기'"))
        assertTrue(errorOf(sample.replace("사는 곳: 언덕 위", "")).contains("[chick]: '사는 곳'"))
    }
}
