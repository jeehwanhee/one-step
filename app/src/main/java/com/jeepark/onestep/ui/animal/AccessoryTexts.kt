package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.text.TextSection
import com.jeepark.onestep.text.parseTextSections
import com.jeepark.onestep.text.readTextFile

// 악세서리의 이름·값은 src/main/resources/accessory_texts.txt에, 동물마다 쓰는 자리는 accessory_positions.txt에 있다.

private const val ACCESSORY_TEXT_FILE = "accessory_texts.txt"
private const val POSITION_TEXT_FILE = "accessory_positions.txt"

/** 그림 파일 이름과 저장 데이터에 쓰이므로 영어 소문자·숫자·밑줄만 받는다. */
private val ID_PATTERN = Regex("[a-z][a-z0-9_]*")

private val SPOT_PATTERN = Regex("""(-?\d{1,3})\s*,\s*(-?\d{1,3})""")

/** 동물마다 그림의 종류를 적는 항목. */
private val SHAPE_KEYS = mapOf(AccessorySlot.HAT to "모자 크기", AccessorySlot.GLASSES to "안경 종류")

private fun spotKey(name: String) = "$name 자리"

internal fun loadAccessories(): List<Accessory> =
    parseAccessories(readTextFile(ACCESSORY_TEXT_FILE)) { id, shape -> loadSprite("accessories/${id}_$shape.png") }

/** @param spriteOf 악세서리 id와 그림 파일 이름의 끝부분에 맞는 그림을 돌려준다. */
internal fun parseAccessories(text: String, spriteOf: (id: String, shape: String) -> PixelSprite): List<Accessory> =
    parseTextSections(ACCESSORY_TEXT_FILE, text, singleKeys = setOf("이름", "종류", "가격")).map { (id, section) ->
        require(ID_PATTERN.matches(id)) { "$ACCESSORY_TEXT_FILE [$id]: 영어 소문자, 숫자, 밑줄로 적어야 합니다" }
        val slot = section.value("종류", AccessorySlot.entries.joinToString(" / ") { it.label }) { line ->
            AccessorySlot.entries.firstOrNull { it.label == line }
        }
        Accessory(
            id = id,
            name = section.line("이름"),
            slot = slot,
            price = section.value("가격", "1 이상의 숫자") { line -> line.toIntOrNull()?.takeIf { it > 0 } },
            sprites = slot.shapes.mapValues { (_, shape) -> spriteOf(id, shape) },
        )
    }

internal fun loadAnimalFits(accessories: List<Accessory>): Map<String, AnimalFit> =
    parseAnimalFits(readTextFile(POSITION_TEXT_FILE), accessories)

/** 동물 id별로 악세서리를 쓰는 방법. */
internal fun parseAnimalFits(text: String, accessories: List<Accessory>): Map<String, AnimalFit> {
    val slots = AccessorySlot.entries
    val keys = SHAPE_KEYS.values + slots.map { spotKey(it.label) } + accessories.map { spotKey(it.name) }
    return parseTextSections(POSITION_TEXT_FILE, text, singleKeys = keys.toSet()).mapValues { (_, section) ->
        AnimalFit(
            shapes = slots.associateWith { slot ->
                section.value(SHAPE_KEYS.getValue(slot), slot.shapes.keys.joinToString(" / ")) { it.takeIf(slot.shapes::containsKey) }
            },
            spots = slots.associateWith { section.spot(spotKey(it.label)) },
            ownSpots = accessories.filter { spotKey(it.name) in section }.associate { it.id to section.spot(spotKey(it.name)) },
        )
    }
}

private fun TextSection.spot(key: String): AccessorySpot = value(key, "가로, 세로 (예: 4, 8)") { line ->
    SPOT_PATTERN.matchEntire(line)?.destructured?.let { (x, bottom) -> AccessorySpot(x.toInt(), bottom.toInt()) }
}
