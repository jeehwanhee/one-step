package com.jeepark.onestep.ui.park

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.jeepark.onestep.ui.animal.AnimalZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// 공원 그리기. 좌표계는 지도 단위(dp)를 화면 px로 늘린 상태이고, ParkView가 카메라만큼 옮긴 뒤 부른다.

/** 공원을 그리는 데 쓰는 그림들. 한 번 만들어 계속 쓴다. */
internal class ParkImages(val time: ParkTime) {
    val ground: ImageBitmap = paintParkGround(time).toImage()
    val tree: ImageBitmap = paintTree(time).toImage()
    val bench: ImageBitmap = paintBench(time).toImage()
    val animalFilter: ColorFilter = ColorFilter.tint(time.animalTint, BlendMode.Modulate)
}

internal fun PixelGrid.toImage(): ImageBitmap =
    Bitmap.createBitmap(pixels, columns, rows, Bitmap.Config.ARGB_8888).asImageBitmap()

/** 보이는 부분만 그린다. [clock]은 숨쉬기·물결에 쓰는 흐른 시간(초). */
internal fun DrawScope.drawPark(images: ParkImages, park: ParkState, viewport: ParkViewport, scale: Float, clock: Float) {
    val camera = park.camera
    translate(-(camera.x * scale).roundToInt().toFloat(), -(camera.y * scale).roundToInt().toFloat()) {
        drawMapImage(images.ground, MapPoint(0f, 0f), ParkMap.WIDTH, ParkMap.HEIGHT, scale)

        val held = park.held
        val scenery = ParkMap.trees.map { it.standing(images.tree, ParkMap.TREE_WIDTH, ParkMap.TREE_HEIGHT) } +
            ParkMap.benches.map { it.standing(images.bench, ParkMap.BENCH_WIDTH, ParkMap.BENCH_HEIGHT) }
        val visibleScenery = scenery.filter { it.isVisible(camera, viewport) }
        val animals = park.residents.filter { it.id != held?.id }

        // 발밑이 아래에 있는 것일수록 앞에 그려 나무 뒤로 지나가 보이게 한다. 나는 새는 언제나 나무 앞에 있다.
        val layers: List<Pair<Float, () -> Unit>> =
            visibleScenery.map { prop -> prop.bottom to { drawMapImage(prop.image, prop.topLeft, prop.width, prop.height, scale) } } +
                animals.map { resident ->
                    val depth = if (resident.animal.zone == AnimalZone.SKY) Float.MAX_VALUE else resident.position.y
                    depth to { drawResident(images, resident, scale, clock) }
                }
        layers.sortedBy { it.first }.forEach { (_, draw) -> draw() }

        if (images.time == ParkTime.NIGHT) drawFireflies(scale, clock)

        if (held != null) {
            drawLandingSpot(ParkMap.nearestStandable(held.animal.zone, held.position), scale)
            drawResident(images, held, scale, clock)
        }
    }
}

/** 밤에 저마다 다른 때에 천천히 밝아졌다 어두워지는 반딧불이. */
private fun DrawScope.drawFireflies(scale: Float, clock: Float) = FIREFLIES.forEachIndexed { i, spot ->
    val glow = 0.6f + 0.4f * sin(clock * 1.5f + i * 2.1f)
    fun block(x: Float, y: Float, width: Float, height: Float, color: Color) =
        drawRect(color, Offset((spot.x + x) * scale, (spot.y + y) * scale), Size(width * scale, height * scale))
    block(-4f, -8f, 12f, 20f, FIREFLY_GLOW.copy(alpha = 0.2f * glow))
    block(-8f, -4f, 20f, 12f, FIREFLY_GLOW.copy(alpha = 0.2f * glow))
    block(0f, 0f, 4f, 4f, FIREFLY.copy(alpha = glow))
}

private class StandingProp(val image: ImageBitmap, val topLeft: MapPoint, val width: Float, val height: Float) {
    val bottom: Float get() = topLeft.y + height
    fun isVisible(camera: MapPoint, viewport: ParkViewport) =
        topLeft.x < camera.x + viewport.width && topLeft.x + width > camera.x &&
            topLeft.y < camera.y + viewport.height && bottom > camera.y
}

private fun MapProp.standing(image: ImageBitmap, width: Float, height: Float) =
    StandingProp(image, topLeft, width * scale, height * scale)

// ===== 동물 =====

/**
 * 그림 한 장으로 움직임을 나타내는 변형 값.
 * @param tilt 발끝을 축으로 기운 각도.
 * @param flip 몸 가운데를 축으로 돈 각도. 180이면 거꾸로 서 있다.
 */
private data class Pose(
    val lift: Float = 0f,
    val tilt: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val flip: Float = 0f,
)

