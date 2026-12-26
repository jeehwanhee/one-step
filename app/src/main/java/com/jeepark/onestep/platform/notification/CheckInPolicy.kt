package com.jeepark.onestep.platform.notification

import com.jeepark.onestep.text.parseTextSections
import com.jeepark.onestep.text.readTextFile

object CheckInPolicy {

    data class Message(val title: String, val content: String)

    /** 마지막 접속 뒤 안부를 보내는 날(일). */
    val DAY_MARKS: List<Int> = listOf(2, 5, 10, 20, 30)

    /** 날짜별 문구. 내용은 `src/main/resources/check_in_texts.txt`에서 고친다. */
    val MESSAGES: Map<Int, Message> = loadMessages()

    val FINAL_MARK: Int = DAY_MARKS.last()

    // 배터리 절전으로 워커가 밀려 실행돼도 안부가 연달아 나가지 않도록, 아직 안 보낸 단계 중 가장 큰 것 하나만 고른다
    fun latestDueMark(daysSince: Int, lastSentMark: Int): Int? =
        DAY_MARKS.filter { it > lastSentMark && it <= daysSince }.maxOrNull()

    private fun loadMessages(): Map<Int, Message> {
        val sections = parseTextSections(TEXT_FILE, readTextFile(TEXT_FILE), singleKeys = setOf("제목", "내용"))
        return DAY_MARKS.associateWith { day ->
            val section = requireNotNull(sections["${day}일"]) { "$TEXT_FILE 에 [${day}일]이 없습니다" }
            Message(title = section.line("제목"), content = section.line("내용"))
        }
    }

    private const val TEXT_FILE = "check_in_texts.txt"
}
