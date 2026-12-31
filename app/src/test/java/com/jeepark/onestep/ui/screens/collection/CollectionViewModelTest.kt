package com.jeepark.onestep.ui.screens.collection

import com.jeepark.onestep.MainDispatcherRule
import com.jeepark.onestep.data.repository.FakePetRepository
import com.jeepark.onestep.data.repository.FakeUserRepository
import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.PrevQuest
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.ui.animal.AccessorySlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class CollectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val chick = Pet(id = "b", animalId = "chick", name = "삐약이", metAt = 1L)
    private val cat = Pet(id = "a", animalId = "cat", name = "치즈", metAt = 2L)

    private fun viewModelOf(users: FakeUserRepository) = CollectionViewModel(users, FakePetRepository(users))

    private fun petMap(vararg pets: Pet) = pets.associateBy { it.id }

    @Test
    fun `사용자 로드에 성공하면 user와 완료 퀘스트, 친구들이 채워진다`() {
        // Arrange
        val earlier = PrevQuest(questName = "먼저 완료", doneDate = "2026.01.01 10:00:00")
        val later = PrevQuest(questName = "나중에 완료", doneDate = "2026.02.01 10:00:00")
        val user = User(nickname = "테스터", prevQuests = listOf(earlier, later), pets = petMap(cat, chick))
        val fakeRepo = FakeUserRepository(user = user)

        // Act
        val viewModel = viewModelOf(fakeRepo)

        // Assert
        assertEquals(user, viewModel.user.value)
        assertEquals(listOf(later, earlier), viewModel.completedQuests.value) // 최신순 정렬
        assertEquals(listOf(chick, cat), viewModel.friends.value.map { it.pet }) // 만난 순서
        assertEquals(setOf("chick", "cat"), viewModel.guide.value.filter { it.isMet }.map { it.animal.id }.toSet())
        assertNull(viewModel.loadError.value)
    }

    @Test
    fun `메인 화면에서 퀘스트를 완료하면 다시 불러오지 않아도 완료 목록이 바뀐다`() {
        // 하단 탭 이동은 ViewModel을 유지하므로, 한 번만 읽으면 앱을 다시 켤 때까지 갱신되지 않던 버그
        val fakeRepo = FakeUserRepository(user = User())
        val viewModel = viewModelOf(fakeRepo)
        val done = PrevQuest(questName = "시 한 편 읽기", doneDate = "2026.11.11 10:00:00")

        fakeRepo.user = User(prevQuests = listOf(done))

        assertEquals(listOf(done), viewModel.completedQuests.value)
    }

    @Test
    fun `불러오지 못하면 개발용 오류 문구 대신 안내 문구를 보여 준다`() {
        val viewModel = viewModelOf(FakeUserRepository(shouldFail = true, failureMessage = "User null"))
        assertEquals("정보를 불러오지 못했어요", viewModel.loadError.value)
    }

    @Test
    fun `앱이 모르는 종류의 동물은 목록에서 뺀다`() {
        val unknown = Pet(id = "z", animalId = "dragon", metAt = 9L)
        val viewModel = viewModelOf(FakeUserRepository(user = User(pets = petMap(chick, unknown))))

        assertEquals(listOf(chick), viewModel.friends.value.map { it.pet })
    }

    private val cap = OwnedAccessory(id = "c", accessoryId = "cap", boughtAt = 1L, petId = "b")
    private val crown = OwnedAccessory(id = "k", accessoryId = "crown", boughtAt = 2L, petId = "a")
    private val dressed = User(pets = petMap(chick, cat), accessories = listOf(cap, crown).associateBy { it.id })

    @Test
    fun `다른 친구가 쓰던 모자를 고르면 바로 옮겨 오고 쓰던 것은 벗는다`() {
        val users = FakeUserRepository(user = dressed)
        val viewModel = viewModelOf(users)

        viewModel.dress("a", mapOf(AccessorySlot.HAT to "c", AccessorySlot.GLASSES to null))

        assertEquals(mapOf("c" to "a", "k" to null), users.user!!.accessories.mapValues { it.value.petId })
        assertEquals(listOf(emptyList(), listOf("cap")), viewModel.friends.value.map { friend -> friend.outfit.map { it.id } })
    }

    @Test
    fun `차림을 저장하지 못하면 알리고 다시 시도하면 저장한다`() {
        val users = FakeUserRepository(user = dressed)
        val pets = FakePetRepository(users, failure = Exception("권한 없음"))
        val viewModel = CollectionViewModel(users, pets)
        viewModel.dress("b", mapOf(AccessorySlot.HAT to null))
        assertEquals("바꾼 차림을 저장하지 못했어요", viewModel.loadError.value)

        pets.failure = null
        viewModel.retry()

        assertNull(viewModel.loadError.value)
        assertNull(users.user!!.accessories.getValue("c").petId)
    }
}
