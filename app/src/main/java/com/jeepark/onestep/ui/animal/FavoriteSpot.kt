package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.Pet
import kotlin.random.Random

private val ON_LAND = setOf(AnimalZone.LAND, AnimalZone.LAND_AND_POND)

/**
 * 친구마다 하나씩 갖는 좋아하는 자리. 공원에서 자주 가서 쉰다. 지도의 어디인지는 ParkMap이 정한다.
 * @param id 저장되는 이름([Pet.favoriteSpot]). 바꾸면 이미 만난 친구의 자리를 읽지 못한다.
 * @param label 화면에 보이는 이름.
 * @param zones 이 자리에 갈 수 있는 동물이 사는 곳.
 */
enum class FavoriteSpot(val id: String, val label: String, val zones: Set<AnimalZone>) {
    BENCH("bench", "벤치 옆", ON_LAND),
    PICNIC_MAT("picnic_mat", "돗자리 위", ON_LAND),
    POND_SIDE("pond_side", "연못가", ON_LAND + AnimalZone.SKY),
    FLOWERS("flowers", "꽃밭", ON_LAND + AnimalZone.SKY),
    TREE_SHADE("tree_shade", "나무 그늘", ON_LAND + AnimalZone.SKY),
    SAND("sand", "모래사장", ON_LAND + AnimalZone.SKY),
    POND("pond", "연못 속", setOf(AnimalZone.LAND_AND_POND)),
    HILL("hill", "언덕 위", setOf(AnimalZone.SKY)),
    CLOUD("cloud", "구름 곁", setOf(AnimalZone.SKY)),
    BIG_ROCK("big_rock", "큰 바위 옆", setOf(AnimalZone.SEA)),
    SMALL_ROCK("small_rock", "작은 바위 옆", setOf(AnimalZone.SEA)),
    SHALLOWS("shallows", "얕은 물가", setOf(AnimalZone.SEA)),
    DEEP_SEA("deep_sea", "먼바다", setOf(AnimalZone.SEA));

    companion object {
        fun allFor(zone: AnimalZone): List<FavoriteSpot> = entries.filter { zone in it.zones }

        /** [zone]에 사는 새 친구가 좋아할 자리를 하나 고른다. */
        fun drawRandom(zone: AnimalZone, random: Random = Random.Default): FavoriteSpot = allFor(zone).random(random)

        /** [pet]이 좋아하는 자리. 저장된 것이 없거나 [zone]에서 갈 수 없으면 id로 정해서 언제 보아도 같다. */
        fun of(pet: Pet, zone: AnimalZone): FavoriteSpot {
            val reachable = allFor(zone)
            return reachable.firstOrNull { it.id == pet.favoriteSpot }
                // 성격도 id로 정하므로, 같은 성격이 늘 같은 자리를 좋아하지 않게 다른 값을 쓴다
                ?: reachable["${pet.id}-spot".hashCode().mod(reachable.size)]
        }
    }
}
