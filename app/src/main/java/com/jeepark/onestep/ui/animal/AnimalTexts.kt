package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.rules.MAX_TIER
import com.jeepark.onestep.text.parseTextSections
import com.jeepark.onestep.text.readTextFile

// 동물의 이름·대사·사는 곳 등은 모두 src/main/resources/animal_texts.txt에 있다.

private const val ANIMAL_TEXT_FILE = "animal_texts.txt"

private const val MAX_DRAW_WEIGHT = 1000

internal const val DRAW_WEIGHT_RULE = "0부터 ${MAX_DRAW_WEIGHT}까지의 숫자"

internal fun toDrawWeight(line: String): Int? = line.toIntOrNull()?.takeIf { it in 0..MAX_DRAW_WEIGHT }

/** 그림 파일 이름과 저장 데이터에 쓰이므로 영어 소문자·숫자·밑줄만 받는다. */
private val ID_PATTERN = Regex("[a-z][a-z0-9_]*")

private val ZONES = mapOf(
    "땅" to AnimalZone.LAND,
    "바다" to AnimalZone.SEA,
    "하늘" to AnimalZone.SKY,
    "땅과 연못" to AnimalZone.LAND_AND_POND,
)

/** 앱에 들어 있는 파일에서 모든 동물을 읽는다. */
internal fun loadAnimals(): List<Animal> = parseAnimals(readTextFile(ANIMAL_TEXT_FILE), ::loadAnimalSprite)

/** @param spriteOf 동물 id에 맞는 그림을 돌려준다. */
internal fun parseAnimals(text: String, spriteOf: (String) -> PixelSprite): List<Animal> =
    parseTextSections(
        fileName = ANIMAL_TEXT_FILE,
        text = text,
        singleKeys = setOf("이름", "해금 레벨", "뽑기 확률", "사는 곳 종류", "빠르기", "크기", "좋아하는 것", "사는 곳"),
        listKeys = setOf("말 걸기", "쓰다듬기", "간식 주기"),
    ).map { (id, section) ->
        require(ID_PATTERN.matches(id)) { "$ANIMAL_TEXT_FILE [$id]: 영어 소문자, 숫자, 밑줄로 적어야 합니다" }
        Animal(
            id = id,
            name = section.line("이름"),
            unlockTier = section.value("해금 레벨", "0부터 ${MAX_TIER}까지의 숫자") { line ->
                line.toIntOrNull()?.takeIf { it in 0..MAX_TIER }
            },
            drawWeight = section.value("뽑기 확률", DRAW_WEIGHT_RULE, ::toDrawWeight),
            sprite = spriteOf(id),
            zone = section.value("사는 곳 종류", ZONES.keys.joinToString(" / ")) { ZONES[it] },
            walkSpeed = section.value("빠르기", "0 이상의 숫자") { line ->
                line.toFloatOrNull()?.takeIf { it >= 0f && it.isFinite() }
            },
            size = if ("크기" !in section) 1f else section.value("크기", "10부터 200까지의 숫자") { line ->
                line.toIntOrNull()?.takeIf { it in 10..200 }?.let { it / 100f }
            },
            messages = section.lines("말 걸기"),
            petLines = section.lines("쓰다듬기"),
            snackLines = section.lines("간식 주기"),
            profile = AnimalProfile(
                likes = section.line("좋아하는 것"),
                habitat = section.line("사는 곳"),
            ),
        )
    }
