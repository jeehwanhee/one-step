package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.AnimalIds
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.AnimalZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParkStateTest {

    private val view = ParkViewport(396f, 605f)

    private fun park(count: Int = AnimalRegistry.all.size) = ParkState(Random(1)).apply {
        resize(view)
        setFriends(AnimalRegistry.all.take(count).asFriends())
    }

    /** 병아리 한 마리만 공원 한가운데에 있는 공원. */
    private fun chickPark() = ParkState(Random(1)).apply {
        resize(view)
        setFriends(listOf(friend(AnimalIds.CHICK, spot = MapPoint(675f, 908f))))
    }

    private fun ParkState.resident(id: String) = residents.first { it.id == id }
    private fun ParkState.onScreen(id: String) = resident(id).position - camera
    private fun ParkState.run(seconds: Float) = repeat((seconds * 30).toInt()) { tick(1 / 30f) }

    // ===== 돌아다니기 =====

    @Test
    fun `오래 돌아다녀도 모든 동물이 사는 곳을 벗어나지 않는다`() {
        val park = park()
        val start = park.residents.map { it.position }

        repeat(30 * 60 * 5) {
            park.tick(1 / 30f)
            park.residents.forEach { assertTrue("${it.id} ${it.position}", ParkMap.canStand(it.animal.zone, it.position)) }
        }

        park.residents.zip(start).filter { (resident, _) -> resident.animal.walkSpeed > 0f }
            .forEach { (resident, from) -> assertNotEquals(resident.id, from, resident.position) }
    }

    @Test
    fun `크기를 줄인 동물은 누르는 범위도 함께 줄어든다`() {
        val chick = friend(AnimalIds.CHICK)
        val normal = ParkResident(chick, MapPoint(600f, 960f), true, ResidentAction.Held)
        val small = normal.copy(friend = chick.copy(animal = chick.animal.copy(size = 0.75f)))
        assertEquals(normal.width * 0.75f, small.width, 0.01f)
        assertEquals(normal.height * 0.75f, small.height, 0.01f)

        val head = MapPoint(600f, 960f - normal.height)
        assertTrue(normal.isHitBy(head))
        assertFalse(small.isHitBy(head))
    }

    @Test
    fun `빠르기가 0인 동물은 제자리에 있다가 옮겨 주면 그곳에 머문다`() {
        val still = AnimalRegistry.get(AnimalIds.CHICK)!!.copy(walkSpeed = 0f)
        val park = ParkState(Random(1)).apply {
            resize(view)
            setFriends(listOf(still).asFriends())
        }
        val home = park.resident(still.id).position
        park.run(120f)
        assertEquals(home, park.resident(still.id).position)

        park.lift(still.id, park.onScreen(still.id))
        park.dragTo(MapPoint(600f, 960f) - park.camera)
        park.tick(1 / 60f)
        park.drop()
        val moved = park.resident(still.id).position
        assertNotEquals(home, moved)
        repeat(30 * 120) {
            park.tick(1 / 30f)
            assertTrue(park.resident(still.id).action is ResidentAction.Idle)
        }
        assertEquals(moved, park.resident(still.id).position)
    }

    // ===== 옮기기 =====

    @Test
    fun `알맞은 곳에 놓으면 그 자리에 남는다`() {
        val park = chickPark()
        val finger = park.onScreen(AnimalIds.CHICK)
        park.lift(AnimalIds.CHICK, finger)
        val target = MapPoint(600f, 960f)
        park.dragTo(target - park.camera)
        park.tick(1 / 60f)
        park.drop()

        assertEquals(target.x, park.resident(AnimalIds.CHICK).position.x, 0.5f)
        assertEquals(target.y, park.resident(AnimalIds.CHICK).position.y, 0.5f)
        assertNull(park.heldId)
    }

    @Test
    fun `놓으면 자리 잡을 곳을 알려 주고 들고 있지 않았으면 알려 주지 않는다`() {
        val park = chickPark()
        assertNull(park.drop())

        park.lift(AnimalIds.CHICK, park.onScreen(AnimalIds.CHICK))
        val pond = ParkMap.pond.center
        park.dragTo(pond - park.camera)
        park.tick(1 / 60f)
        val placement = park.drop()!!

        // 병아리는 물에 들어갈 수 없으므로, 손을 뗀 곳이 아니라 뛰어가서 서는 곳을 저장해야 한다
        assertEquals(AnimalIds.CHICK, placement.petId)
        assertTrue(ParkMap.canStand(AnimalZone.LAND, placement.spot))
        park.run(1f)
        assertEquals(placement.spot, park.resident(AnimalIds.CHICK).position)
    }

    // ===== 가진 친구들 =====

    @Test
    fun `옮겨 놓았던 친구는 그 자리에서 시작하고 설 수 없는 자리였으면 가까운 곳에 선다`() {
        val saved = friend(AnimalIds.CHICK, id = "a", spot = MapPoint(600f, 960f))
        val sunk = friend(AnimalIds.CAT, id = "b", spot = ParkMap.pond.center)
        val park = ParkState(Random(1)).apply { setFriends(listOf(saved, sunk)) }

        assertEquals(MapPoint(600f, 960f), park.resident("a").position)
        assertTrue(ParkMap.canStand(AnimalZone.LAND, park.resident("b").position))
    }

    @Test
    fun `자리를 정해 주지 않은 친구는 정해 둔 친구와 떨어져서 선다`() {
        val home = ParkMap.homeSpot(AnimalZone.LAND, emptyList())
        val park = ParkState(Random(1)).apply {
            setFriends(listOf(friend(AnimalIds.CAT, id = "a"), friend(AnimalIds.CHICK, id = "b", spot = home)))
        }
        assertEquals(listOf("a", "b"), park.residents.map { it.id })
        assertTrue(park.resident("a").position.distanceTo(home) >= 100f)
    }

    @Test
    fun `같은 종류가 여러 마리여도 고른 친구만 반응한다`() {
        val park = ParkState(Random(1)).apply {
            resize(view)
            setFriends(listOf(friend(AnimalIds.CAT, id = "a", name = "치즈"), friend(AnimalIds.CAT, id = "b", name = "보리")))
        }
        park.select("b")
        park.pet()

        assertEquals("보리", park.selected?.name)
        assertNull(park.resident("a").reaction)
        assertTrue(park.resident("b").reaction != null)
    }

    @Test
    fun `이름이 바뀌면 자리와 열린 카드는 그대로이고 떠난 친구의 카드는 닫힌다`() {
        val park = chickPark()
        park.select(AnimalIds.CHICK)
        val spot = park.resident(AnimalIds.CHICK).position

        park.setFriends(listOf(friend(AnimalIds.CHICK, name = "삐약이")))
        assertEquals("삐약이", park.selected?.name)
        assertEquals(spot, park.resident(AnimalIds.CHICK).position)

        park.setFriends(emptyList())
        assertNull(park.selected)
    }

    @Test
    fun `돌고래를 땅에 놓으면 바다로 돌아간다`() {
        val dolphin = friend(AnimalIds.DOLPHIN)
        val onSand = ParkResident(dolphin, MapPoint(640f, 1500f), true, ResidentAction.Held)

        var resident = onSand.release(Random(1))
        assertTrue(resident.action is ResidentAction.Returning)
        repeat(30) { resident = resident.advance(1 / 30f, Random(1)) }

        assertTrue(ParkMap.canStand(AnimalZone.SEA, resident.position))
    }

    @Test
    fun `들고 있는 동물을 화면 끝으로 가져가면 맵이 따라 움직인다`() {
        val park = chickPark()
        park.lift(AnimalIds.CHICK, park.onScreen(AnimalIds.CHICK))
        val before = park.camera
        park.dragTo(MapPoint(200f, 604f))
        park.run(0.5f)

        assertTrue(park.camera.y > before.y)
    }

    // ===== 놀기 =====

    @Test
    fun `동물을 고르면 멈춰 서고 닫으면 다시 움직인다`() {
        val park = chickPark()
        park.select(AnimalIds.CHICK)
        val spot = park.resident(AnimalIds.CHICK).position
        park.run(20f)
        assertEquals(spot, park.resident(AnimalIds.CHICK).position)
        assertEquals(AnimalIds.CHICK, park.selected?.id)

        park.closeCards()
        park.run(60f)
        assertNull(park.selected)
        assertNotEquals(spot, park.resident(AnimalIds.CHICK).position)
    }

    @Test
    fun `쓰다듬기와 간식은 저마다의 대사를 내고 연달아 같은 말을 하지 않는다`() {
        AnimalRegistry.all.forEach { animal ->
            val park = park()
            park.select(animal.id)
            park.pet()
            val first = park.line
            assertTrue(animal.name, first in park.selected!!.petLines)
            park.pet()
            assertNotEquals(animal.name, first, park.line)
            park.giveSnack()
            assertTrue(animal.name, park.line in park.selected!!.snackLines)
        }
    }

    @Test
    fun `목록과 동물 카드는 동시에 열리지 않는다`() {
        val park = park()
        park.select(AnimalIds.CAT)
        park.openList()
        assertNull(park.selected)

        park.select(AnimalIds.DOLPHIN)
        assertFalse(park.isListOpen)

        park.openList()
        park.closeCards()
        assertFalse(park.isListOpen)
    }

    // ===== 카메라 =====

    @Test
    fun `처음에는 가장 최근에 만난 동물이 보인다`() {
        val park = park(count = 3)
        val newest = park.onScreen(AnimalRegistry.all[2].id)
        assertTrue(newest.x in 0f..view.width && newest.y in 0f..view.height)
    }

    @Test
    fun `새 동물이 오면 있던 동물은 자리를 지키고 카메라가 새 동물로 간다`() {
        val park = park(count = 6)
        park.run(3f)
        val chick = park.resident(AnimalIds.CHICK).position
        park.setFriends(AnimalRegistry.all.take(7).asFriends())
        assertEquals(chick, park.resident(AnimalIds.CHICK).position)

        park.run(3f)
        val newest = park.onScreen(AnimalRegistry.all[6].id)
        assertTrue(newest.x in 0f..view.width && newest.y in 0f..view.height)
    }

    @Test
    fun `미니맵은 맵을 움직일 때만 잠시 보인다`() {
        val park = park()
        assertFalse(park.isMinimapVisible)
        park.panBy(MapPoint(-30f, 0f))
        assertTrue(park.isMinimapVisible)
        park.run(2f)
        assertFalse(park.isMinimapVisible)
    }

    @Test
    fun `동물을 누르면 말풍선이 떴다가 사라지고 다시 누르면 다른 말을 한다`() {
        val park = park()
        park.select(AnimalIds.CAT)
        val first = park.speech!!.text
        assertTrue(first in park.selected!!.messages)
        park.run(4f)
        assertNull(park.speech)

        park.select(AnimalIds.CAT)
        assertNotEquals(first, park.speech!!.text)
        assertEquals(AnimalIds.CAT, park.selected?.id)
        park.closeCards()
        assertNull(park.speech)
    }

    @Test
    fun `확대해도 가리킨 곳이 제자리에 있고 정해진 범위를 벗어나지 않는다`() {
        val park = park()
        val focus = MapPoint(100f, 200f)
        val before = park.camera + focus
        park.zoomTo(1.5f, focus)
        val after = park.camera + focus * (1 / 1.5f)
        assertTrue(before.distanceTo(after) < 1f)

        repeat(10) { park.zoomIn() }
        assertEquals(MAX_ZOOM, park.zoom, 0f)
        assertFalse(park.canZoomIn)
        repeat(10) { park.zoomOut() }
        assertEquals(0.5f, park.zoom, 0f)
        assertFalse(park.canZoomOut)
        assertEquals(view.width * 2, park.viewport!!.width, 0.01f)
    }

    @Test
    fun `화면이 커서 지도보다 넓어도 지도 밖이 보이지 않는다`() {
        val park = park()
        park.resize(ParkViewport(1280f, 800f))
        repeat(10) { park.zoomOut() }
        assertTrue(park.viewport!!.width <= ParkMap.WIDTH + 0.01f)
        assertFalse(park.canZoomOut)
    }

    @Test
    fun `전체 화면으로 바꿔도 보던 곳이 가운데에 남는다`() {
        val park = chickPark()
        fun center() = park.camera + MapPoint(park.viewport!!.width / 2, park.viewport!!.height / 2)
        val before = center()
        park.resize(ParkViewport(412f, 900f))
        assertTrue(before.distanceTo(center()) < 1f)
    }

    @Test
    fun `아래쪽만 늘어나면 맵이 제자리에 있다`() {
        val park = chickPark()
        val before = park.camera
        park.resize(ParkViewport(view.width, view.height + 88f))
        assertEquals(before, park.camera)
    }

    @Test
    fun `맵은 손가락을 그대로 따라오고 떼면 조금만 미끄러진다`() {
        val park = chickPark()
        val before = park.camera
        park.panBy(MapPoint(-3f, 0f))
        assertEquals(before.x + 3f, park.camera.x, 0.001f)

        val released = park.camera
        park.fling(MapPoint(-1000f, 0f))
        park.run(2f)
        assertTrue(park.camera.distanceTo(released) in 50f..170f)
    }

    // ===== 버튼 숨기기 =====

    @Test
    fun `빈 곳을 누르면 버튼이 숨고 다시 누르면 나타난다`() {
        val park = park()
        park.tapGround(wasMoving = false)
        assertFalse(park.areControlsVisible)
        park.tapGround(wasMoving = false)
        assertTrue(park.areControlsVisible)
    }

    @Test
    fun `카드를 닫거나 맵을 멈추려고 누른 것이면 버튼을 숨기지 않는다`() {
        val park = park()
        park.select(AnimalIds.CAT)
        park.tapGround(wasMoving = false)
        assertNull(park.selected)
        assertTrue(park.areControlsVisible)

        park.fling(MapPoint(500f, 0f))
        park.tapGround(wasMoving = park.stopCamera())
        assertTrue(park.areControlsVisible)
    }
}
