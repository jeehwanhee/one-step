package com.jeepark.onestep.ui.park

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
    /** 확대 배율. 1이면 지도 1dp가 화면 1dp이다. */
    internal var zoom by mutableFloatStateOf(1f)
        private set
    /** 지금 배율로 화면에 보이는 지도의 크기. */
    internal var viewport by mutableStateOf<ParkViewport?>(null)
        private set

    /** 카드가 열려 있는 동물. */
    var selectedAnimal by mutableStateOf<Animal?>(null)
        private set
    /** 동물 찾기 목록이 열려 있는지. 카드와 목록은 동시에 열리지 않는다. */
    var isListOpen by mutableStateOf(false)
        private set
    /** 공원 위의 버튼과 퀘스트 카드·버튼이 보이는지. 빈 곳을 누를 때마다 바뀐다. */
    var areControlsVisible by mutableStateOf(true)
        private set
    /** 고른 동물이 마지막으로 한 말. */
    var line by mutableStateOf("")
        private set
    /** 고른 동물의 머리 위에 떠 있는 말풍선. */
    internal var speech by mutableStateOf<Speech?>(null)
        private set
    internal var heldId by mutableStateOf<String?>(null)
        private set
    internal var isMinimapVisible by mutableStateOf(false)
        private set

    private var screen by mutableStateOf<ParkViewport?>(null)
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
        val staying = animals.mapNotNull { existing[it.id] }
        val arrived = animals.filter { it.id !in existing }.fold(emptyList<ParkResident>()) { placed, animal ->
            placed + animal.arrive(taken = (staying + placed).map { it.position })
        }
        val present = (staying + arrived).associateBy { it.id }
        residents = animals.map { present.getValue(it.id) }
        if (animals.none { it.id == selectedAnimal?.id }) selectedAnimal = null
        if (animals.none { it.id == heldId }) heldId = null

        val newest = animals.lastOrNull { it.id !in existing } ?: return
        val isFirstArrival = existing.isEmpty()
        newestId = newest.id
        focusOn(newest.id, isInstant = isFirstArrival)
    }

    val canZoomIn: Boolean get() = zoom < MAX_ZOOM
    val canZoomOut: Boolean get() = screen?.let { zoom > minZoom(it) } ?: false

    /**
     * 공원이 놓인 화면의 크기(dp)를 알린다.
     * 전체 화면으로 바뀌면 보던 곳이 가운데에 남고, 아래쪽만 늘거나 줄면 맵이 제자리에 있다.
     */
    internal fun resize(newScreen: ParkViewport) {
        val old = viewport
        val isSameWidth = screen?.width == newScreen.width
        screen = newScreen
        zoom = clampZoom(zoom, newScreen)
        val view = ParkViewport(newScreen.width / zoom, newScreen.height / zoom)
        viewport = view
        if (old == null) {
            newestId?.let { focusOn(it, isInstant = true) }
            return
        }
        val shift =
            if (isSameWidth) STILL else MapPoint(old.width - view.width, old.height - view.height) * 0.5f
        cameraTarget = cameraTarget?.let { clampCamera(it + shift, view) }
        camera = clampCamera(camera + shift, view)
    }

    // ===== 시간 =====

    internal fun tick(seconds: Float) {
        moveCamera(seconds)
        residents = residents.map { it.advance(seconds, random) }
        followFinger(seconds)
        speech = speech?.advance(seconds)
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
        val onScreenDp = ParkViewport(view.width * zoom, view.height * zoom)
        val scroll = edgeScrollVelocity(heldOnScreen * zoom, onScreenDp) * (1f / zoom)
        if (scroll != STILL) camera = clampCamera(camera + scroll * seconds, view)
        update(id) { it.copy(position = clampToMap(camera + heldOnScreen + grabOffset)) }
    }

    // ===== 맵 움직이기 (좌표는 화면 왼쪽 위에서 잰 지도 거리) =====

    internal fun residentAt(onScreen: MapPoint): ParkResident? {
        val point = camera + onScreen
        return residents.filter { it.isHitBy(point) }.maxByOrNull { it.position.y }
    }

    /** 움직이던 맵을 멈춘다. 움직이고 있었으면 true. */
    internal fun stopCamera(): Boolean {
        val wasMoving = cameraTarget != null || cameraVelocity != STILL
        cameraTarget = null
        cameraVelocity = STILL
        return wasMoving
    }

    /**
     * 빈 곳을 눌렀을 때: 카드가 열려 있으면 닫고, 아니면 공원 위의 버튼과 퀘스트를 숨기거나 다시 보인다.
     * @param wasMoving 미끄러지던 맵을 멈추려고 누른 것이면 숨기지 않는다.
     */
    internal fun tapGround(wasMoving: Boolean) {
        when {
            isListOpen || selectedAnimal != null -> closeCards()
            !wasMoving -> areControlsVisible = !areControlsVisible
        }
    }

    fun showControls() {
        areControlsVisible = true
    }

    internal fun panBy(finger: MapPoint) {
        val view = viewport ?: return
        camera = clampCamera(camera - finger, view)
        showMinimap()
    }

    /** 화면의 [focus] 지점에 보이던 곳을 그 자리에 둔 채 배율을 바꾼다. */
    internal fun zoomTo(newZoom: Float, focus: MapPoint) {
        val size = screen ?: return
        val next = clampZoom(newZoom, size)
        if (next == zoom) return
        val point = camera + focus
        val focusAfter = focus * (zoom / next)
        val view = ParkViewport(size.width / next, size.height / next)
        zoom = next
        viewport = view
        camera = clampCamera(point - focusAfter, view)
        showMinimap()
    }

    fun zoomIn() = zoomFromCenter(ZOOM_LEVELS.firstOrNull { it > zoom } ?: MAX_ZOOM)

    fun zoomOut() = zoomFromCenter(ZOOM_LEVELS.lastOrNull { it < zoom } ?: 0f)

    private fun zoomFromCenter(newZoom: Float) {
        val view = viewport ?: return
        stopCamera()
        zoomTo(newZoom, MapPoint(view.width / 2, view.height / 2))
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

    /** 동물을 고르면 말풍선으로 말을 건넨다. 이미 고른 동물을 다시 누르면 다른 말을 한다. */
    fun select(id: String) {
        if (selectedAnimal?.id != id) closeCards()
        val resident = residents.firstOrNull { it.id == id } ?: return
        selectedAnimal = resident.animal
        say(resident.animal.messages)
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
        speech = null
        update(id) { if (it.action == ResidentAction.Attending) it.copy(action = idle(random)) else it }
    }

    fun pet() = react(ReactionKind.PET) { it.petLines }

    fun giveSnack() = react(ReactionKind.SNACK) { it.snackLines }

    private fun react(kind: ReactionKind, lines: (Animal) -> List<String>) {
        val animal = selectedAnimal ?: return
        say(lines(animal))
        update(animal.id) { it.copy(reaction = Reaction(kind)) }
    }

    private fun say(lines: List<String>) {
        // 같은 대사가 이어서 나오면 눌러도 반응이 없는 것처럼 보인다
        line = lines.filter { it != line }.randomOrNull(random) ?: line
        speech = Speech(line)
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

    private fun Animal.arrive(taken: List<MapPoint>) = ParkResident(
        animal = this,
        position = ParkMap.homeSpot(zone, taken),
        facesRight = random.nextBoolean(),
        action = idle(random),
    )

    private companion object {
        val STILL = MapPoint(0f, 0f)
        const val CAMERA_EASE = 7f
        const val FLING_FRICTION = 7f
        val ZOOM_LEVELS = listOf(0.5f, 0.75f, 1f, 1.5f, 2f)
        const val MINIMAP_SECONDS = 1.5f
        const val CARD_OPEN_ANCHOR = 0.35f

        fun clampToMap(point: MapPoint) =
            MapPoint(point.x.coerceIn(0f, ParkMap.WIDTH), point.y.coerceIn(0f, ParkMap.HEIGHT))
    }
}
