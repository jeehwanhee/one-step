package com.jeepark.onestep.ui.animal

import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.rules.pickWeighted
import kotlin.random.Random

/**
 * 성격에 따른 걷는 방식. 아무 숫자도 바꾸지 않으면 평범하게 돌아다닌다.
 *
 * @param speed 동물 종류의 빠르기에 곱하는 배율.
 * @param restChance 한 번 멈춘 뒤에 걷는 대신 쉴 확률.
 * @param pause 멈추거나 쉬는 시간에 곱하는 배율.
 * @param distance 한 번에 걷는 거리(지도 dp).
 * @param company 다른 동물을 대하는 방식.
 * @param trickChance 멈춘 뒤에 엉뚱한 짓을 할 확률.
 */
data class Movement(
    val speed: Float = 1f,
    val restChance: Float = 0.25f,
    val pause: Float = 1f,
    val distance: ClosedFloatingPointRange<Float> = 60f..220f,
    val company: Company = Company.ANY,
    val trickChance: Float = 0f,
)

enum class Company { ANY, KEEPS_AWAY, SEEKS }

/**
 * 친구마다 하나씩 갖는 성격. 이름·확률·대사는 personality_texts.txt에 있고, 여기서는 걷는 방식을 정한다.
 * @param id 저장되는 이름([Pet.personality]). 바꾸면 이미 만난 친구의 성격을 읽지 못한다.
 * @param isRare 드물게 나와서 이름표가 금색인 성격.
 */
enum class Personality(val id: String, val movement: Movement, val isRare: Boolean = false) {
    LIVELY("lively", Movement(speed = 1.35f, restChance = 0.05f, pause = 0.5f)),
    RELAXED("relaxed", Movement(speed = 0.65f, restChance = 0.5f, pause = 1.6f, distance = 60f..160f)),
    CURIOUS("curious", Movement(restChance = 0.12f, pause = 0.8f, distance = 160f..380f)),
    SHY("shy", Movement(speed = 0.85f, pause = 1.2f, distance = 30f..100f, company = Company.KEEPS_AWAY)),
    AFFECTIONATE("affectionate", Movement(distance = 60f..300f, company = Company.SEEKS)),
    QUIRKY("quirky", Movement(speed = 1.1f, restChance = 0.1f, pause = 0.7f, trickChance = 0.5f), isRare = true);

    private val text: PersonalityText get() = TEXTS.getValue(id)

    val label: String get() = text.label
    val drawWeight: Int get() = text.drawWeight
    val messages: List<String> get() = text.messages
    val petLines: List<String> get() = text.petLines
    val snackLines: List<String> get() = text.snackLines

    companion object {
        private val TEXTS: Map<String, PersonalityText> by lazy { loadPersonalityTexts(entries.map { it.id }) }

        /** 새 친구의 성격을 personality_texts.txt의 "뽑기 확률"대로 하나 뽑는다. */
        fun drawRandom(random: Random = Random.Default): Personality = pickWeighted(entries, random) { it.drawWeight }

        /** [pet]의 성격. 성격이 생기기 전에 만난 친구는 id로 정해서 언제 보아도 같다. */
        fun of(pet: Pet): Personality {
            val common = entries.filterNot { it.isRare }
            return entries.firstOrNull { it.id == pet.personality } ?: common[pet.id.hashCode().mod(common.size)]
        }
    }
}
