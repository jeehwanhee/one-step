package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.rules.pickWeighted
import kotlin.random.Random

// ★ 새 동물을 추가하려면 ★
//   1. src/main/resources/animals/<id>.png에 그림을 넣는다. 한 칸을 1px로, 배경은 투명하게, 왼쪽을 보게 그린다.
//   2. src/main/resources/animal_texts.txt에 [<id>] 항목을 적는다.
// 코드는 고치지 않아도 된다. 빠지거나 잘못 적은 것은 AnimalRegistryTest가 알려 준다.

/** 코드에서 콕 집어 쓰는 동물의 id. 새 동물을 여기에 적을 필요는 없다. */
object AnimalIds {
    const val CHICK = "chick"
    const val TURTLE = "turtle"
    const val CAT = "cat"
    const val DOLPHIN = "dolphin"
}

object AnimalRegistry {

    /** 전체 동물. 해금 레벨이 낮은 것부터이고, 같으면 파일에 적힌 순서다. */
    val all: List<Animal> = loadAnimals().sortedBy { it.unlockTier }

    private val byId: Map<String, Animal> = all.associateBy { it.id }

    /** [id]에 해당하는 동물. 없으면 null. */
    fun get(id: String): Animal? = byId[id]

    /** 새 친구로 나올 동물을 animal_texts.txt의 "뽑기 확률"대로 하나 뽑는다. */
    fun drawRandom(random: Random = Random.Default): Animal = pickWeighted(all, random) { it.drawWeight }
}
