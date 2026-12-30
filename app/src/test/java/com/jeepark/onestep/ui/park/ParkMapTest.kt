package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.AnimalZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkMapTest {

    private val pondCenter = ParkMap.pond.center
    private val openGrass = MapPoint(600f, 900f)
    private val openSea = MapPoint(640f, 1900f)

    @Test
    fun `등록된 모든 동물은 자기가 살 수 있는 곳에서 시작한다`() {
        val park = ParkState().apply { setFriends(AnimalRegistry.all.asFriends()) }
        park.residents.forEach { assertTrue(it.id, ParkMap.canStand(it.animal.zone, it.position)) }
    }

    @Test
    fun `좋은 자리가 다 차도 새 동물은 다른 동물과 떨어져서 선다`() {
        for (zone in AnimalZone.entries) {
            val spots = (1..12).fold(emptyList<MapPoint>()) { taken, _ -> taken + ParkMap.homeSpot(zone, taken) }
            spots.forEachIndexed { i, spot ->
                assertTrue("$zone $spot", ParkMap.canStand(zone, spot))
                spots.drop(i + 1).forEach { assertTrue("$zone $spot $it", spot.distanceTo(it) >= 100f) }
            }
        }
    }

    @Test
    fun `돌고래는 바다에만 있을 수 있다`() {
        assertTrue(ParkMap.canStand(AnimalZone.SEA, openSea))
        assertFalse(ParkMap.canStand(AnimalZone.SEA, openGrass))
        assertFalse(ParkMap.canStand(AnimalZone.SEA, pondCenter))
    }

    @Test
    fun `땅에 사는 동물은 물에 들어가지 못하고 거북이는 연못까지만 들어간다`() {
        assertTrue(ParkMap.canStand(AnimalZone.LAND, openGrass))
        assertFalse(ParkMap.canStand(AnimalZone.LAND, pondCenter))
        assertFalse(ParkMap.canStand(AnimalZone.LAND, openSea))
        assertTrue(ParkMap.canStand(AnimalZone.LAND_AND_POND, pondCenter))
        assertFalse(ParkMap.canStand(AnimalZone.LAND_AND_POND, openSea))
    }

    @Test
    fun `새는 땅과 바다 위 어디든 있을 수 있다`() {
        listOf(openGrass, openSea, pondCenter).forEach { assertTrue(ParkMap.canStand(AnimalZone.SKY, it)) }
    }

    @Test
    fun `연못을 가로지르는 길은 땅 동물에게 막혀 있다`() {
        val left = MapPoint(60f, 960f)
        val right = MapPoint(400f, 1180f)
        assertFalse(ParkMap.isClearPath(AnimalZone.LAND, left, right))
        assertTrue(ParkMap.isClearPath(AnimalZone.SKY, left, right))
    }

    @Test
    fun `어디에 놓아도 살 수 있는 가장 가까운 자리를 찾는다`() {
        for (zone in AnimalZone.entries) for (x in 0..1200 step 75) for (y in 0..2200 step 75) {
            val point = MapPoint(x.toFloat(), y.toFloat())
            assertTrue("$zone $point", ParkMap.canStand(zone, ParkMap.nearestStandable(zone, point)))
        }
        assertEquals(openGrass, ParkMap.nearestStandable(AnimalZone.LAND, openGrass))
    }

    @Test
    fun `땅에서 바다로 돌아갈 때는 바로 아래쪽으로 간다`() {
        val landing = ParkMap.nearestStandable(AnimalZone.SEA, MapPoint(600f, 1500f))
        assertEquals(600f, landing.x, 20f)
    }

    @Test
    fun `위치 이름은 지도의 장소와 맞는다`() {
        assertEquals("바다", ParkMap.areaName(openSea))
        assertEquals("연못가", ParkMap.areaName(pondCenter))
        assertEquals("공원 한가운데", ParkMap.areaName(openGrass))
        assertEquals("꽃밭", ParkMap.areaName(MapPoint(900f, 1450f)))
    }
}