private fun ParkResident.pose(clock: Float): Pose {
    val current = action
    val base = when (current) {
        is ResidentAction.Walking -> {
            val phase = sin(current.walked / STRIDE * PI.toFloat())
            if (animal.zone == AnimalZone.SEA) Pose(lift = abs(phase) * 14f, tilt = phase * 8f)
            else Pose(lift = abs(phase) * 6f, tilt = phase * 6f)
        }
        is ResidentAction.Resting ->
            if (animal.zone == AnimalZone.SKY || animal.zone == AnimalZone.SEA) breathing(clock)
            else Pose(scaleX = 1.06f, scaleY = 0.84f)
        is ResidentAction.Playing -> {
            val turn = current.elapsed / current.trick.seconds * PI.toFloat()
            when (current.trick) {
                Trick.HOP -> Pose(lift = abs(sin(turn * HOPS)) * 26f)
                // 좌우 폭을 줄였다 뒤집어서 몸을 돌리는 것처럼 보인다. 끝나면 처음 방향이다
                Trick.SPIN -> Pose(lift = abs(sin(turn)) * 10f, scaleX = cos(turn * 2 * SPINS))
                Trick.HANDSTAND -> handstand(current.elapsed)
            }
        }
        is ResidentAction.Returning -> Pose(lift = sin(current.elapsed / HOP_SECONDS * PI.toFloat()) * 60f)
        ResidentAction.Held -> Pose(lift = 20f, tilt = sin(clock * 6f) * 4f, scaleX = 1.12f, scaleY = 1.12f)
        ResidentAction.Attending, is ResidentAction.Idle -> breathing(clock)
    }
    val bounce = reaction?.let { abs(sin(it.elapsed * BOUNCE_SPEED)) * BOUNCE_HEIGHT * (1f - it.elapsed / REACTION_SECONDS) } ?: 0f
    val flying = if (animal.zone == AnimalZone.SKY) altitude + sin(clock * 3f) * 4f else 0f
    return base.copy(lift = base.lift + bounce + flying)
}

/** 훌쩍 거꾸로 서서 비틀비틀 버티다가 다시 내려온다. */
private fun handstand(elapsed: Float): Pose {
    val untilEnd = Trick.HANDSTAND.seconds - elapsed
    val upsideDown = (minOf(elapsed, untilEnd) / FLIP_SECONDS).coerceIn(0f, 1f)
    return Pose(
        lift = sin(upsideDown * PI.toFloat()) * 14f,
        flip = upsideDown * 180f + if (upsideDown == 1f) sin((elapsed - FLIP_SECONDS) * 7f) * 6f else 0f,
    )
}

private fun ParkResident.breathing(clock: Float) = Pose(scaleY = 1f + sin(clock * 2.4f + id.hashCode() % 7) * 0.02f)

private fun DrawScope.drawResident(images: ParkImages, resident: ParkResident, scale: Float, clock: Float) {
    val pose = resident.pose(clock)
    val foot = Offset(resident.position.x * scale, resident.position.y * scale)
    drawGroundMark(resident, foot, pose.lift, scale)

    val sprite = resident.animal.sprite
    val width = sprite.width * resident.pixelSize * scale
    val height = sprite.height * resident.pixelSize * scale
    val body = Offset(foot.x, foot.y - pose.lift * scale)
    // 스프라이트 원본은 모두 왼쪽을 본다
    val mirror = if (resident.facesRight) -1f else 1f
    val middle = Offset(body.x, body.y - resident.height * scale / 2)
    withTransform({
        rotate(pose.flip, pivot = middle)
        rotate(pose.tilt, pivot = body)
        scale(pose.scaleX * mirror, pose.scaleY, pivot = body)
    }) {
        drawImage(
            image = sprite.image,
            dstOffset = IntOffset((body.x - width / 2).roundToInt(), (body.y - resident.height * scale).roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            colorFilter = images.animalFilter,
            filterQuality = FilterQuality.None,
        )
    }
    resident.reaction?.let { drawReaction(it, resident, Offset(body.x, body.y - resident.height * scale), scale) }
}

/** 땅에서는 그림자, 물에서는 물결. 높이 뜰수록 작아진다. */
private fun DrawScope.drawGroundMark(resident: ParkResident, foot: Offset, lift: Float, scale: Float) {
    val shrink = (1f - lift / 110f).coerceIn(0.45f, 1f) * resident.animal.size
    val size = Size(56f * shrink * scale, 12f * shrink * scale)
    val topLeft = Offset(foot.x - size.width / 2, foot.y - size.height / 2)
    val isInWater = ParkMap.canStand(AnimalZone.SEA, resident.position) || ParkMap.pond.contains(resident.position)
    if (isInWater && resident.animal.zone != AnimalZone.SKY) {
        drawOval(Color.White.copy(alpha = 0.35f), topLeft, size)
        drawOval(Color.White.copy(alpha = 0.9f), topLeft, size, style = Stroke(2f * scale))
    } else {
        drawOval(SHADOW, topLeft, size)
    }
}

private fun DrawScope.drawLandingSpot(spot: MapPoint, scale: Float) {
    val size = Size(88f * scale, 24f * scale)
    val topLeft = Offset(spot.x * scale - size.width / 2, spot.y * scale - size.height / 2)
    drawOval(Color.White.copy(alpha = 0.35f), topLeft, size)
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f * scale, 4f * scale))
    drawOval(Color.White, topLeft, size, style = Stroke(2f * scale, pathEffect = dash))
}

