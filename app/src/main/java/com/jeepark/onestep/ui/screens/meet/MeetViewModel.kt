package com.jeepark.onestep.ui.screens.meet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jeepark.onestep.data.repository.PetRepository
import com.jeepark.onestep.data.repository.UserRepository
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.rules.MeetResult
import com.jeepark.onestep.domain.rules.pawPrintsNeeded
import com.jeepark.onestep.domain.rules.petNameOrDefault
import com.jeepark.onestep.oneStepApp
import com.jeepark.onestep.ui.animal.Animal
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.newPet
import com.jeepark.onestep.ui.components.dialogs.SaveProblem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.Clock

sealed interface MeetStage {
    /** 발자국을 쓰고 만날지 고르는 중. */
    data object Ready : MeetStage
    /** 덤불이 흔들리는 중. 그동안 저장한다. */
    data object Rustling : MeetStage
    /** 만나서 이름을 짓는 중. [ordinal]은 같은 종류 가운데 몇 번째로 만났는지(1부터). */
    data class Met(val friend: Friend, val ordinal: Int) : MeetStage
}

class MeetViewModel(
    private val users: UserRepository,
    private val pets: PetRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val draw: () -> Animal = { AnimalRegistry.drawRandom() },
) : ViewModel() {

    private val _pawPrints = MutableStateFlow<Int?>(null)
    /** 지금 가진 발자국. 아직 모르면 null. */
    val pawPrints: StateFlow<Int?> = _pawPrints.asStateFlow()

    private val _stage = MutableStateFlow<MeetStage>(MeetStage.Ready)
    val stage: StateFlow<MeetStage> = _stage.asStateFlow()

    private val _problem = MutableStateFlow<SaveProblem?>(null)
    val problem: StateFlow<SaveProblem?> = _problem.asStateFlow()

    private var user: User? = null
    private var userJob: Job? = null

    /** 저장을 시도한 동물. 저장됐는지 모른 채 다시 시도할 때 발자국을 두 번 쓰지 않도록 같은 것을 다시 보낸다. */
    private var attempt: Pet? = null
    private var arrived: MeetStage.Met? = null
    private var isRevealRequested = false

    init {
        loadUser()
    }

    private fun loadUser() {
        userJob?.cancel()
        userJob = viewModelScope.launch {
            users.observeUser()
                .catch { e ->
                    android.util.Log.e("MeetViewModel", "사용자 정보 로드 실패", e)
                    _problem.value = SaveProblem.FAILED
                }
                .collect { latest ->
                    user = latest
                    _pawPrints.value = latest.pawPrints
                    showLateArrival(latest)
                }
        }
    }

    /** 실패로 안내한 뒤에 저장이 끝났으면, 이름을 지어 줄 수 있게 이제라도 만난다. */
    private fun showLateArrival(latest: User) {
        if (_stage.value != MeetStage.Ready) return
        val saved = attempt?.let { latest.pets[it.id] } ?: return
        _problem.value = null
        isRevealRequested = true
        arrive(saved)
    }

    /** 발자국을 쓰고 새 친구를 만난다. */
    fun meet() {
        if (_stage.value != MeetStage.Ready) return
        val current = user ?: return
        if (attempt == null && pawPrintsNeeded(current.pawPrints) > 0) return

        val newcomer = attempt ?: newPet(draw(), clock.millis())
        attempt = newcomer
        arrived = null
        isRevealRequested = false
        _problem.value = null
        _stage.value = MeetStage.Rustling
        viewModelScope.launch {
            pets.meet(newcomer).fold(
                onSuccess = { result ->
                    when (result) {
                        is MeetResult.Met -> arrive(result.pet)
                        is MeetResult.AlreadyMet -> arrive(result.pet)
                        MeetResult.NotEnoughPawPrints -> {
                            attempt = null
                            _stage.value = MeetStage.Ready
                        }
                    }
                },
                onFailure = { e ->
                    android.util.Log.w("MeetViewModel", "새 친구 만나기 실패", e)
                    _stage.value = MeetStage.Ready
                    _problem.value = SaveProblem.of(e)
                },
            )
        }
    }

    private fun arrive(pet: Pet) {
        val animal = checkNotNull(AnimalRegistry.get(pet.animalId))
        val sameKind = user?.pets.orEmpty().values.count { it.animalId == pet.animalId && it.id != pet.id }
        arrived = MeetStage.Met(Friend(pet, animal), ordinal = sameKind + 1)
        if (isRevealRequested) reveal()
    }

    /** 덤불에서 나온 동물을 보여 준다. 아직 저장 중이면 끝나는 대로 보여 준다. */
    fun reveal() {
        isRevealRequested = true
        val met = arrived ?: return
        attempt = null
        arrived = null
        _stage.value = met
    }

    fun retry() {
        _problem.value = null
        if (user == null) loadUser() else meet()
    }

    fun dismissProblem() {
        _problem.value = null
    }

    /**
     * 만난 친구의 이름을 저장한다. 비워 두면 종류 이름이 된다. 화면은 저장이 끝나기를 기다리지 않고 닫아도 된다.
     * @return 새 이름을 가진 친구. 만난 친구가 없으면 null.
     */
    fun nameFriend(input: String): Friend? {
        val friend = (_stage.value as? MeetStage.Met)?.friend ?: return null
        val name = petNameOrDefault(input, default = friend.animal.name)
        if (name == friend.name) return friend
        viewModelScope.launch {
            pets.rename(friend.id, name)
                .onFailure { android.util.Log.w("MeetViewModel", "이름 저장 실패", it) }
        }
        return friend.copy(pet = friend.pet.copy(name = name))
    }

    /** 이름까지 지어 주고 화면을 닫는다. 다음 친구를 또 만날 수 있게 처음으로 돌아간다. */
    fun finish() {
        if (_stage.value is MeetStage.Met) _stage.value = MeetStage.Ready
    }

    companion object {
        /** 앱 컨테이너의 실제 구현체를 연결한 ViewModel 팩토리. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = oneStepApp().container
                MeetViewModel(users = container.userRepository, pets = container.petRepository)
            }
        }
    }
}
