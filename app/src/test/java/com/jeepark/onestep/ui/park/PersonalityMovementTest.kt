package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.AnimalIds
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.FavoriteSpot
import com.jeepark.onestep.ui.animal.Personality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 성격마다 움직임이 눈에 띄게 다른지 10분씩 돌려 보고 비교한다. */
class PersonalityMovementTest {

    private class Record(val frames: List<ParkResident>) {
        val walkedDistance = frames.zipWithNext { a, b -> a.position.distanceTo(b.position) }.sum()
        val restingShare = frames.count { it.action is ResidentAction.Resting } / frames.size.toFloat()
        val longestTrip = frames.mapNotNull { (it.action as? ResidentAction.Walking)?.walked }.maxOrNull() ?: 0f
        fun shareNear(point: MapPoint) = frames.count { it.position.distanceTo(point) < 100f } / frames.size.toFloat()
    }

    private fun record(personality: Personality, neighbor: ParkResident? = null, walkSpeed: Float? = null): Record {
        val random = Random(7)
        val cat = friend(AnimalIds.CAT).with(personality).with(FavoriteSpot.BENCH)
        val friend = cat.copy(animal = cat.animal.copy(walkSpeed = walkSpeed ?: cat.animal.walkSpeed))
        val start = ParkResident(friend, START, true, idle(random))
        return Record(
            generateSequence(start) { it.advance(FRAME, random, listOfNotNull(it, neighbor)) }.take(30 * 600).toList()
        )
    }

    @Test
    fun `활발하면 많이 걷고 느긋하면 적게 걷고 오래 쉰다`() {
        val lively = record(Personality.LIVELY)
        val relaxed = record(Personality.RELAXED)
        assertTrue(lively.walkedDistance > relaxed.walkedDistance * 2)
        assertTrue(relaxed.restingShare > lively.restingShare * 2)
    }

    @Test
    fun `호기심이 많으면 한 번에 멀리 가고 수줍으면 조금씩 움직인다`() {
        assertTrue(record(Personality.CURIOUS).longestTrip > 220f)
        assertTrue(record(Personality.SHY).longestTrip <= 100f)
    }

    @Test
    fun `다정하면 다른 동물 곁에 있고 수줍으면 떨어져 있다`() {
        val neighbor = ParkResident(friend(AnimalIds.CHICK), START + MapPoint(120f, 0f), true, ResidentAction.Attending)
        val affectionate = record(Personality.AFFECTIONATE, neighbor).shareNear(neighbor.position)
        val shy = record(Personality.SHY, neighbor).shareNear(neighbor.position)
        assertTrue("다정함 $affectionate, 수줍음 $shy", affectionate > 0.5f && shy < 0.15f)
    }

    @Test
    fun `엉뚱하면 뛰고 돌고 달리며 다른 성격은 그러지 않는다`() {
        fun tricks(record: Record) = record.frames.mapNotNull { (it.action as? ResidentAction.Playing)?.trick }.toSet()
        fun hasDash(record: Record) = record.frames.any { ((it.action as? ResidentAction.Walking)?.pace ?: 1f) > 1f }

        val quirky = record(Personality.QUIRKY)
        assertEquals(Trick.entries.toSet(), tricks(quirky))
        assertTrue(hasDash(quirky))
        (Personality.entries - Personality.QUIRKY).forEach {
            val other = record(it)
            assertTrue(it.id, tricks(other).isEmpty() && !hasDash(other))
        }
    }

    @Test
    fun `스스로 움직이지 않는 동물은 엉뚱해도 제자리에서만 장난친다`() {
        val still = record(Personality.QUIRKY, walkSpeed = 0f)
        assertEquals(setOf(START), still.frames.map { it.position }.toSet())
        assertTrue(still.frames.any { it.action is ResidentAction.Playing })
    }

    @Test
    fun `어떤 성격이든 사는 곳을 벗어나지 않는다`() {
        Personality.entries.forEach { personality ->
            record(personality).frames.forEach { assertTrue(personality.id, ParkMap.canStand(it.animal.zone, it.position)) }
        }
    }

    @Test
    fun `모든 동물이 어떤 성격이어도 갇히지 않고 돌아다닌다`() {
        AnimalRegistry.all.filter { it.walkSpeed > 0f }.forEach { animal ->
            Personality.entries.forEach { personality ->
                val random = Random(3)
                val home = ParkMap.homeSpot(animal.zone, emptyList())
                var resident = ParkResident(friend(animal.id).with(personality), home, true, idle(random))
                var walked = 0f
                repeat(30 * 180) {
                    val next = resident.advance(FRAME, random)
                    walked += next.position.distanceTo(resident.position)
                    resident = next
                    assertTrue(ParkMap.canStand(animal.zone, resident.position))
                }
                assertTrue("${animal.id} ${personality.id} $walked", walked > 150f)
            }
        }
    }

    private companion object {
        const val FRAME = 1 / 30f
        val START = MapPoint(600f, 960f)
    }
}
