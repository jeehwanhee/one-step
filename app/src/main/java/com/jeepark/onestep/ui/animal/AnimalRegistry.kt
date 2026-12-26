package com.jeepark.onestep.ui.animal

// 동물 목록과 해금 티어·움직임을 관리한다.
// 이름·대사·소개 글은 src/main/resources/animal_texts.txt에서 고친다.
//
// ★ 새 동물을 추가하려면 ★
//   1. ui/animal/PixelAnimals.kt에 스프라이트(X_COLORS / X_PIXELS / X_SPRITE)를 만든다.
//   2. 아래 AnimalIds에 id를 추가하고 AnimalRegistry.all에 등록한다.
//   3. src/main/resources/animal_texts.txt에 이름·소개·대사를 적는다.
//   4. ui/park/ParkLayouts.kt의 모든 배치(variant)와 ui/park/ParkMap.kt의 HOME_SPOTS에 위치를 추가한다.
// 하나라도 빠지면 AnimalTextsTest / ParkLayoutsTest / ParkMapTest가 실패한다.

/** 동물의 고정 식별자. 저장하거나 화면 사이에 넘길 때 인덱스 대신 이 값을 쓴다. */
object AnimalIds {
    const val CHICK = "chick"
    const val TURTLE = "turtle"
    const val CAT = "cat"
    const val DOG = "dog"
    const val BLUEBIRD = "bluebird"
    const val BEAR = "bear"
    const val HORSE = "horse"
    const val DOLPHIN = "dolphin"
}

object AnimalRegistry {

    private val texts: Map<String, AnimalTexts> = loadAnimalTexts()

    /** 전체 동물. 공원에서 그리는 순서이자 탭 판정 순서이기도 하다. */
    val all: List<Animal> = listOf(
        animal(
            id = AnimalIds.CHICK, unlockTier = 0, sprite = CHICK_SPRITE,
            zone = AnimalZone.LAND, walkSpeed = 34f, spriteFacesRight = false,
        ),
        animal(
            id = AnimalIds.TURTLE, unlockTier = 1, sprite = TURTLE_SPRITE,
            zone = AnimalZone.LAND_AND_POND, walkSpeed = 14f, spriteFacesRight = false,
        ),
        animal(
            id = AnimalIds.CAT, unlockTier = 2, sprite = CAT_SPRITE,
            zone = AnimalZone.LAND, walkSpeed = 36f, spriteFacesRight = false,
        ),
        animal(
            id = AnimalIds.DOG, unlockTier = 3, sprite = DOG_SPRITE,
            zone = AnimalZone.LAND, walkSpeed = 54f, spriteFacesRight = true,
        ),
        animal(
            id = AnimalIds.BLUEBIRD, unlockTier = 4, sprite = BLUEBIRD_SPRITE,
            zone = AnimalZone.SKY, walkSpeed = 62f, spriteFacesRight = true,
        ),
        animal(
            id = AnimalIds.BEAR, unlockTier = 5, sprite = BEAR_SPRITE,
            zone = AnimalZone.LAND, walkSpeed = 26f, spriteFacesRight = false,
        ),
        animal(
            id = AnimalIds.HORSE, unlockTier = 6, sprite = HORSE_SPRITE,
            zone = AnimalZone.LAND, walkSpeed = 58f, spriteFacesRight = false,
        ),
        animal(
            id = AnimalIds.DOLPHIN, unlockTier = 7, sprite = DOLPHIN_SPRITE,
            zone = AnimalZone.SEA, walkSpeed = 50f, spriteFacesRight = true,
        ),
    )

    private fun animal(
        id: String,
        unlockTier: Int,
        sprite: PixelSprite,
        zone: AnimalZone,
        walkSpeed: Float,
        spriteFacesRight: Boolean,
    ): Animal {
        val text = requireNotNull(texts[id]) { "animal_texts.txt에 [$id]가 없습니다" }
        return Animal(
            id = id,
            name = text.name,
            unlockTier = unlockTier,
            sprite = sprite,
            zone = zone,
            walkSpeed = walkSpeed,
            spriteFacesRight = spriteFacesRight,
            messages = text.messages,
            petLines = text.petLines,
            snackLines = text.snackLines,
            profile = text.profile,
        )
    }

    private val byId: Map<String, Animal> = all.associateBy { it.id }

    /** [id]에 해당하는 동물. 없으면 null. */
    fun get(id: String): Animal? = byId[id]

    /** [tier]에 도달한 사용자가 해금한 동물들 (레지스트리 순서). */
    fun unlockedAt(tier: Int): List<Animal> = all.filter { tier >= it.unlockTier }

    /** [tier]에서 가장 최근에 해금된 동물. 해금 티어가 같으면 레지스트리에서 뒤에 있는 동물. */
    fun latestUnlocked(tier: Int): Animal? = unlockedAt(tier).sortedBy { it.unlockTier }.lastOrNull()
}
