package com.jeepark.onestep.ui.park

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jeepark.onestep.ui.animal.Animal
import kotlin.math.exp
import kotlin.random.Random

/**
 * 메인 화면 공원의 상태: 동물들, 보고 있는 위치, 고른 동물, 들고 있는 동물.
 * 화면은 매 프레임 [tick]을 부르고, 손가락 동작을 아래 함수들로 알려 준다.
 */
@Stable
class ParkState(private val random: Random = Random.Default) {

    internal var residents by mutableStateOf<List<ParkResident>>(emptyList())
        private set
    internal var camera by mutableStateOf(MapPoint(0f, 0f))
        private set
    internal var viewport by mutableStateOf<ParkViewport?>(null)
        private set

    /** 카드가 열려 있는 동물. */
    var selectedAnimal by mutableStateOf<Animal?>(null)
        private set
    /** 동물 찾기 목록이 열려 있는지. 카드와 목록은 동시에 열리지 않는다. */
    var isListOpen by mutableStateOf(false)
        private set
    /** 카드에 보이는 대사. */
    var line by mutableStateOf("")
        private set
    internal var heldId by mutableStateOf<String?>(null)
        private set
    internal var isMinimapVisible by mutableStateOf(false)
        private set

    private var cameraTarget: MapPoint? = null
    private var cameraVelocity = MapPoint(0f, 0f)
    private var minimapSeconds = 0f
    private var heldOnScreen = MapPoint(0f, 0f)
    private var grabOffset = MapPoint(0f, 0f)
    private var newestId: String? = null

    internal val held: ParkResident? get() = residents.firstOrNull { it.id == heldId }

    /** 공원에 나올 동물을 정한다. 이미 있던 동물은 자리를 지키고, 새 동물이 오면 그쪽을 비춘다. */
    fun setAnimals(animals: List<Animal>) {
        val existing = residents.associateBy { it.id }
        residents = animals.map { existing[it.id] ?: it.arrive() }
        if (animals.none { it.id == selectedAnimal?.id }) selectedAnimal = null
        if (animals.none { it.id == heldId }) heldId = null

        val newest = animals.lastOrNull { it.id !in existing } ?: return
        val isFirstArrival = existing.isEmpty()
        newestId = newest.id
        focusOn(newest.id, isInstant = isFirstArrival)
    }

    internal fun resize(newViewport: ParkViewport) {
        val isFirst = viewport == null
        viewport = newViewport
        camera = clampCamera(camera, newViewport)
        if (isFirst) newestId?.let { focusOn(it, isInstant = true) }
    }

    // ===== 시간 =====

    internal fun tick(seconds: Float) {
        moveCamera(seconds)
        residents = residents.map { it.advance(seconds, random) }
        followFinger(seconds)
        if (isMinimapVisible) {
            minimapSeconds -= seconds
            if (minimapSeconds <= 0f) isMinimapVisible = false
        }
    }

    private fun moveCamera(seconds: Float) {
        val view = viewport ?: return
        val target = cameraTarget
        if (target != null) {
            camera += (target - camera) * (1f - exp(-CAMERA_EASE * seconds))
            if (camera.distanceTo(target) < 0.5f) {
                camera = target
                cameraTarget = null
            }
        } else if (cameraVelocity != STILL) {
            camera = clampCamera(camera + cameraVelocity * seconds, view)
            cameraVelocity *= exp(-FLING_FRICTION * seconds)
            if (cameraVelocity.distanceTo(STILL) < 8f) cameraVelocity = STILL
        }
    }

    private fun followFinger(seconds: Float) {
        val id = heldId ?: return
        val view = viewport ?: return
        val scroll = edgeScrollVelocity(heldOnScreen, view)
        if (scroll != STILL) camera = clampCamera(camera + scroll * seconds, view)
        update(id) { it.copy(position = clampToMap(camera + heldOnScreen + grabOffset)) }
    }

    // ===== 맵 움직이기 (좌표는 화면 기준 dp) =====

    internal fun residentAt(onScreen: MapPoint): ParkResident? {
        val point = camera + onScreen
        return residents.filter { it.isHitBy(point) }.maxByOrNull { it.position.y }
    }

    internal fun stopCamera() {
        cameraTarget = null
        cameraVelocity = STILL
    }

