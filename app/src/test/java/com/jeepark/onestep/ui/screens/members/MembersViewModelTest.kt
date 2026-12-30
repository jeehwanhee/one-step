package com.jeepark.onestep.ui.screens.members

import com.jeepark.onestep.MainDispatcherRule
import com.jeepark.onestep.data.repository.FakePetRepository
import com.jeepark.onestep.data.repository.FakeUserRepository
import com.jeepark.onestep.data.repository.OfflineException
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.ui.components.dialogs.SaveProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MembersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** 만난 순서대로 p1, p2, … 앞의 [inPark]마리만 함께 있다. */
    private inner class Fixture(count: Int, inPark: Int) {
        val users = FakeUserRepository(
            user = User(pets = (1..count).associate { "p$it" to Pet("p$it", "cat", "치즈$it", metAt = it.toLong(), inPark = it <= inPark) })
        )
        val pets = FakePetRepository(users)
        val viewModel = MembersViewModel(users, pets)
        val state: MembersState get() = viewModel.state.value
        fun savedInPark() = users.user!!.pets.values.filter { it.inPark }.map { it.id }.toSet()
    }

    @Test
    fun `지금 함께 있는 친구들이 골라진 채로 시작한다`() {
        val f = Fixture(count = 3, inPark = 2)
        assertEquals(setOf("p1", "p2"), f.state.chosenIds)
    }

    @Test
    fun `눌러도 늘어선 순서는 그대로이고 저장해야 반영된다`() {
        val f = Fixture(count = 3, inPark = 2)
        f.viewModel.toggle("p1")
        f.viewModel.toggle("p3")
        assertEquals(listOf("p1", "p2", "p3"), f.state.friends.map { it.id })
        assertEquals(setOf("p1", "p2"), f.savedInPark())

        f.viewModel.save()

        assertEquals(setOf("p2", "p3"), f.savedInPark())
        assertTrue(f.state.isSaved)
    }

    @Test
    fun `자리가 다 차면 더 데려오지 못하고 한 마리를 쉬게 하면 데려올 수 있다`() {
        val f = Fixture(count = 13, inPark = 12)
        f.viewModel.toggle("p13")
        assertTrue(f.state.isFullNotice)
        assertEquals(12, f.state.chosenIds.size)

        f.viewModel.toggle("p1")
        assertFalse(f.state.isFullNotice)
        f.viewModel.toggle("p13")
        assertTrue("p13" in f.state.chosenIds)
    }

    @Test
    fun `한 마리도 남기지 않으면 저장할 수 없다`() {
        val f = Fixture(count = 1, inPark = 1)
        f.viewModel.toggle("p1")
        f.viewModel.save()
        assertFalse(f.state.canSave)
        assertFalse(f.state.isSaved)
        assertEquals(setOf("p1"), f.savedInPark())
    }

    @Test
    fun `인터넷이 없으면 알리고 고른 것은 그대로 남아 다시 저장할 수 있다`() {
        val f = Fixture(count = 2, inPark = 1)
        f.pets.failure = OfflineException()
        f.viewModel.toggle("p2")
        f.viewModel.save()
        assertEquals(SaveProblem.OFFLINE, f.state.problem)
        assertEquals(setOf("p1", "p2"), f.state.chosenIds)

        f.pets.failure = null
        f.viewModel.retry()
        assertNull(f.state.problem)
        assertEquals(setOf("p1", "p2"), f.savedInPark())
    }

    @Test
    fun `친구들을 불러오지 못했으면 다시 시도할 때 다시 불러온다`() {
        val users = FakeUserRepository(user = User(pets = mapOf("a" to Pet("a", "cat"))), shouldFail = true)
        val viewModel = MembersViewModel(users, FakePetRepository(users))
        assertEquals(SaveProblem.FAILED, viewModel.state.value.problem)

        users.shouldFail = false
        viewModel.retry()

        assertNull(viewModel.state.value.problem)
        assertEquals(listOf("a"), viewModel.state.value.friends.map { it.id })
    }

    @Test
    fun `바꾼 것이 없으면 인터넷이 없어도 그냥 닫힌다`() {
        val f = Fixture(count = 2, inPark = 1)
        f.pets.failure = OfflineException()
        f.viewModel.save()
        assertTrue(f.state.isSaved)
        assertNull(f.state.problem)
    }

    @Test
    fun `고르는 도중에 다른 정보가 바뀌어도 고르던 것이 남는다`() {
        val f = Fixture(count = 2, inPark = 1)
        f.viewModel.toggle("p2")
        f.users.user = f.users.user!!.copy(pawPrints = 7)
        assertEquals(setOf("p1", "p2"), f.state.chosenIds)
    }
}
