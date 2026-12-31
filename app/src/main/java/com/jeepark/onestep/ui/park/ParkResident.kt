package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.AnimalZone
import com.jeepark.onestep.ui.animal.Company
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.Movement
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// 공원에서 돌아다니는 동물 한 마리의 상태와 움직임 규칙. 시간(초)을 넣으면 다음 상태가 나오는 순수 계산이다.

/** 스프라이트 픽셀 한 칸의 지도 위 크기(dp). */
internal const val SPRITE_PIXEL = 3.5f

/** 하늘 동물이 그림자 위로 떠 있는 높이(dp). */
internal const val FLYING_HEIGHT = 34f

internal sealed interface ResidentAction {
    data class Idle(val remaining: Float) : ResidentAction
    data class Resting(val remaining: Float) : ResidentAction
    /** @param pace 평소 걸음에 곱하는 빠르기. 느닷없이 달릴 때 1보다 크다. */
    data class Walking(val target: MapPoint, val walked: Float = 0f, val pace: Float = 1f) : ResidentAction
    /** 엉뚱한 친구가 제자리에서 장난치는 중. */
    data class Playing(val trick: Trick, val elapsed: Float = 0f) : ResidentAction
    /** 사용자가 골라서 이쪽을 보고 멈춰 있다. */
    data object Attending : ResidentAction
    /** 사용자가 들고 있다. */
    data object Held : ResidentAction
    /** 살 수 없는 곳에 놓여 알맞은 자리로 뛰어 돌아가는 중. */
    data class Returning(val from: MapPoint, val to: MapPoint, val elapsed: Float = 0f) : ResidentAction
}

/** 제자리에서 폴짝폴짝 뛰거나, 빙글 돌거나, 물구나무를 선다. [seconds] 동안 한다. */
internal enum class Trick(val seconds: Float) { HOP(1.2f), SPIN(1.2f), HANDSTAND(2.8f) }

internal enum class ReactionKind { PET, SNACK }

internal data class Reaction(val kind: ReactionKind, val elapsed: Float = 0f)

/** 말풍선 하나. 잠깐 떠올랐다가 사라진다. */
internal data class Speech(val text: String, val elapsed: Float = 0f) {
    val alpha: Float
        get() = minOf(elapsed / APPEAR_SECONDS, (DURATION_SECONDS - elapsed) / FADE_SECONDS).coerceIn(0f, 1f)
    /** 아래에서 떠오르는 정도. 1에서 시작해 0이 되면 제자리이다. */
    val slide: Float get() = (1f - elapsed / APPEAR_SECONDS).coerceAtLeast(0f)

    fun advance(seconds: Float): Speech? =
        copy(elapsed = elapsed + seconds).takeIf { it.elapsed < DURATION_SECONDS }

    private companion object {
        const val APPEAR_SECONDS = 0.22f
        const val FADE_SECONDS = 0.18f
        const val DURATION_SECONDS = 2.6f
    }
}

internal data class ParkResident(
    val friend: Friend,
    val position: MapPoint,
    val facesRight: Boolean,
    val action: ResidentAction,
    val reaction: Reaction? = null,
) {
    val id: String get() = friend.id
    val animal: Animal get() = friend.animal
    /** 그림 한 칸을 그리는 크기(맵 거리, dp). */
    val pixelSize: Float get() = SPRITE_PIXEL * animal.size
    val width: Float get() = animal.sprite.width * pixelSize
    /** 발끝까지의 키. 스프라이트 아래쪽 빈 줄은 빼고 잰다. */
    val height: Float get() = animal.sprite.footRow * pixelSize
    val altitude: Float get() = if (animal.zone == AnimalZone.SKY) FLYING_HEIGHT else 0f

    /** 손가락으로 누른 [point]가 이 동물인지. 누르기 쉽게 조금 넓게 본다. */
    fun isHitBy(point: MapPoint): Boolean {
        val bottom = position.y - altitude
        return point.x in (position.x - width / 2 - TOUCH_MARGIN)..(position.x + width / 2 + TOUCH_MARGIN) &&
            point.y in (bottom - height - TOUCH_MARGIN)..(bottom + TOUCH_MARGIN)
    }

    private companion object {
        const val TOUCH_MARGIN = 6f
    }
}

/**
 * [seconds]만큼 시간이 지난 뒤의 상태.
 * @param everyone 함께 있는 동물들(자신이 들어 있어도 된다). 다가가거나 피하는 성격이 갈 곳을 고를 때 본다.
 */
