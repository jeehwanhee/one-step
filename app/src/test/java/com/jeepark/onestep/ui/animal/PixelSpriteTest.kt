package com.jeepark.onestep.ui.animal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelSpriteTest {

    @Test
    fun `그림의 크기와 발 위치를 PNG에서 읽는다`() {
        fun sizeOf(id: String) = loadAnimalSprite(id).let { listOf(it.width, it.height, it.footRow) }

        assertEquals(listOf(24, 23, 23), sizeOf("dog"))
        assertEquals(listOf(20, 20, 16), sizeOf("bluebird"))
        assertEquals(listOf(25, 20, 17), sizeOf("dolphin"))
    }

    @Test
    fun `그림이 없으면 어느 파일이 없는지 알려 준다`() {
        val error = assertThrows(IllegalStateException::class.java) { loadAnimalSprite("nobody") }
        assertTrue(error.message.orEmpty().contains("animals/nobody.png"))
    }
}
