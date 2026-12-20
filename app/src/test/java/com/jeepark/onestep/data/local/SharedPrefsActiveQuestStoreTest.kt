package com.jeepark.onestep.data.local

import com.jeepark.onestep.domain.model.Quest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedPrefsActiveQuestStoreTest {

    private val prefs = InMemorySharedPreferences()
    private val store = SharedPrefsActiveQuestStore(prefs)

    @Test
    fun `이전 버전이 실제 장소 이름을 넣어 저장한 퀘스트도 저장용 원래 문구가 남는다`() {
        val shown = Quest(
            index = 3, questName = "서울숲에서 산책하기", difficulty = 2, confirmQuestion = "서울숲은 어땠나요?", questEXP = 8,
            templateName = "{공원}에서 산책하기", templateQuestion = "{공원}은 어땠나요?",
        )

        store.save(shown)
        val loaded = store.load()!!

        assertEquals(shown, loaded)
        assertEquals("서울숲에서 산책하기", loaded.questName)
        assertEquals("{공원}에서 산책하기", loaded.storedName)
    }

    @Test
    fun `이전 버전이 저장한 퀘스트(원래 문구 없음)도 불러온다`() {
        prefs.edit().putString("questName", "물 한 잔 마시기").putInt("index", 4).apply()

        val loaded = store.load()!!

        assertEquals("물 한 잔 마시기", loaded.questName)
        assertEquals("물 한 잔 마시기", loaded.storedName)
    }

    @Test
    fun `지우면 아무것도 불러오지 않는다`() {
        store.save(Quest(index = 1, questName = "물 한 잔 마시기"))

        store.clear()

        assertNull(store.load())
    }
}
