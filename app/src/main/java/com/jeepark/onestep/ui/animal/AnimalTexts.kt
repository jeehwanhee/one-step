package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.text.parseTextSections
import com.jeepark.onestep.text.readTextFile

/** 동물 한 마리의 이름·대사·소개. 내용은 `src/main/resources/animal_texts.txt`에 있다. */
data class AnimalTexts(
    val name: String,
    val messages: List<String>,
    val petLines: List<String>,
    val snackLines: List<String>,
    val profile: AnimalProfile,
)

private const val ANIMAL_TEXT_FILE = "animal_texts.txt"

/** 앱에 들어 있는 글 파일을 읽는다. 결과는 동물 id별. */
internal fun loadAnimalTexts(): Map<String, AnimalTexts> = parseAnimalTexts(readTextFile(ANIMAL_TEXT_FILE))

internal fun parseAnimalTexts(text: String): Map<String, AnimalTexts> =
    parseTextSections(
        fileName = ANIMAL_TEXT_FILE,
        text = text,
        singleKeys = setOf("이름", "성격", "좋아하는 것", "사는 곳"),
        listKeys = setOf("말 걸기", "쓰다듬기", "간식 주기"),
    ).mapValues { (_, section) ->
        AnimalTexts(
            name = section.line("이름"),
            messages = section.lines("말 걸기"),
            petLines = section.lines("쓰다듬기"),
            snackLines = section.lines("간식 주기"),
            profile = AnimalProfile(
                personality = section.line("성격"),
                likes = section.line("좋아하는 것"),
                habitat = section.line("사는 곳"),
            ),
        )
    }
