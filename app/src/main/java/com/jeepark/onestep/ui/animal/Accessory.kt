package com.jeepark.onestep.ui.animal

/**
 * 악세서리를 쓰는 곳. 한 마리가 곳마다 하나씩 쓴다. 적힌 순서대로 그려서 모자가 안경 위로 온다.
 * @param shapes 동물에 맞춰 고르는 그림의 종류. 텍스트 파일에 적는 이름 → 그림 파일 이름의 끝부분. 첫 번째가 가게에 보이는 그림이다.
 */
enum class AccessorySlot(val label: String, val shapes: Map<String, String>) {
    GLASSES("안경", linkedMapOf("두 알" to "two", "한 알" to "one", "부엉이용" to "owl", "거북이용" to "turtle")),
    HAT("모자", linkedMapOf("큰 것" to "big", "작은 것" to "small"));

    companion object {
        /** 화면에 늘어놓는 순서. */
        val shelves: List<AccessorySlot> = listOf(HAT, GLASSES)
    }
}

/**
 * 가게에서 파는 악세서리 한 종류. 내용은 accessory_texts.txt에 있다.
 * @param price 살 때 드는 발자국.
 * @param sprites 그림의 종류([AccessorySlot.shapes]의 이름)별 그림. 동물 그림 한 칸이 이 그림의 두 픽셀이다.
 */
data class Accessory(
    val id: String,
    val name: String,
    val slot: AccessorySlot,
    val price: Int,
    val sprites: Map<String, PixelSprite>,
) {
    /** 가게와 목록에 보이는 그림. */
    val picture: PixelSprite get() = sprites.getValue(slot.shapes.keys.first())
}

/** 동물 그림에서 악세서리를 그릴 자리. 단위는 반 칸이고, [x]는 왼쪽 끝, [bottom]은 아래쪽 끝이다. */
data class AccessorySpot(val x: Int, val bottom: Int)

/** 동물 한 종류가 악세서리를 쓰는 방법. */
data class AnimalFit(
    val shapes: Map<AccessorySlot, String>,
    private val spots: Map<AccessorySlot, AccessorySpot>,
    private val ownSpots: Map<String, AccessorySpot>,
) {
    /** [accessory]의 자리. 그 악세서리만의 자리가 없으면 같은 곳에 쓰는 것들의 자리. */
    fun spotOf(accessory: Accessory): AccessorySpot = ownSpots[accessory.id] ?: spots.getValue(accessory.slot)

    fun spriteOf(accessory: Accessory): PixelSprite = accessory.sprites.getValue(shapes.getValue(accessory.slot))
}

// ★ 새 악세서리는 accessory_texts.txt에 적힌 대로 그림과 글만 넣으면 된다. 빠진 것은 AccessoryRegistryTest가 알려 준다.
object AccessoryRegistry {

    /** 파는 순서대로. */
    val all: List<Accessory> = loadAccessories()

    private val byId: Map<String, Accessory> = all.associateBy { it.id }
    private val fits: Map<String, AnimalFit> = loadAnimalFits(all)

    /** [id]에 해당하는 악세서리. 없으면 null. */
    fun get(id: String): Accessory? = byId[id]

    /** [animalId]가 악세서리를 쓰는 방법. 아직 정하지 않은 동물이면 null이고, 써도 그려지지 않는다. */
    fun fitOf(animalId: String): AnimalFit? = fits[animalId]
}
