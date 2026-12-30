package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.Pet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PersonalityTest {

    @Test
    fun `저장되는 이름은 바뀌지 않는다`() {
        assertEquals(
            listOf("lively", "relaxed", "curious", "shy", "affectionate", "quirky"),
            Personality.entries.map { it.id },
        )
    }

    @Test
    fun `엉뚱함만 드물게 나오고 나머지는 고르게 나온다`() {
        val random = Random(1)
        val counts = List(20_000) { Personality.drawRandom(random) }.groupingBy { it }.eachCount()

        assertEquals(listOf(Personality.QUIRKY), Personality.entries.filter { it.isRare })
        Personality.entries.forEach { personality ->
            val expected = if (personality.isRare) 0.05 else 0.19
            assertEquals(personality.id, expected, counts.getValue(personality) / 20_000.0, 0.01)
        }
    }

    @Test
    fun `새 친구의 성격은 저장되고 그대로 읽힌다`() {
        val duck = checkNotNull(AnimalRegistry.get("duck"))
        Personality.entries.forEach { personality ->
            val pet = newPet(duck, metAt = 1L, personality = personality)
            assertEquals(personality.id, pet.personality)
            assertEquals(personality, Friend(pet, duck).personality)
        }
    }

    @Test
    fun `성격이 없던 친구는 드물지 않은 성격 하나로 정해져서 늘 같다`() {
        val pets = (1..200).map { Pet(id = "pet$it", animalId = "duck") }
        val personalities = pets.map { Personality.of(it) }

        assertEquals(personalities, pets.map { Personality.of(it.copy(name = "새 이름")) })
        assertFalse(personalities.any { it.isRare })
        assertEquals(5, personalities.toSet().size)
    }

    @Test
    fun `대사에는 종류의 말과 성격의 말이 함께 있다`() {
        val duck = checkNotNull(AnimalRegistry.get("duck"))
        val friend = Friend(newPet(duck, metAt = 1L, personality = Personality.SHY), duck)
        assertTrue(friend.messages.containsAll(duck.messages + Personality.SHY.messages))
    }

    @Test
    fun `글 파일에 성격이 빠지면 알려 준다`() {
        val error = assertThrows(IllegalArgumentException::class.java) { parsePersonalityTexts("[lively]", listOf("lively", "shy")) }
        assertTrue(error.message.orEmpty().contains("shy"))
    }
}
