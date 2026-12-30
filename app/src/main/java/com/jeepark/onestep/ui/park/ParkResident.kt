package com.jeepark.onestep.ui.park

import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.AnimalZone
import com.jeepark.onestep.ui.animal.Friend
import kotlin.math.PI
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
    data class Walking(val target: MapPoint, val walked: Float = 0f) : ResidentAction
    /** 사용자가 골라서 이쪽을 보고 멈춰 있다. */
    data object Attending : ResidentAction
    /** 사용자가 들고 있다. */
    data object Held : ResidentAction
    /** 살 수 없는 곳에 놓여 알맞은 자리로 뛰어 돌아가는 중. */
    data class Returning(val from: MapPoint, val to: MapPoint, val elapsed: Float = 0f) : ResidentAction
}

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

/** [seconds]만큼 시간이 지난 뒤의 상태. */
internal fun ParkResident.advance(seconds: Float, random: Random): ParkResident {
    val reacted = copy(reaction = reaction?.advance(seconds))
    return when (val current = action) {
        is ResidentAction.Idle ->
            if (current.remaining > seconds) reacted.copy(action = current.copy(remaining = current.remaining - seconds))
            else reacted.chooseNextAction(random)
        is ResidentAction.Resting ->
            if (current.remaining > seconds) reacted.copy(action = current.copy(remaining = current.remaining - seconds))
            else reacted.copy(action = idle(random))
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

private fun ParkResident.chooseNextAction(random: Random): ParkResident {
    // 스스로 움직이지 않는 동물은 늘 같은 모습으로 앉아 있다
    if (animal.walkSpeed == 0f) return copy(action = idle(random))
    if (random.nextFloat() < REST_CHANCE) return copy(action = ResidentAction.Resting(3f + random.nextFloat() * 4f))
    repeat(TARGET_ATTEMPTS) {
        val angle = random.nextFloat() * 2 * PI
        val distance = 60f + random.nextFloat() * 160f
        val target = position + MapPoint(cos(angle).toFloat(), sin(angle).toFloat()) * distance
        if (ParkMap.isClearPath(animal.zone, position, target)) {
            return copy(action = ResidentAction.Walking(target), facesRight = target.x >= position.x)
        }
    }
    return copy(action = idle(random))
}

private fun ParkResident.walk(walking: ResidentAction.Walking, seconds: Float, random: Random): ParkResident {
    val remaining = position.distanceTo(walking.target)
    val step = animal.walkSpeed * seconds
    if (remaining <= step) return copy(position = walking.target, action = idle(random))
    val next = position + (walking.target - position) * (step / remaining)
    // 출발 전에 길을 띄엄띄엄 확인하므로, 나무 모서리에 닿을 것 같으면 그 앞에서 멈춘다
    if (!ParkMap.canStand(animal.zone, next)) return copy(action = idle(random))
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
private const val REST_CHANCE = 0.25f
private const val TARGET_ATTEMPTS = 12
