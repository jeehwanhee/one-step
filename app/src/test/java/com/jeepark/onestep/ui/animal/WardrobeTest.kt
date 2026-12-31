package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WardrobeTest {

    private fun owned(id: String, kind: String, boughtAt: Long, petId: String? = null) =
        OwnedAccessory(id = id, accessoryId = kind, boughtAt = boughtAt, petId = petId)

    private fun userWith(vararg items: OwnedAccessory) = User(
        pets = listOf("cat", "bear").associateWith { Pet(id = it, animalId = it, name = it) },
        accessories = items.associateBy { it.id },
    )

    private fun User.outfits() = friends().associate { friend -> friend.id to friend.outfit.map { it.id } }

    @Test
    fun `모자와 안경을 함께 쓰고 안경을 먼저 그린다`() {
        val user = userWith(owned("1", "cap", 1, "cat"), owned("2", "sunglasses", 2, "cat"))
        assertEquals(mapOf("cat" to listOf("sunglasses", "cap"), "bear" to emptyList()), user.outfits())
    }

    @Test
    fun `앱이 모르는 악세서리는 빼고 산 순서대로 늘어놓는다`() {
        val user = userWith(owned("1", "crown", 3), owned("2", "wings", 2, "cat"), owned("3", "cap", 1))
        assertEquals(listOf("3", "1"), user.wardrobe().map { it.id })
        assertTrue(user.outfits().getValue("cat").isEmpty())
    }

    @Test
    fun `다른 친구가 쓰던 것을 고르면 옮기고 쓰던 것은 벗는다`() {
        val wardrobe = userWith(
            owned("1", "cap", 1, "cat"), owned("2", "crown", 2, "bear"), owned("3", "sunglasses", 3, "cat"),
        ).wardrobe()

        assertEquals(mapOf("1" to null, "2" to "cat"), wardrobe.dressChanges("cat", AccessorySlot.HAT, "2"))
        assertEquals(mapOf("1" to null), wardrobe.dressChanges("cat", AccessorySlot.HAT, null))
        assertEquals(emptyMap<String, String?>(), wardrobe.dressChanges("cat", AccessorySlot.HAT, "1"))
    }

    @Test
    fun `모자가 동물 그림 위로 올라온 만큼을 안다`() {
        // 고양이의 밀짚모자: 높이 13반칸, 아래 끝 8반칸
        assertEquals(2.5f, userWith(owned("1", "straw_hat", 1, "cat")).friends().first { it.id == "cat" }.hatRise)
        assertEquals(0f, userWith(owned("1", "sunglasses", 1, "cat")).friends().first { it.id == "cat" }.hatRise)
    }
}
