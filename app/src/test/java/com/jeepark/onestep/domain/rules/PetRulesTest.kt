package com.jeepark.onestep.domain.rules

import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.PrevQuest
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.model.petsInOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

class PetRulesTest {

    @Test
    fun `이름 끝의 이모지가 반으로 잘리지 않는다`() {
        assertEquals("가나다라마바사", limitPetName("가나다라마바사\uD83D\uDC23"))
        assertEquals("가나다라마바\uD83D\uDC23", limitPetName("가나다라마바\uD83D\uDC23아"))
        assertEquals("가나다라마바사", petNameOrDefault(" 가나다라마바사\uD83D\uDC23 ", "오리"))
    }

    private val duck = Pet(id = "new", animalId = "duck", name = "오리", metAt = 100)

    private fun userWith(count: Int, pawPrints: Int = MEET_COST) =
        User(pawPrints = pawPrints, pets = (1..count).associate { "p$it" to Pet(id = "p$it", metAt = it.toLong()) })

    @Test
    fun `발자국이 딱 50개면 만날 수 있고 하나라도 모자라면 못 만난다`() {
        assertEquals(MeetResult.Met(duck), meetPet(userWith(1), duck))
        assertEquals(MeetResult.NotEnoughPawPrints, meetPet(userWith(1, pawPrints = 49), duck))
        assertEquals(1, pawPrintsNeeded(49))
        assertEquals(0, pawPrintsNeeded(65))
    }

    @Test
    fun `공원이 가득 차 있으면 새 친구는 쉬고 있는 상태로 온다`() {
        assertEquals(MeetResult.Met(duck), meetPet(userWith(11), duck))
        assertEquals(MeetResult.Met(duck.copy(inPark = false)), meetPet(userWith(12), duck))
    }

    @Test
    fun `이미 저장된 요청을 다시 보내면 발자국이 없어도 만난 동물을 돌려준다`() {
        val saved = duck.copy(name = "꽥꽥이")
        val user = User(pawPrints = 0, pets = mapOf(duck.id to saved))
        assertEquals(MeetResult.AlreadyMet(saved), meetPet(user, duck))
    }

    @Test
    fun `이름은 8자까지이고 비우면 동물 이름이 된다`() {
        assertEquals("꽥꽥이", petNameOrDefault(" 꽥꽥이 ", "오리"))
        assertEquals("오리", petNameOrDefault("   ", "오리"))
        assertEquals("가나다라마바사아", petNameOrDefault("가나다라마바사아자차", "오리"))
    }

    @Test
    fun `적힌 비율대로 뽑히고 0이면 나오지 않는다`() {
        val weights = mapOf("흔함" to 3, "드묾" to 1, "안 나옴" to 0)
        val random = Random(1)
        val counts = List(4000) { pickWeighted(weights.keys.toList(), random) { weights.getValue(it) } }
            .groupingBy { it }.eachCount()

        assertEquals(3000.0, counts.getValue("흔함").toDouble(), 150.0)
        assertEquals(setOf("흔함", "드묾"), counts.keys)
        assertThrows(IllegalArgumentException::class.java) { pickWeighted(listOf("안 나옴"), random) { 0 } }
    }

    @Test
    fun `함께한 퀘스트는 그 친구를 만난 뒤에 끝낸 것만 센다`() {
        val seoul = ZoneId.of("Asia/Seoul")
        val pet = duck.copy(metAt = Instant.parse("2026-12-13T01:00:00Z").toEpochMilli()) // 서울 10시
        val completed = listOf("2026.12.13 09:59:59", "2026.12.13 10:00:00", "2026.12.20 08:00:00", "").map { PrevQuest(doneDate = it) }

        assertEquals(2, questsTogether(pet, completed, seoul))
        assertEquals(0, questsTogether(pet, emptyList(), seoul))
    }

    @Test
    fun `동물은 만난 순서로 나온다`() {
        val user = User(pets = mapOf("b" to Pet(id = "b", metAt = 2), "a" to Pet(id = "a", metAt = 1)))
        assertEquals(listOf("a", "b"), user.petsInOrder().map { it.id })
    }
}