// ===== 반응 =====

/** 머리 위는 말풍선 자리이므로 하트와 간식은 몸 옆에 그린다. */
private fun DrawScope.drawReaction(reaction: Reaction, resident: ParkResident, head: Offset, scale: Float) {
    val progress = reaction.elapsed / REACTION_SECONDS
    val alpha = (1f - progress) * 1.6f
    when (reaction.kind) {
        ReactionKind.PET -> HEARTS.forEach { (side, drop, size) ->
            val x = side * (resident.width / 2 + 10f)
            val center = Offset(head.x + x * scale, head.y + (drop - progress * 26f) * scale)
            drawPath(heartPath(center, size * scale), HEART.copy(alpha = alpha.coerceIn(0f, 1f)))
        }
        // 간식은 보고 있는 쪽 얼굴 앞에서 발밑으로 떨어진다
        ReactionKind.SNACK -> if (progress < 0.5f) {
            val side = if (resident.facesRight) 1f else -1f
            val center = Offset(
                head.x + side * (resident.width / 2 + 10f) * scale,
                head.y + (progress * 2f * (resident.height - 10f)) * scale,
            )
            drawCircle(COOKIE, 10f * scale, center)
            COOKIE_CHIPS.forEach { (x, y) -> drawCircle(COOKIE_CHIP, 2f * scale, Offset(center.x + x * scale, center.y + y * scale)) }
        }
    }
}

private fun heartPath(center: Offset, size: Float) = Path().apply {
    val (x, y) = center
    moveTo(x, y + size * 0.45f)
    cubicTo(x - size * 0.75f, y, x - size * 0.45f, y - size * 0.55f, x, y - size * 0.18f)
    cubicTo(x + size * 0.45f, y - size * 0.55f, x + size * 0.75f, y, x, y + size * 0.45f)
    close()
}

private fun DrawScope.drawMapImage(image: ImageBitmap, topLeft: MapPoint, width: Float, height: Float, scale: Float) {
    drawImage(
        image = image,
        dstOffset = IntOffset((topLeft.x * scale).roundToInt(), (topLeft.y * scale).roundToInt()),
        dstSize = IntSize((width * scale).roundToInt(), (height * scale).roundToInt()),
        filterQuality = FilterQuality.None,
    )
}

private const val STRIDE = 22f
private const val HOPS = 3
private const val SPINS = 2
private const val FLIP_SECONDS = 0.45f

// 쓰다듬거나 간식을 줬을 때 살짝 들썩이는 높이(dp)와 빠르기
private const val BOUNCE_HEIGHT = 4f
private const val BOUNCE_SPEED = 7f
private val FIREFLY = Color(0xFFFBFFB0)
private val FIREFLY_GLOW = Color(0xFFE6F07A)
private val FIREFLIES = listOf(
    MapPoint(70f, 970f), MapPoint(140f, 948f), MapPoint(300f, 960f), MapPoint(404f, 1000f),
    MapPoint(424f, 1130f), MapPoint(350f, 1200f), MapPoint(220f, 1210f), MapPoint(90f, 1200f),
    MapPoint(40f, 1100f), MapPoint(820f, 760f), MapPoint(880f, 900f), MapPoint(940f, 940f),
    MapPoint(1010f, 890f), MapPoint(1160f, 930f), MapPoint(980f, 1030f), MapPoint(1090f, 1100f),
    MapPoint(800f, 1380f), MapPoint(880f, 1470f), MapPoint(940f, 1430f), MapPoint(1010f, 1390f),
    MapPoint(1060f, 1500f), MapPoint(1130f, 1440f), MapPoint(740f, 1470f), MapPoint(560f, 1380f),
    MapPoint(380f, 1380f), MapPoint(180f, 1350f),
)
private val SHADOW = Color(0xFF1E3C14).copy(alpha = 0.28f)
private val HEART = Color(0xFFE86A6A)
private val COOKIE = Color(0xFFC98B4B)
private val COOKIE_CHIP = Color(0xFF6B4A2A)
private val COOKIE_CHIPS = listOf(-4f to -3f, 4f to -2f, 0f to 4f)
// 몸 왼쪽(-1)·오른쪽(1), 머리 꼭대기에서 내려온 거리(dp), 크기(dp)
private val HEARTS = listOf(Triple(-1f, 26f, 20f), Triple(1f, 22f, 24f), Triple(1.3f, 42f, 16f))
