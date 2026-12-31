package com.jeepark.onestep.ui.screens.shop

import com.jeepark.onestep.MainDispatcherRule
import com.jeepark.onestep.data.repository.FakePetRepository
import com.jeepark.onestep.data.repository.FakeUserRepository
import com.jeepark.onestep.data.repository.OfflineException
import com.jeepark.onestep.data.repository.PetRepository
import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.rules.BuyResult
import com.jeepark.onestep.ui.animal.AccessoryRegistry
import com.jeepark.onestep.ui.components.dialogs.SaveProblem
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ShopViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cap = checkNotNull(AccessoryRegistry.get("cap"))
    private val crown = checkNotNull(AccessoryRegistry.get("crown"))
    private val pets = listOf("cat", "bear").associateWith { Pet(id = it, animalId = it, name = it) }

    private inner class Fixture(user: User, failure: Exception? = null, private val gate: CompletableDeferred<Unit>? = null) {
        val users = FakeUserRepository(user = user)
        val fake = FakePetRepository(users, failure)
        val attempts = mutableListOf<OwnedAccessory>()
        val viewModel = ShopViewModel(users, object : PetRepository by fake {
            override suspend fun buyAccessory(item: OwnedAccessory, price: Int, takenOff: Set<String>): Result<BuyResult> {
                attempts += item
                gate?.await()
                return fake.buyAccessory(item, price, takenOff)
            }
        })
        val owned get() = users.user!!.accessories.values.sortedBy { it.accessoryId }.map { it.accessoryId to it.petId }
    }

    @Test
    fun `사면 발자국을 쓰고 씌워 본 친구가 바로 쓰며 쓰던 모자는 벗는다`() {
        val old = OwnedAccessory(id = "old", accessoryId = "crown", petId = "cat")
        val f = Fixture(User(pawPrints = 35, pets = pets, accessories = mapOf("old" to old)))

        f.viewModel.buy(cap, "cat")

        assertEquals(listOf("cap" to "cat", "crown" to null), f.owned)
        assertEquals(5, f.viewModel.state.value!!.pawPrints)
        assertEquals(1, f.viewModel.state.value!!.countOf(cap))
        assertEquals(cap, f.viewModel.bought.value)
        f.viewModel.onBoughtShown()
        assertNull(f.viewModel.bought.value)
    }

    @Test
    fun `같은 것을 여러 개 살 수 있다`() {
        val f = Fixture(User(pawPrints = 60, pets = pets))
        f.viewModel.buy(cap, "cat")
        f.viewModel.buy(cap, "bear")
        assertEquals(setOf("cat", "bear"), f.owned.map { it.second }.toSet())
        assertEquals(2, f.viewModel.state.value!!.countOf(cap))
        assertEquals(0, f.viewModel.state.value!!.pawPrints)
    }

    @Test
    fun `저장이 끝나기 전에 또 눌러도 한 번만 산다`() {
        val gate = CompletableDeferred<Unit>()
        val f = Fixture(User(pawPrints = 100, pets = pets), gate = gate)
        f.viewModel.buy(cap, "cat")
        f.viewModel.buy(cap, "cat")
        gate.complete(Unit)
        assertEquals(1, f.attempts.size)
        assertEquals(70, f.viewModel.state.value!!.pawPrints)
    }

    @Test
    fun `발자국이 모자라면 사지 않는다`() {
        val f = Fixture(User(pawPrints = 59, pets = pets))
        f.viewModel.buy(crown, "cat")
        assertEquals(emptyList<Pair<String, String?>>(), f.owned)
        assertNull(f.viewModel.bought.value)
    }

    @Test
    fun `인터넷이 없으면 안내하고 다시 시도할 때 같은 요청을 보낸다`() {
        val f = Fixture(User(pawPrints = 30, pets = pets), failure = OfflineException())
        f.viewModel.buy(cap, "cat")
        assertEquals(SaveProblem.OFFLINE, f.viewModel.problem.value)
        assertEquals(30, f.viewModel.state.value!!.pawPrints)

        f.fake.failure = null
        f.viewModel.buy(cap, "bear")

        assertNull(f.viewModel.problem.value)
        assertEquals(1, f.attempts.map { it.id }.distinct().size)
        assertEquals(listOf("cap" to "bear"), f.owned)
    }

    @Test
    fun `실패로 안내한 뒤 뒤늦게 저장되면 샀다고 알리고 다음에는 새로 산다`() {
        val f = Fixture(User(pawPrints = 60, pets = pets), failure = OfflineException())
        f.viewModel.buy(cap, "cat")
        val late = f.attempts.single()

        f.users.user = User(pawPrints = 30, pets = pets, accessories = mapOf(late.id to late))
        assertNull(f.viewModel.problem.value)
        assertEquals(cap, f.viewModel.bought.value)

        f.fake.failure = null
        f.viewModel.buy(cap, "bear")
        assertEquals(2, f.viewModel.state.value!!.countOf(cap))
    }
}