    internal fun panBy(finger: MapPoint) {
        val view = viewport ?: return
        camera = clampCamera(camera - finger, view)
        showMinimap()
    }

    internal fun fling(fingerVelocity: MapPoint) {
        cameraVelocity = fingerVelocity * -1f
    }

    // ===== 동물 옮기기 =====

    internal fun lift(id: String, onScreen: MapPoint) {
        val resident = residents.firstOrNull { it.id == id } ?: return
        closeCards()
        stopCamera()
        heldOnScreen = onScreen
        grabOffset = resident.position - (camera + onScreen)
        heldId = id
        update(id) { it.copy(action = ResidentAction.Held) }
    }

    internal fun dragTo(onScreen: MapPoint) {
        heldOnScreen = onScreen
    }

    internal fun drop() {
        val id = heldId ?: return
        heldId = null
        update(id) { it.release(random) }
    }

    // ===== 동물과 놀기 =====

    fun select(id: String) {
        closeCards()
        val resident = residents.firstOrNull { it.id == id } ?: return
        selectedAnimal = resident.animal
        line = resident.animal.messages.randomOrNull(random).orEmpty()
        update(id) {
            // 놓을 수 없는 곳에서 돌아가던 중이면 도착할 자리에서 멈춘다
            val spot = (it.action as? ResidentAction.Returning)?.to ?: it.position
            it.copy(position = spot, action = ResidentAction.Attending)
        }
        focusOn(id, isInstant = false, verticalAnchor = CARD_OPEN_ANCHOR)
    }

    fun openList() {
        closeCards()
        isListOpen = true
    }

    /** 열려 있는 카드나 목록을 닫는다. 멈춰 있던 동물은 다시 돌아다닌다. */
    fun closeCards() {
        isListOpen = false
        val id = selectedAnimal?.id ?: return
        selectedAnimal = null
        update(id) { if (it.action == ResidentAction.Attending) it.copy(action = idle(random)) else it }
    }

    fun pet() = react(ReactionKind.PET) { it.petLines }

    fun giveSnack() = react(ReactionKind.SNACK) { it.snackLines }

    fun talk() = react(ReactionKind.TALK) { it.messages }

    private fun react(kind: ReactionKind, lines: (Animal) -> List<String>) {
        val animal = selectedAnimal ?: return
        // 같은 대사가 이어서 나오면 눌러도 반응이 없는 것처럼 보인다
        line = lines(animal).filter { it != line }.randomOrNull(random) ?: line
        update(animal.id) { it.copy(reaction = Reaction(kind)) }
    }

    // ===== 내부 =====

    private fun focusOn(id: String, isInstant: Boolean, verticalAnchor: Float = 0.5f) {
        val view = viewport ?: return
        val resident = residents.firstOrNull { it.id == id } ?: return
        val center = resident.position - MapPoint(0f, resident.altitude + resident.height / 2)
        val target = cameraCenteredOn(center, view, verticalAnchor)
        cameraVelocity = STILL
        if (isInstant) camera = target else cameraTarget = target
    }

    private fun showMinimap() {
        minimapSeconds = MINIMAP_SECONDS
        isMinimapVisible = true
    }

    private fun update(id: String, change: (ParkResident) -> ParkResident) {
        residents = residents.map { if (it.id == id) change(it) else it }
    }

    private fun Animal.arrive() = ParkResident(
        animal = this,
        position = ParkMap.HOME_SPOTS[id] ?: ParkMap.nearestStandable(zone, MAP_CENTER),
        facesRight = random.nextBoolean(),
        action = idle(random),
    )

    private companion object {
        val STILL = MapPoint(0f, 0f)
        val MAP_CENTER = MapPoint(ParkMap.WIDTH / 2, ParkMap.HEIGHT / 2)
        const val CAMERA_EASE = 7f
        const val FLING_FRICTION = 4f
        const val MINIMAP_SECONDS = 1.5f
        const val CARD_OPEN_ANCHOR = 0.35f

        fun clampToMap(point: MapPoint) =
            MapPoint(point.x.coerceIn(0f, ParkMap.WIDTH), point.y.coerceIn(0f, ParkMap.HEIGHT))
    }
}
