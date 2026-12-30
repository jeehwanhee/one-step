package com.jeepark.onestep.domain.rules

import com.jeepark.onestep.domain.model.InitQuestions
import org.junit.Assert.assertEquals
import org.junit.Test

class InitQuestionSpecTest {

    @Test
    fun `답변 목록은 문항 순서대로 식사 수면 샤워 외출 미취업 활동 시간대에 대응한다`() {
        val questions = buildInitQuestions(listOf(1, 2, 3, 4, 5, 6))

        assertEquals(
            InitQuestions(meal = 1, sleepTime = 2, shower = 3, outside = 4, hiki = 5, activeTime = 6),
            questions,
        )
    }

    @Test
    fun `고르는 문항은 활동 시간대뿐이고 선택지가 입력 범위와 딱 맞는다`() {
        val withChoices = INIT_QUESTIONS.filter { it.choices.isNotEmpty() }

        assertEquals(listOf(INIT_QUESTIONS.last()), withChoices)
        withChoices.forEach { assertEquals((it.min..it.max).count(), it.choices.size) }
    }
}
