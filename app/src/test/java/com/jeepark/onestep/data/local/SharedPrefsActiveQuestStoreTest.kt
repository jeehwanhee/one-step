package com.jeepark.onestep.data.local

import com.jeepark.onestep.domain.model.Place
import com.jeepark.onestep.domain.model.Quest
import com.jeepark.onestep.domain.service.resolvePlaceholders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedPrefsActiveQuestStoreTest {

    private val prefs = InMemorySharedPreferences()
    private val store = SharedPrefsActiveQuestStore(prefs)

    @Test
    fun `장소 이름을 넣은 퀘스트를 저장했다 불러와도 저장용 원래 문구가 남는다`() {
        val template = Quest(index = 3, questName = "{공원}에서 산책하기", difficulty = 2, confirmQuestion = "{공원}은 어땠나요?", questEXP = 8)
        val shown = resolvePlaceholders(listOf(template)) { type -> Place(type = type, name = "서울숲") }.single()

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
