package com.jeepark.onestep.ui.screens.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jeepark.onestep.data.repository.PetRepository
import com.jeepark.onestep.data.repository.UserRepository
import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.rules.BuyResult
import com.jeepark.onestep.oneStepApp
import com.jeepark.onestep.ui.animal.Accessory
import com.jeepark.onestep.ui.animal.AccessoryRegistry
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.Wearable
import com.jeepark.onestep.ui.animal.dressChanges
import com.jeepark.onestep.ui.animal.friends
import com.jeepark.onestep.ui.animal.newOwnedAccessory
import com.jeepark.onestep.ui.animal.wardrobe
import com.jeepark.onestep.ui.components.dialogs.SaveProblem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.Clock

/** 가게에 필요한 사용자 정보. */
data class ShopState(val pawPrints: Int, val friends: List<Friend>, val wardrobe: List<Wearable>) {
    /** [accessory]를 몇 개 갖고 있는지. */
    fun countOf(accessory: Accessory): Int = wardrobe.count { it.accessory.id == accessory.id }
}

class ShopViewModel(
    private val users: UserRepository,
    private val pets: PetRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val _state = MutableStateFlow<ShopState?>(null)
    /** 아직 불러오지 못했으면 null. */
    val state: StateFlow<ShopState?> = _state.asStateFlow()

    private val _isBuying = MutableStateFlow(false)
    val isBuying: StateFlow<Boolean> = _isBuying.asStateFlow()

    private val _bought = MutableStateFlow<Accessory?>(null)
    /** 방금 산 것. 화면이 알리고 나면 [onBoughtShown]을 부른다. */
    val bought: StateFlow<Accessory?> = _bought.asStateFlow()

    private val _problem = MutableStateFlow<SaveProblem?>(null)
    val problem: StateFlow<SaveProblem?> = _problem.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private var userJob: Job? = null

    /** 사려고 한 것. 저장됐는지 모른 채 다시 시도할 때 발자국을 두 번 쓰지 않도록 같은 것을 다시 보낸다. */
    private var attempt: OwnedAccessory? = null

    init {
        loadUser()
    }

    fun loadUser() {
        _loadError.value = null
        userJob?.cancel()
        userJob = viewModelScope.launch {
            users.observeUser()
                .catch { e ->
                    android.util.Log.e("ShopViewModel", "사용자 정보 로드 실패", e)
                    _loadError.value = "정보를 불러오지 못했어요"
                }
                .collect { user ->
                    _state.value = ShopState(user.pawPrints, user.friends(), user.wardrobe())
                    showLatePurchase(user)
                }
        }
    }

    /** 실패로 안내한 뒤에 저장이 끝났으면, 다시 사지 않도록 이제라도 샀다고 알린다. */
    private fun showLatePurchase(user: User) {
        if (_isBuying.value) return
        val saved = attempt?.takeIf { it.id in user.accessories } ?: return
        finish(saved)
    }

    /** 발자국을 쓰고 [accessory]를 산다. [petId]가 바로 쓴다. */
    fun buy(accessory: Accessory, petId: String) {
        val current = _state.value ?: return
        if (_isBuying.value) return
        val item = attempt?.takeIf { it.accessoryId == accessory.id }?.copy(petId = petId)
            ?: newOwnedAccessory(accessory, clock.millis(), petId)
        attempt = item
        _problem.value = null
        _isBuying.value = true
        val takenOff = current.wardrobe.dressChanges(petId, accessory.slot, chosenId = item.id).keys - item.id
        viewModelScope.launch {
            val result = pets.buyAccessory(item, accessory.price, takenOff)
            _isBuying.value = false
            result.fold(
                onSuccess = { if (it == BuyResult.NOT_ENOUGH_PAW_PRINTS) attempt = null else finish(item) },
                onFailure = { e ->
                    android.util.Log.w("ShopViewModel", "악세서리 사기 실패", e)
                    _problem.value = SaveProblem.of(e)
                },
            )
        }
    }

    private fun finish(item: OwnedAccessory) {
        attempt = null
        _problem.value = null
        _bought.value = AccessoryRegistry.get(item.accessoryId)
    }

    fun onBoughtShown() {
        _bought.value = null
    }

    fun dismissProblem() {
        _problem.value = null
    }

    companion object {
        /** 앱 컨테이너의 실제 구현체를 연결한 ViewModel 팩토리. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = oneStepApp().container
                ShopViewModel(users = container.userRepository, pets = container.petRepository)
            }
        }
    }
}