internal fun ParkResident.advance(
    seconds: Float,
    random: Random,
    everyone: List<ParkResident> = emptyList(),
): ParkResident {
    val reacted = copy(reaction = reaction?.advance(seconds))
    return when (val current = action) {
        is ResidentAction.Idle ->
            if (current.remaining > seconds) reacted.copy(action = current.copy(remaining = current.remaining - seconds))
            else reacted.chooseNextAction(random, everyone.filter { it.id != id }.map { it.position })
        is ResidentAction.Resting ->
            if (current.remaining > seconds) reacted.copy(action = current.copy(remaining = current.remaining - seconds))
            else reacted.copy(action = pause(random))
        is ResidentAction.Playing ->
            if (current.elapsed + seconds < current.trick.seconds) reacted.copy(action = current.copy(elapsed = current.elapsed + seconds))
            else reacted.copy(action = pause(random))
        is ResidentAction.Walking -> reacted.walk(current, seconds, random)
        is ResidentAction.Returning -> reacted.hopBack(current, seconds, random)
        ResidentAction.Attending, ResidentAction.Held -> reacted
    }
}

/** 들고 있던 동물을 지금 자리에 놓는다. 살 수 없는 곳이면 가장 가까운 알맞은 자리로 뛰어간다. */
internal fun ParkResident.release(random: Random): ParkResident {
    val landing = ParkMap.nearestStandable(animal.zone, position)
    return if (landing == position) copy(action = idle(random))
    else copy(action = ResidentAction.Returning(position, landing), facesRight = landing.x >= position.x)
}

internal fun idle(random: Random) = ResidentAction.Idle(1f + random.nextFloat() * 3f)

private val ParkResident.movement: Movement get() = friend.personality.movement

/** 성격에 맞는 시간만큼 멈춰 서 있기. */
private fun ParkResident.pause(random: Random): ResidentAction.Idle =
    idle(random).let { it.copy(remaining = it.remaining * movement.pause) }

/** 성격에 맞는 시간만큼 앉아 쉬기. */
private fun ParkResident.rest(random: Random): ParkResident =
    copy(action = ResidentAction.Resting((3f + random.nextFloat() * 4f) * movement.pause))

private fun playTrick(random: Random) = ResidentAction.Playing(Trick.entries.random(random))

private fun ParkResident.chooseNextAction(random: Random, others: List<MapPoint>): ParkResident {
    if (random.nextFloat() < movement.trickChance) {
        val canDash = animal.walkSpeed > 0f && random.nextFloat() < DASH_CHANCE
        return if (canDash) startWalking(random, others, pace = DASH_PACE) else copy(action = playTrick(random))
    }
    // 스스로 움직이지 않는 동물은 늘 같은 모습으로 앉아 있다
    if (animal.walkSpeed == 0f) return copy(action = pause(random))
    if (random.nextFloat() < movement.restChance) {
        return rest(random)
    }
    val neighbor = others.minByOrNull { it.distanceTo(position) }
    val isTogether = neighbor != null && neighbor.distanceTo(position) < TOGETHER_DISTANCE
    if (movement.company == Company.SEEKS && isTogether) {
        if (random.nextFloat() < STAY_CHANCE) {
            return copy(action = pause(random), facesRight = checkNotNull(neighbor).x >= position.x)
        }
        // 함께 있을 때는 좋아하는 자리보다 친구가 먼저다
        if (random.nextFloat() < KEEP_COMPANY_CHANCE) return startWalking(random, others)
    }
    return visitFavoriteSpot(random) ?: startWalking(random, others)
}

/** 가끔 좋아하는 자리로 향하고, 거기 있을 때는 자주 쉰다. 이번에는 갈 마음이 없으면 null. */
private fun ParkResident.visitFavoriteSpot(random: Random): ParkResident? {
    val place = ParkMap.placesOf(friend.favoriteSpot).minBy { it.distanceTo(position) }
    val distance = position.distanceTo(place)
    if (distance < AT_FAVORITE_DISTANCE) {
        return if (random.nextFloat() < movement.restChance + MORE_REST_AT_FAVORITE) rest(random) else null
    }
    if (random.nextFloat() >= GO_TO_FAVORITE_CHANCE) return null

    // 한 번에 걷는 거리는 성격을 따른다. 곧장 갈 수 없으면 갈 수 있는 곳 가운데 가장 가까워지는 데로 돌아간다
    val step = (distance - random.nextFloat() * AT_FAVORITE_DISTANCE).coerceAtMost(movement.distance.endInclusive)
    val straight = position + (place - position) * (step / distance)
    val target = if (ParkMap.isClearPath(animal.zone, position, straight)) straight
    else reachableTargets(random).minByOrNull { it.distanceTo(place) } ?: return null
    return walkTo(target)
}

