package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.text.parseTextSections
import com.jeepark.onestep.text.readTextFile

private const val PERSONALITY_TEXT_FILE = "personality_texts.txt"

/** 성격 하나의 이름·뽑기 확률·대사. */
internal data class PersonalityText(
    val label: String,
    val drawWeight: Int,
    val messages: List<String>,
    val petLines: List<String>,
    val snackLines: List<String>,
)

internal fun loadPersonalityTexts(ids: List<String>): Map<String, PersonalityText> =
    parsePersonalityTexts(readTextFile(PERSONALITY_TEXT_FILE), ids)

/** @param ids 파일에 있어야 하는 성격들. 빠지거나 모르는 것이 있으면 예외를 던진다. */
internal fun parsePersonalityTexts(text: String, ids: List<String>): Map<String, PersonalityText> {
    val sections = parseTextSections(
        fileName = PERSONALITY_TEXT_FILE,
        text = text,
        singleKeys = setOf("이름", "뽑기 확률"),
        listKeys = setOf("말 걸기", "쓰다듬기", "간식 주기"),
    )
    require(sections.keys == ids.toSet()) { "$PERSONALITY_TEXT_FILE: 제목은 $ids 이어야 합니다 → ${sections.keys}" }
    return sections.mapValues { (_, section) ->
        PersonalityText(
            label = section.line("이름"),
            drawWeight = section.value("뽑기 확률", DRAW_WEIGHT_RULE, ::toDrawWeight),
            messages = section.lines("말 걸기"),
            petLines = section.lines("쓰다듬기"),
            snackLines = section.lines("간식 주기"),
        )
    }
}
