package com.jeepark.onestep.ui.park

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.ui.animal.AnimalIds
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.AnimalZone
import com.jeepark.onestep.ui.animal.Friend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/** 공원의 손가락 동작을 실제 화면에서 확인한다. 동물이 계속 움직이므로 시계는 직접 넘긴다. */
class ParkViewTest {

    @get:Rule
    val compose = createComposeRule()

    private val park = ParkState(Random(1))

    @Before
    fun setUp() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.size(396.dp, 700.dp).testTag("screen")) {
                ParkView(park, Modifier.size(396.dp, 605.dp).testTag("park"))
                ZoomButtons(park, Modifier.align(Alignment.TopEnd))
                val selected = park.selected
                Box(Modifier.align(Alignment.BottomCenter)) {
                    if (park.isListOpen) AnimalListCard(park, onChangeMembers = {})
                    else if (selected != null) AnimalCard(park, selected)
                }
            }
        }
        compose.runOnUiThread { park.setFriends(AnimalRegistry.all.map { Friend(Pet(id = it.id, animalId = it.id, name = it.name), it) }) }
        advance(300)
    }

    private fun advance(millis: Long) = compose.mainClock.advanceTimeBy(millis)
    private fun resident(id: String) = park.residents.first { it.id == id }
    private fun touch(block: TouchInjectionScope.() -> Unit) = compose.onNodeWithTag("park").performTouchInput(block)

    /** 동물 몸 가운데의 화면 위치. */
    private fun TouchInjectionScope.bodyOf(id: String): Offset {
        val resident = resident(id)
        val body = resident.position - park.camera - MapPoint(0f, resident.altitude + resident.height / 2)
        return Offset(body.x * density, body.y * density)
    }

    private fun show(id: String) {
        compose.runOnUiThread { park.select(id) }
        advance(1500)
    }

    @Test
    fun tappingAnimalOpensCardAndTappingGroundClosesIt() {
        touch { down(bodyOf(AnimalIds.DOLPHIN)); up() }
        advance(100)
        assertEquals(AnimalIds.DOLPHIN, park.selected?.id)
        advance(900)
        compose.onNodeWithText(park.speech!!.text).assertIsDisplayed()
        compose.onNodeWithText("말 걸기").assertDoesNotExist()
        compose.onNodeWithText("간식 주기").assertIsDisplayed().performClick()
        advance(100)
        assertTrue(park.line in park.selected!!.animal.snackLines)

        touch { down(Offset(20f, height * 0.6f)); up() }
        advance(100)
        assertEquals(null, park.selected)
        assertTrue(park.areControlsVisible)

        touch { down(Offset(20f, height * 0.6f)); up() }
        advance(100)
        assertEquals(false, park.areControlsVisible)
    }

    @Test
    fun draggingGroundMovesMapAndStopsAtEdge() {
        val before = park.camera
        touch { down(Offset(width * 0.1f, height * 0.2f)); moveBy(Offset(0f, 200f)); moveBy(Offset(0f, 200f)) }
        advance(50)
        assertTrue(park.camera.y < before.y)
        assertTrue(park.isMinimapVisible)
        touch { repeat(40) { moveBy(Offset(0f, 400f)) }; up() }
        advance(500)
        assertEquals(0f, park.camera.y, 0.01f)
    }

    @Test
    fun longPressLiftsDolphinAndDroppingOnLandReturnsItToSea() {
        touch { down(bodyOf(AnimalIds.DOLPHIN)) }
        advance(700)
        assertEquals(AnimalIds.DOLPHIN, park.heldId)

        // 화면 위쪽 끝으로 끌고 있으면 맵이 따라 올라가 땅이 나온다
        touch { moveTo(Offset(width / 2f, 60f)) }
        advance(1500)
        assertTrue(!ParkMap.canStand(AnimalZone.SEA, resident(AnimalIds.DOLPHIN).position))
        touch { up() }
        advance(1000)
        assertTrue(ParkMap.canStand(AnimalZone.SEA, resident(AnimalIds.DOLPHIN).position))
    }

    @Test
    fun rubbingSelectedAnimalPetsIt() {
        show(AnimalIds.CAT)
        touch {
            down(bodyOf(AnimalIds.CAT))
            repeat(12) { moveBy(Offset(if (it % 2 == 0) 70f else -70f, 0f)) }
        }
        advance(50)
        assertNotNull(resident(AnimalIds.CAT).reaction)
        assertTrue(park.line in resident(AnimalIds.CAT).animal.petLines)
    }

    @Test
    fun listTakesUserToChosenAnimal() {
        compose.runOnUiThread { park.openList() }
        advance(100)
        compose.onNodeWithText(resident(AnimalIds.CHICK).animal.name).performClick()
        advance(2000)
        assertEquals(AnimalIds.CHICK, park.selected?.id)
        val chick = resident(AnimalIds.CHICK).position - park.camera
        assertTrue(chick.x in 0f..396f && chick.y in 0f..605f)
    }

    @Test
    fun zoomButtonsWorkFromTheStart() {
        compose.onNodeWithContentDescription("축소").performClick()
        advance(100)
        assertEquals(0.75f, park.zoom, 0f)
        compose.onNodeWithContentDescription("확대").performClick()
        advance(100)
        assertEquals(1f, park.zoom, 0f)
    }

    @Test
    fun spreadingTwoFingersZoomsInWithoutSelectingAnimal() {
        touch {
            down(0, Offset(width * 0.4f, height * 0.5f))
            down(1, Offset(width * 0.6f, height * 0.5f))
            repeat(5) {
                updatePointerBy(0, Offset(-width * 0.02f, 0f))
                updatePointerBy(1, Offset(width * 0.02f, 0f))
                move()
            }
            up(0)
            up(1)
        }
        advance(100)
        // 간격은 두 번째 손가락이 닿은 다음 움직임부터 잰다: 0.24 → 0.40
        assertEquals(0.40f / 0.24f, park.zoom, 0.07f)
        assertEquals(null, park.selected)
    }
}
