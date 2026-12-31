package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.Pet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteSpotTest {

    @Test
    fun `저장되는 이름은 바뀌지 않는다`() {
        assertEquals(
            listOf(
                "bench", "picnic_mat", "pond_side", "flowers", "tree_shade", "sand", "pond",
                "hill", "cloud", "big_rock", "small_rock", "shallows", "deep_sea",
            ),
            FavoriteSpot.entries.map { it.id },
        )
    }

    @Test
    fun `새 친구의 자리는 저장되고 그대로 읽힌다`() {
        AnimalRegistry.all.forEach { animal ->
            FavoriteSpot.allFor(animal.zone).forEach { spot ->
                val pet = newPet(animal, metAt = 1L, favoriteSpot = spot)
                assertEquals(spot.id, pet.favoriteSpot)
                assertEquals(spot, Friend(pet, animal).favoriteSpot)
            }
        }
    }

    @Test
    fun `새 친구는 자기가 갈 수 있는 자리만 좋아하고 자리는 저마다 다르다`() {
        AnimalRegistry.all.forEach { animal ->
            val drawn = List(300) { Friend(newPet(animal, metAt = 1L), animal).favoriteSpot }.toSet()
            assertEquals(animal.id, FavoriteSpot.allFor(animal.zone).toSet(), drawn)
        }
    }

    @Test
    fun `자리가 없던 친구는 갈 수 있는 자리 하나로 정해져서 늘 같다`() {
        AnimalZone.entries.forEach { zone ->
            val pets = (1..200).map { Pet(id = "pet$it") }
            val spots = pets.map { FavoriteSpot.of(it, zone) }
            assertEquals(spots, pets.map { FavoriteSpot.of(it.copy(name = "새 이름"), zone) })
            assertEquals(FavoriteSpot.allFor(zone).toSet(), spots.toSet())
        }
    }

    @Test
    fun `저장된 자리에 갈 수 없게 되면 갈 수 있는 자리로 바뀐다`() {
        val pet = Pet(id = "a", favoriteSpot = FavoriteSpot.BENCH.id)
        assertEquals(FavoriteSpot.BENCH, FavoriteSpot.of(pet, AnimalZone.LAND))
        assertTrue(AnimalZone.SEA in FavoriteSpot.of(pet, AnimalZone.SEA).zones)
    }
}