private fun ParkResident.startWalking(random: Random, others: List<MapPoint>, pace: Float = 1f): ParkResident {
    val targets = reachableTargets(random)
    fun distanceToOthers(point: MapPoint) = others.minOfOrNull { it.distanceTo(point) } ?: Float.MAX_VALUE
    val target = when (movement.company) {
        Company.ANY -> targets.firstOrNull()
        // 충분히 떨어져 있으면 더 멀리 가려고 구석으로 몰리지 않는다
        Company.KEEPS_AWAY -> targets.maxByOrNull { distanceToOthers(it).coerceAtMost(ALONE_DISTANCE) }
        // 겹쳐 서지 않고 바로 옆에 선다
        Company.SEEKS -> targets.minByOrNull { abs(distanceToOthers(it) - BESIDE_DISTANCE) }
    } ?: return copy(action = pause(random))
    return walkTo(target, pace)
}

private fun ParkResident.walkTo(target: MapPoint, pace: Float = 1f): ParkResident =
    copy(action = ResidentAction.Walking(target, pace = pace), facesRight = target.x >= position.x)

/** 아무 방향으로나 골라 본, 곧장 걸어갈 수 있는 곳들. */
private fun ParkResident.reachableTargets(random: Random): Sequence<MapPoint> =
    generateSequence { randomTarget(random) }.take(TARGET_ATTEMPTS)
        .filter { ParkMap.isClearPath(animal.zone, position, it) }

private fun ParkResident.randomTarget(random: Random): MapPoint {
    val angle = random.nextFloat() * 2 * PI
    val range = movement.distance
    val distance = range.start + random.nextFloat() * (range.endInclusive - range.start)
    return position + MapPoint(cos(angle).toFloat(), sin(angle).toFloat()) * distance
}

private fun ParkResident.walk(walking: ResidentAction.Walking, seconds: Float, random: Random): ParkResident {
    // 엉뚱한 친구는 걷다가도 갑자기 멈춰서 장난친다
    if (random.nextFloat() < movement.trickChance * MID_WALK_TRICKS_PER_SECOND * seconds) {
        return copy(action = playTrick(random))
    }
    val remaining = position.distanceTo(walking.target)
    val step = animal.walkSpeed * movement.speed * walking.pace * seconds
    if (remaining <= step) return copy(position = walking.target, action = pause(random))
    val next = position + (walking.target - position) * (step / remaining)
    // 출발 전에 길을 띄엄띄엄 확인하므로, 나무 모서리에 닿을 것 같으면 그 앞에서 멈춘다
    if (!ParkMap.canStand(animal.zone, next)) return copy(action = pause(random))
    return copy(
        position = next,
        action = walking.copy(walked = walking.walked + step),
    )
}

private fun ParkResident.hopBack(hop: ResidentAction.Returning, seconds: Float, random: Random): ParkResident {
    val elapsed = hop.elapsed + seconds
    if (elapsed >= HOP_SECONDS) return copy(position = hop.to, action = idle(random))
    return copy(
        position = hop.from + (hop.to - hop.from) * (elapsed / HOP_SECONDS),
        action = hop.copy(elapsed = elapsed),
    )
}

private fun Reaction.advance(seconds: Float): Reaction? =
    copy(elapsed = elapsed + seconds).takeIf { it.elapsed < REACTION_SECONDS }

internal const val HOP_SECONDS = 0.6f
internal const val REACTION_SECONDS = 1.4f
private const val DASH_CHANCE = 0.35f
private const val DASH_PACE = 2.5f
private const val MID_WALK_TRICKS_PER_SECOND = 0.3f

// 다른 동물과의 거리(지도 dp)
private const val BESIDE_DISTANCE = 65f
private const val TOGETHER_DISTANCE = 100f
private const val ALONE_DISTANCE = 200f
private const val STAY_CHANCE = 0.6f
private const val KEEP_COMPANY_CHANCE = 0.8f
private const val TARGET_ATTEMPTS = 12

// 좋아하는 자리
private const val AT_FAVORITE_DISTANCE = 50f
private const val GO_TO_FAVORITE_CHANCE = 0.4f
private const val MORE_REST_AT_FAVORITE = 0.4f
