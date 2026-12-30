package com.jeepark.onestep.ui.screens.members

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jeepark.onestep.data.repository.PetRepository
import com.jeepark.onestep.data.repository.UserRepository
import com.jeepark.onestep.domain.rules.PARK_CAPACITY
import com.jeepark.onestep.oneStepApp
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.friends
import com.jeepark.onestep.ui.components.dialogs.SaveProblem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 함께 지낼 친구를 고르는 화면의 상태.
 *
 * @param chosenIds 함께 있을 친구들. 저장하기 전까지는 이 화면에서만 바뀐다.
 * @param isFullNotice 자리가 다 찼는데 쉬는 친구를 눌러서 안내하는 중인지.
 */
data class MembersState(
    val friends: List<Friend> = emptyList(),
    val chosenIds: Set<String> = emptySet(),
    val isFullNotice: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val problem: SaveProblem? = null,
) {
    /** 아무도 없으면 화면이 텅 비므로 한 마리는 있어야 한다. */
    val canSave: Boolean get() = !isSaving && chosenIds.isNotEmpty()
}

class MembersViewModel(
    private val users: UserRepository,
    private val pets: PetRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MembersState())
    val state: StateFlow<MembersState> = _state.asStateFlow()

    private var userJob: Job? = null

    init {
        loadFriends()
    }

    private fun loadFriends() {
        userJob?.cancel()
        userJob = viewModelScope.launch {
            users.observeUser()
                .catch { e ->
                    android.util.Log.e("MembersViewModel", "사용자 정보 로드 실패", e)
                    _state.update { it.copy(problem = SaveProblem.FAILED) }
                }
                .collect { user -> show(user.friends()) }
        }
    }

    private fun show(friends: List<Friend>) = _state.update { state ->
        // 고르는 도중에 사용자 문서가 바뀌어도(동물 자리 저장 등) 고르던 것을 되돌리지 않는다
        val chosen = if (state.friends.isEmpty()) friends.filter { it.pet.inPark }.map { it.id }.toSet() else state.chosenIds
        state.copy(friends = friends, chosenIds = chosen)
    }

    /** 함께 있던 친구는 쉬게 하고, 쉬던 친구는 자리가 있으면 데려온다. */
    fun toggle(petId: String) = _state.update { state ->
        when {
            state.isSaving -> state
            petId in state.chosenIds -> state.copy(chosenIds = state.chosenIds - petId, isFullNotice = false)
            state.chosenIds.size >= PARK_CAPACITY -> state.copy(isFullNotice = true)
            else -> state.copy(chosenIds = state.chosenIds + petId, isFullNotice = false)
        }
    }

    fun save() {
        val current = _state.value
        if (!current.canSave) return
        if (current.friends.all { it.pet.inPark == (it.id in current.chosenIds) }) {
            _state.update { it.copy(isSaved = true) }
            return
        }
        _state.update { it.copy(isSaving = true, problem = null) }
        viewModelScope.launch {
            pets.setParkMembers(current.chosenIds).fold(
                onSuccess = { _state.update { it.copy(isSaving = false, isSaved = true) } },
                onFailure = { e ->
                    android.util.Log.w("MembersViewModel", "함께 지낼 친구 저장 실패", e)
                    _state.update { it.copy(isSaving = false, problem = SaveProblem.of(e)) }
                },
            )
        }
    }

    /** 친구들을 못 불러왔으면 다시 불러오고, 아니면 다시 저장한다. */
    fun retry() {
        dismissProblem()
        if (_state.value.friends.isEmpty()) loadFriends() else save()
    }

    fun dismissProblem() = _state.update { it.copy(problem = null) }

    companion object {
        /** 앱 컨테이너의 실제 구현체를 연결한 ViewModel 팩토리. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = oneStepApp().container
                MembersViewModel(users = container.userRepository, pets = container.petRepository)
            }
        }
    }
}
