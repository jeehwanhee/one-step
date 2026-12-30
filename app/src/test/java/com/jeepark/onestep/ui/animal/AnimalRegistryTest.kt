package com.jeepark.onestep.ui.animal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class AnimalRegistryTest {

    private val all = AnimalRegistry.all

    // ===== 식별자 =====

    @Test
    fun `코드가 콕 집어 쓰는 동물은 모두 있고 병아리는 맨 앞이다`() {
        listOf(AnimalIds.CHICK, AnimalIds.TURTLE, AnimalIds.CAT, AnimalIds.DOLPHIN).forEach { id ->
            assertNotNull(id, AnimalRegistry.get(id))
        }
        assertEquals(AnimalIds.CHICK, all.first().id)
    }

    @Test
    fun `그림 파일과 글 파일의 동물이 서로 맞는다`() {
        val drawn = File("src/main/resources/animals").list().orEmpty().toSet()
        assertEquals(all.map { "${it.id}.png" }.toSet(), drawn)
    }
}
