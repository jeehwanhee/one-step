package com.jeepark.onestep.ui.screens.collection

import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.Personality

/**
 * 도감 한 칸: 동물 한 종류와, 지금까지 만난 그 종류의 친구들.
 * @param friends 만난 순서대로. 비어 있으면 아직 못 만난 종류다.
 */
data class GuideEntry(val animal: Animal, val friends: List<Friend>) {
    val isMet: Boolean get() = friends.isNotEmpty()
    val firstMetAt: Long? get() = friends.minOfOrNull { it.pet.metAt }
    val personalities: Set<Personality> get() = friends.map { it.personality }.toSet()
}

/** [animals] 순서대로 늘어놓은 도감. 뽑기로 나오지 않는 종류는 이미 만났을 때만 넣는다. */
fun animalGuide(friends: List<Friend>, animals: List<Animal>): List<GuideEntry> {
    val byAnimal = friends.groupBy { it.animal.id }
    return animals.map { GuideEntry(it, byAnimal[it.id].orEmpty()) }
        .filter { it.isMet || it.animal.drawWeight > 0 }
}
