package com.jeepark.onestep.ui.screens.meet

import com.jeepark.onestep.domain.rules.PARK_CAPACITY
import com.jeepark.onestep.domain.rules.pawPrintsNeeded

// 새 친구 만나기 화면의, 상황에 따라 달라지는 문구.

internal fun readyTitle(pawPrints: Int): String {
    val needed = pawPrintsNeeded(pawPrints)
    return if (needed == 0) "지금 새 친구를 만날 수 있어요" else "발자국 ${needed}개를 더 모으면 만날 수 있어요"
}

internal fun noRoomMessage(name: String): String {
    val particle = if (name.endsWithConsonant()) "은" else "는"
    return "${PARK_CAPACITY}마리까지 함께 지낼 수 있어요.\n$name$particle 쉼터에서 기다리고 있을게요."
}

/** 처음 만난 종류면 "새 친구", 또 만났으면 "두 번째 고양이". */
internal fun metBadge(animalName: String, ordinal: Int): String =
    if (ordinal <= 1) "새 친구" else "${ordinalWord(ordinal)} $animalName"

internal fun metTitle(animalName: String, ordinal: Int): String {
    val particle = if (animalName.endsWithConsonant()) "을" else "를"
    return if (ordinal <= 1) "$animalName$particle 만났어요!" else "$animalName$particle 또 만났어요!"
}

private fun ordinalWord(ordinal: Int): String =
    ORDINALS.getOrNull(ordinal - 2)?.let { "$it 번째" } ?: "${ordinal}번째"

private val ORDINALS = listOf("두", "세", "네", "다섯", "여섯", "일곱", "여덟", "아홉", "열")

/** 마지막 글자에 받침이 있는지. */
private fun String.endsWithConsonant(): Boolean =
    lastOrNull()?.let { it in '가'..'힣' && (it - '가') % FINAL_CONSONANTS != 0 } ?: false

private const val FINAL_CONSONANTS = 28
