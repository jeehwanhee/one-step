package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.rules.MAX_TIER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AnimalRegistryTest {

    private val all = AnimalRegistry.all

    // ===== 식별자 =====

    @Test
    fun `코드가 콕 집어 쓰는 동물은 모두 있고 병아리는 처음부터 만난다`() {
        listOf(AnimalIds.CHICK, AnimalIds.TURTLE, AnimalIds.CAT, AnimalIds.DOLPHIN).forEach { id ->
            assertNotNull(id, AnimalRegistry.get(id))
        }
        assertEquals(0, AnimalRegistry.get(AnimalIds.CHICK)?.unlockTier)
    }

    @Test
    fun `그림 파일과 글 파일의 동물이 서로 맞는다`() {
        val drawn = File("src/main/resources/animals").list().orEmpty().toSet()
        assertEquals(all.map { "${it.id}.png" }.toSet(), drawn)
    }

    // ===== 해금 =====

    @Test
    fun `티어가 오를 때마다 새 동물이 하나 이상 해금된다`() {
        // 티어업 안내("새 친구가 나타났어요!")가 항상 사실이려면 필요한 조건
        for (tier in 1..MAX_TIER) {
            assertTrue(
                "tier=$tier",
                AnimalRegistry.unlockedAt(tier).size > AnimalRegistry.unlockedAt(tier - 1).size,
            )
        }
    }
}
