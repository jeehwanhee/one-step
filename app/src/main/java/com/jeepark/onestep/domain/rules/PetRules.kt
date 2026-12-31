package com.jeepark.onestep.domain.rules

import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.PrevQuest
import com.jeepark.onestep.domain.model.User
import java.time.ZoneId
import kotlin.random.Random

// 발자국과 동물 만나기 규칙 (순수 함수, Firebase/Android 의존 없음).

/** 새 친구를 한 번 만나는 데 드는 발자국. */
const val MEET_COST = 50

/** 처음 온 사용자에게 첫 동물과 함께 주는 발자국. 바로 한 번 만날 수 있는 만큼이다. */
const val STARTER_PAW_PRINTS = MEET_COST

/** 공원에 함께 나와 있을 수 있는 동물 수. */
const val PARK_CAPACITY = 12

const val PET_NAME_MAX_LENGTH = 8

/** 새 친구를 만나려면 더 모아야 하는 발자국. 지금 만날 수 있으면 0. */
fun pawPrintsNeeded(pawPrints: Int): Int = (MEET_COST - pawPrints).coerceAtLeast(0)

/** 이름을 [PET_NAME_MAX_LENGTH]자까지만 남긴다. 두 글자 자리를 쓰는 이모지가 반으로 잘리면 저장할 수 없어서 통째로 뺀다. */
fun limitPetName(input: String): String =
    input.take(PET_NAME_MAX_LENGTH).let { if (it.lastOrNull()?.isHighSurrogate() == true) it.dropLast(1) else it }

/** 저장할 이름: 앞뒤 빈칸을 떼고 길이를 맞춘다. 비어 있으면 [default](동물 종류 이름). */
fun petNameOrDefault(input: String, default: String): String =
    limitPetName(input.trim()).trim().ifEmpty { default }

/** [weightOf]의 비율대로 하나를 뽑는다. 0인 것은 나오지 않는다. */
fun <T> pickWeighted(items: List<T>, random: Random, weightOf: (T) -> Int): T {
    val total = items.sumOf(weightOf)
    require(total > 0) { "뽑을 수 있는 것이 없습니다" }
    var ticket = random.nextInt(total)
    return items.first { item ->
        ticket -= weightOf(item)
        ticket < 0
    }
}

/** [pet]을 만난 뒤에 끝낸 퀘스트의 수. 쉬고 있던 동안 끝낸 것도 센다. */
fun questsTogether(pet: Pet, completed: List<PrevQuest>, zone: ZoneId = ZoneId.systemDefault()): Int {
    val metDate = QuestDate.doneDateOf(pet.metAt, zone)
    return completed.count { it.doneDate >= metDate }
}

sealed interface MeetResult {
    /** 만났다. 발자국 [MEET_COST]를 쓰고 [pet]을 저장한다. */
    data class Met(val pet: Pet) : MeetResult

    /** 같은 요청이 이미 저장돼 있다(응답을 못 받아 다시 시도한 경우). 발자국을 또 쓰지 않는다. */
    data class AlreadyMet(val pet: Pet) : MeetResult

    data object NotEnoughPawPrints : MeetResult
}

/** [newcomer]를 만난 결과. 공원이 가득 찼으면 쉬고 있는 상태로 온다. */
fun meetPet(user: User, newcomer: Pet): MeetResult {
    user.pets[newcomer.id]?.let { return MeetResult.AlreadyMet(it) }
    if (pawPrintsNeeded(user.pawPrints) > 0) return MeetResult.NotEnoughPawPrints
    return MeetResult.Met(newcomer.copy(inPark = user.pets.values.count { it.inPark } < PARK_CAPACITY))
}
