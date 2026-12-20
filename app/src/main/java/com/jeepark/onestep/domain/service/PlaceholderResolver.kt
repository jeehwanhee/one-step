package com.jeepark.onestep.domain.service

import com.jeepark.onestep.domain.model.Quest

// 퀘스트 문구의 {공원}/{도서관} 같은 자리표시자를 "근처 공원" 같은 일반 이름으로 바꾼다 (순수 함수).
// 앱은 사용자 위치를 쓰지 않으므로 실제 장소 이름은 넣지 않는다.

/** 자리표시자 → 화면에 보여줄 일반 이름. */
private val GENERIC_NAMES = mapOf(
    "{공원}"          to "근처 공원",
    "{도서관}"        to "근처 도서관",
    "{청년공간}"      to "근처 청년공간",
    "{정신건강센터}"  to "가까운 정신건강복지센터",
    "{체육시설}"      to "근처 체육시설",
)

/**
 * 각 퀘스트의 이름과 확인 질문에 든 자리표시자를 일반 이름으로 바꾼다.
 * 이미 쌓인 기록과 같은 형식으로 저장하도록, 바꾸기 전의 원래 문구를
 * [Quest.templateName]/[Quest.templateQuestion]에 남긴다.
 */
fun resolvePlaceholders(quests: List<Quest>): List<Quest> = quests.map { quest ->
    val name = withGenericNames(quest.questName)
    val question = withGenericNames(quest.confirmQuestion)
    if (name == quest.questName && question == quest.confirmQuestion) {
        quest
    } else {
        quest.copy(
            questName = name,
            confirmQuestion = question,
            templateName = quest.questName,
            templateQuestion = quest.confirmQuestion,
        )
    }
}

/** [text]의 자리표시자를 일반 이름으로 바꾼다. 원래 문구로 저장된 지난 기록을 화면에 보여줄 때도 쓴다. */
fun withGenericNames(text: String): String =
    GENERIC_NAMES.entries.fold(text) { acc, (placeholder, name) -> acc.replace(placeholder, name) }
