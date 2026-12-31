package com.jeepark.onestep.ui.screens.collection

import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.Personality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimalGuideTest {

    private val cat = AnimalRegistry.get("cat")!!
    private val dolphin = AnimalRegistry.get("dolphin")!!

    private fun cat(id: String, metAt: Long, personality: Personality) =
        Friend(Pet(id = id, animalId = "cat", metAt = metAt, personality = personality.id), cat)

    @Test
    fun `모든 동물이 순서대로 있고 못 만난 동물은 비어 있다`() {
        val guide = animalGuide(emptyList(), AnimalRegistry.all)
        assertEquals(AnimalRegistry.all, guide.map { it.animal })
        assertTrue(guide.none { it.isMet })
        assertNull(guide.first().firstMetAt)
    }

    @Test
    fun `같은 종류를 여러 마리 만나도 한 칸에 모인다`() {
        val friends = listOf(cat("a", 10L, Personality.RELAXED), cat("b", 20L, Personality.QUIRKY), cat("c", 30L, Personality.RELAXED))
        val entry = animalGuide(friends, AnimalRegistry.all).single { it.isMet }

        assertEquals(cat, entry.animal)
        assertEquals(3, entry.friends.size)
        assertEquals(10L, entry.firstMetAt)
        assertEquals(setOf(Personality.RELAXED, Personality.QUIRKY), entry.personalities)
    }

    @Test
    fun `뽑기로 나오지 않는 동물은 만난 적이 있을 때만 보인다`() {
        val hidden = cat.copy(drawWeight = 0)
        assertEquals(listOf(dolphin), animalGuide(emptyList(), listOf(hidden, dolphin)).map { it.animal })
        val met = animalGuide(listOf(cat("a", 1L, Personality.SHY)), listOf(hidden, dolphin))
        assertEquals(listOf(hidden, dolphin), met.map { it.animal })
        assertFalse(met.last().isMet)
    }

    @Test
    fun `드문 성격은 성격 칸의 맨 오른쪽이다`() {
        assertEquals(Personality.QUIRKY, Personality.entries.last())
    }
}
