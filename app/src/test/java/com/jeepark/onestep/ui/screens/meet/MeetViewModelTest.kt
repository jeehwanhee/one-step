package com.jeepark.onestep.ui.screens.meet

import com.jeepark.onestep.MainDispatcherRule
import com.jeepark.onestep.data.repository.FakePetRepository
import com.jeepark.onestep.data.repository.FakeUserRepository
import com.jeepark.onestep.data.repository.OfflineException
import com.jeepark.onestep.data.repository.PetRepository
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.rules.MeetResult
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.components.dialogs.SaveProblem
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MeetViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cat = Pet(id = "old", animalId = "cat", name = "치즈", metAt = 1L)

    private inner class Fixture(user: User, failure: Exception? = null, private val gate: CompletableDeferred<Unit>? = null) {
        val users = FakeUserRepository(user = user)
        val fake = FakePetRepository(users, failure)
        val attempts = mutableListOf<Pet>()
        private val pets = object : PetRepository by fake {
            override suspend fun meet(newcomer: Pet): Result<MeetResult> {
                attempts += newcomer
                gate?.await()
                return fake.meet(newcomer)
            }
        }
        val viewModel = MeetViewModel(users, pets, draw = { AnimalRegistry.get("cat")!! })
        val met: MeetStage.Met get() = viewModel.stage.value as MeetStage.Met
    }

    @Test
    fun `발자국 50개를 쓰고 만나면 종류 이름을 가진 친구가 저장된다`() {
        val f = Fixture(User(pawPrints = 65))
        f.viewModel.meet()
        assertEquals(MeetStage.Rustling, f.viewModel.stage.value) // 저장이 끝나도 덤불이 먼저 흔들린다

        f.viewModel.reveal()

        assertEquals("고양이", f.met.friend.name)
        assertEquals(1, f.met.ordinal)
        // 만날 때 성격과 좋아하는 자리도 정해져 저장된다
        assertEquals(f.met.friend.personality.id, f.met.friend.pet.personality)
        assertEquals(f.met.friend.favoriteSpot.id, f.met.friend.pet.favoriteSpot)
        assertEquals(15, f.viewModel.pawPrints.value)
        assertEquals(listOf(f.met.friend.pet), f.users.user!!.pets.values.toList())
    }

    @Test
    fun `이미 만난 종류면 몇 번째인지 센다`() {
        val f = Fixture(User(pawPrints = 50, pets = mapOf(cat.id to cat)))
        f.viewModel.meet()
        f.viewModel.reveal()
        assertEquals(2, f.met.ordinal)
    }

    @Test
    fun `발자국이 모자라면 아무 일도 일어나지 않는다`() {
        val f = Fixture(User(pawPrints = 49))
        f.viewModel.meet()
        assertEquals(MeetStage.Ready, f.viewModel.stage.value)
        assertTrue(f.attempts.isEmpty())
    }

    @Test
    fun `저장이 끝나기 전에 화면을 누르면 끝나는 대로 보여 주고 두 번 만나지 않는다`() {
        val gate = CompletableDeferred<Unit>()
        val f = Fixture(User(pawPrints = 100), gate = gate)
        f.viewModel.meet()
        f.viewModel.meet()
        f.viewModel.reveal()
        assertEquals(MeetStage.Rustling, f.viewModel.stage.value)

        gate.complete(Unit)

        assertTrue(f.viewModel.stage.value is MeetStage.Met)
        assertEquals(50, f.viewModel.pawPrints.value)
        assertEquals(1, f.attempts.size)
    }

    @Test
    fun `인터넷이 없으면 발자국을 쓰지 않고 안내하며 다시 시도하면 같은 친구를 만난다`() {
        val f = Fixture(User(pawPrints = 50), failure = OfflineException())
        f.viewModel.meet()
        assertEquals(SaveProblem.OFFLINE, f.viewModel.problem.value)
        assertEquals(MeetStage.Ready, f.viewModel.stage.value)
        assertEquals(50, f.viewModel.pawPrints.value)

        f.fake.failure = null
        f.viewModel.retry()
        f.viewModel.reveal()

        assertNull(f.viewModel.problem.value)
        assertEquals(1, f.attempts.map { it.id }.distinct().size)
        assertEquals(1, f.users.user!!.pets.size)
    }

    @Test
    fun `다른 까닭으로 실패하면 인터넷 탓으로 안내하지 않는다`() {
        val f = Fixture(User(pawPrints = 50), failure = Exception("권한 없음"))
        f.viewModel.meet()
        assertEquals(SaveProblem.FAILED, f.viewModel.problem.value)
        f.viewModel.dismissProblem()
        assertNull(f.viewModel.problem.value)
    }

    @Test
    fun `실패로 안내한 뒤 뒤늦게 저장되면 그 친구를 만난다`() {
        val f = Fixture(User(pawPrints = 50), failure = OfflineException())
        f.viewModel.meet()
        val late = f.attempts.single()

        f.users.user = User(pawPrints = 0, pets = mapOf(late.id to late))

        assertNull(f.viewModel.problem.value)
        assertEquals(late, f.met.friend.pet)
        assertEquals(1, f.met.ordinal)
    }

    @Test
    fun `지어 준 이름을 저장하고 비워 두면 종류 이름이 된다`() {
        fun nameAfter(input: String): String {
            val f = Fixture(User(pawPrints = 50))
            f.viewModel.meet()
            f.viewModel.reveal()
            f.viewModel.nameFriend(input)
            return f.users.user!!.pets.values.single().name
        }
        assertEquals("치즈", nameAfter(" 치즈 "))
        assertEquals("고양이", nameAfter("  "))
    }

    @Test
    fun `이름을 지어 주고 닫으면 처음으로 돌아가 다른 친구를 또 만날 수 있다`() {
        val f = Fixture(User(pawPrints = 100))
        f.viewModel.meet()
        f.viewModel.finish()
        assertEquals(MeetStage.Rustling, f.viewModel.stage.value) // 만나는 중에는 돌아가지 않는다

        f.viewModel.reveal()
        f.viewModel.finish()
        assertEquals(MeetStage.Ready, f.viewModel.stage.value)

        f.viewModel.meet()
        f.viewModel.reveal()
        assertEquals(2, f.met.ordinal)
        assertEquals(0, f.viewModel.pawPrints.value)
        assertEquals(2, f.users.user!!.pets.size)
    }

    @Test
    fun `공원이 가득 차 있으면 새 친구는 쉬고 있다고 알 수 있다`() {
        val full = (1..12).associate { "p$it" to cat.copy(id = "p$it") }
        val f = Fixture(User(pawPrints = 50, pets = full))
        f.viewModel.meet()
        f.viewModel.reveal()

        val friend = f.viewModel.nameFriend("호두")!!

        assertEquals("호두", friend.name)
        assertEquals(false, friend.pet.inPark)
    }
}
