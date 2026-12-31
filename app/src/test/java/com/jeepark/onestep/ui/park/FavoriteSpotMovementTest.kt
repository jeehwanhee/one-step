package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.AnimalIds
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.FavoriteSpot
import com.jeepark.onestep.ui.animal.Personality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 좋아하는 자리에 정말 자주 가는지 돌려 보고 확인한다. */
class FavoriteSpotMovementTest {

    private fun ParkResident.isAt(spot: FavoriteSpot) = ParkMap.placesOf(spot).any { it.distanceTo(position) < 70f }

    @Test
    fun `좋아하는 자리는 그 동물이 설 수 있는 곳이고 서로 떨어져 있다`() {
        FavoriteSpot.entries.forEach { spot ->
            val places = ParkMap.placesOf(spot)
            spot.zones.forEach { zone -> places.forEach { assertTrue("$spot $zone $it", ParkMap.canStand(zone, it)) } }
            places.forEachIndexed { i, place ->
                places.drop(i + 1).forEach { assertTrue("$spot $place $it", place.distanceTo(it) >= 100f) }
            }
        }
    }

    @Test
    fun `옮겨 놓지 않은 친구는 좋아하는 자리에서 시작한다`() {
        val friends = AnimalRegistry.all.flatMap { animal ->
            FavoriteSpot.allFor(animal.zone).map { friend(animal.id, id = "${animal.id}-${it.id}").with(it) }
        }
        friends.forEach { friend ->
            val resident = ParkState(Random(1)).apply { setFriends(listOf(friend)) }.residents.single()
            assertTrue(friend.id, resident.position in ParkMap.placesOf(friend.favoriteSpot))
        }
    }

    @Test
    fun `같은 자리를 좋아하는 친구가 많아도 겹쳐 서지 않는다`() {
        val cats = (1..12).map { friend(AnimalIds.CAT, id = "cat$it").with(FavoriteSpot.PICNIC_MAT) }
        val spots = ParkState(Random(1)).apply { setFriends(cats) }.residents.map { it.position }
        spots.forEachIndexed { i, spot -> spots.drop(i + 1).forEach { assertTrue(spot.distanceTo(it) >= 100f) } }
    }

    @Test
    fun `멀리 떨어져 있어도 좋아하는 자리로 찾아가 머문다`() {
        AnimalRegistry.all.filter { it.walkSpeed >= 30f }.forEach { animal ->
            FavoriteSpot.allFor(animal.zone).forEach { spot ->
                val random = Random(5)
                val start = ParkMap.homeSpot(animal.zone, emptyList())
                val friend = friend(animal.id).with(Personality.CURIOUS).with(spot)
                val frames = generateSequence(ParkResident(friend, start, true, idle(random))) { it.advance(FRAME, random) }
                    .take(FRAMES_PER_SECOND * 60 * 15).toList()
                val share = frames.count { it.isAt(spot) } / frames.size.toFloat()
                assertTrue("${animal.id} ${spot.id} $share", share > 0.15f)
            }
        }
    }

    @Test
    fun `어떤 성격이든 좋아하는 자리에 다른 곳보다 오래 있다`() {
        val spots = listOf(FavoriteSpot.BENCH, FavoriteSpot.FLOWERS)
        Personality.entries.forEach { personality ->
            fun share(favorite: FavoriteSpot, visited: FavoriteSpot): Float {
                val random = Random(9)
                val friend = friend(AnimalIds.CAT).with(personality).with(favorite)
                val frames = generateSequence(ParkResident(friend, MapPoint(600f, 960f), true, idle(random))) { it.advance(FRAME, random) }
                    .take(FRAMES_PER_SECOND * 60 * 20).toList()
                return frames.count { it.isAt(visited) } / frames.size.toFloat()
            }
            spots.forEach { visited ->
                val fan = share(visited, visited)
                val other = share(spots.first { it != visited }, visited)
                assertTrue("${personality.id} ${visited.id} $fan $other", fan > other + 0.1f)
            }
        }
    }

    @Test
    fun `스스로 움직이지 않는 동물은 옮겨 놓은 자리에 그대로 있다`() {
        val owl = friend(AnimalIds.CAT).let { it.copy(animal = it.animal.copy(walkSpeed = 0f)) }.with(FavoriteSpot.BENCH)
        val random = Random(2)
        var resident = ParkResident(owl, MapPoint(600f, 960f), true, idle(random))
        repeat(FRAMES_PER_SECOND * 300) { resident = resident.advance(FRAME, random) }
        assertEquals(MapPoint(600f, 960f), resident.position)
    }

    private companion object {
        const val FRAMES_PER_SECOND = 30
        const val FRAME = 1f / FRAMES_PER_SECOND
    }
}
