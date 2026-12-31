package com.jeepark.onestep.ui.animal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AccessoryRegistryTest {

    private val all = AccessoryRegistry.all

    @Test
    fun `정한 악세서리를 정한 값에 판다`() {
        assertEquals(
            mapOf(
                "밀짚모자" to 30, "야구모자" to 30, "털모자" to 30, "왕관" to 60,
                "선글라스" to 20, "동그란 안경" to 20, "하트 선글라스" to 20,
            ),
            all.associate { it.name to it.price },
        )
    }

    @Test
    fun `그림 파일과 글 파일의 악세서리가 서로 맞는다`() {
        val drawn = File("src/main/resources/accessories").list().orEmpty().toSet()
        assertEquals(all.flatMap { item -> item.slot.shapes.values.map { "${item.id}_$it.png" } }.toSet(), drawn)
    }

    @Test
    fun `모든 동물이 모든 악세서리를 그림에 닿게 쓴다`() {
        AnimalRegistry.all.forEach { animal ->
            val fit = AccessoryRegistry.fitOf(animal.id)
            assertNotNull("accessory_positions.txt에 [${animal.id}]가 없습니다", fit)
            all.forEach { item ->
                val spot = fit!!.spotOf(item)
                val sprite = fit.spriteOf(item)
                val name = "${animal.name} ${item.name}"
                assertTrue(name, spot.x < animal.sprite.width * 2 && spot.x + sprite.width > 0)
                assertTrue(name, spot.bottom > 0 && spot.bottom - sprite.height < animal.sprite.height * 2)
            }
        }
    }

    @Test
    fun `악세서리만의 자리를 적으면 그것만 다른 자리에 쓴다`() {
        val fit = checkNotNull(AccessoryRegistry.fitOf("butterfly"))
        fun spotOf(id: String) = fit.spotOf(checkNotNull(AccessoryRegistry.get(id)))

        assertEquals(AccessorySpot(4, 25), spotOf("straw_hat"))
        assertEquals(AccessorySpot(3, 25), spotOf("crown"))
        assertEquals("작은 것", fit.shapes[AccessorySlot.HAT])
    }

    @Test
    fun `자리를 잘못 적으면 어디를 고칠지 알려 준다`() {
        val text = "[cat]\n모자 크기: 큰 것\n모자 자리: 왼쪽\n안경 종류: 두 알\n안경 자리: 1, 2"
        val error = assertThrows(IllegalArgumentException::class.java) { parseAnimalFits(text, all) }
        assertTrue(error.message.orEmpty(), error.message.orEmpty().contains("[cat]: '모자 자리'"))
    }

    @Test
    fun `종류나 가격을 잘못 적으면 알려 준다`() {
        fun errorOf(text: String) = assertThrows(IllegalArgumentException::class.java) {
            parseAccessories(text) { _, _ -> all.first().picture }
        }.message.orEmpty()

        assertTrue(errorOf("[cap]\n이름: 모자\n종류: 신발\n가격: 30").contains("'종류'"))
        assertTrue(errorOf("[cap]\n이름: 모자\n종류: 모자\n가격: 0").contains("'가격'"))
    }
}
