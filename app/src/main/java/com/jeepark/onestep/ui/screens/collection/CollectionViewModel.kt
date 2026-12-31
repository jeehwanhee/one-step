package com.jeepark.onestep.ui.screens.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jeepark.onestep.data.repository.PetRepository
import com.jeepark.onestep.data.repository.UserRepository
import com.jeepark.onestep.domain.model.PrevQuest
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.oneStepApp
import com.jeepark.onestep.ui.animal.AccessorySlot
import com.jeepark.onestep.ui.animal.AnimalRegistry
import com.jeepark.onestep.ui.animal.Friend
import com.jeepark.onestep.ui.animal.Wearable
import com.jeepark.onestep.ui.animal.dressChanges
import com.jeepark.onestep.ui.animal.friends
import com.jeepark.onestep.ui.animal.wardrobe
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class CollectionViewModel(
    private val repo: UserRepository,
    private val pets: PetRepository,
) : ViewModel() {

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _completedQuests = MutableStateFlow<List<PrevQuest>>(emptyList())
    val completedQuests: StateFlow<List<PrevQuest>> = _completedQuests.asStateFlow()

    /** 만난 순서대로. */
    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    val friends: StateFlow<List<Friend>> = _friends.asStateFlow()

    private val _wardrobe = MutableStateFlow<List<Wearable>>(emptyList())
    /** 산 순서대로. */
    val wardrobe: StateFlow<List<Wearable>> = _wardrobe.asStateFlow()

    private val _guide = MutableStateFlow<List<GuideEntry>>(emptyList())
    /** 도감. 못 만난 동물도 들어 있다. */
    val guide: StateFlow<List<GuideEntry>> = _guide.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private var userJob: Job? = null

    /** 저장하지 못한 차림. 다시 시도할 때 쓴다. */
    private var unsavedChanges: Map<String, String?> = emptyMap()

    init {
        loadUser()
    }

    /** 사용자 문서 구독을 (다시) 시작한다. 탭을 오가도 이 ViewModel이 남아 있으므로 한 번 읽기로는 갱신이 안 된다. */
    fun loadUser() {
        _loadError.value = null
        userJob?.cancel()
        userJob = viewModelScope.launch {
            repo.observeUser()
                .catch { e ->
                    android.util.Log.e("CollectionVM", "사용자 정보 로드 실패", e)
                    _loadError.value = "정보를 불러오지 못했어요"
                }
                .collect { user ->
                    _user.value = user
                    _completedQuests.value = user.prevQuests.sortedByDescending { it.doneDate }
                    val friends = user.friends()
                    _friends.value = friends
                    _wardrobe.value = user.wardrobe()
                    _guide.value = animalGuide(friends, AnimalRegistry.all)
                }
        }
    }

    /**
     * [petId]가 [chosen]대로 쓰게 한다. 다른 친구가 쓰던 것은 이쪽으로 옮겨 온다.
     * @param chosen 쓰는 곳 → 악세서리 id(안 쓰면 null). 적지 않은 곳은 그대로 둔다.
     */
    fun dress(petId: String, chosen: Map<AccessorySlot, String?>) {
        val current = _wardrobe.value
        val changes = chosen.flatMap { (slot, id) -> current.dressChanges(petId, slot, id).toList() }.toMap()
        if (changes.isNotEmpty()) save(changes)
    }

    /** 알린 문제를 다시 해 본다: 저장하지 못한 차림이 있으면 다시 저장하고, 없으면 다시 불러온다. */
    fun retry() {
        val changes = unsavedChanges
        if (changes.isEmpty()) return loadUser()
        _loadError.value = null
        save(changes)
    }

    private fun save(changes: Map<String, String?>) {
        unsavedChanges = emptyMap()
        viewModelScope.launch {
            pets.setWearers(changes).onFailure { e ->
                unsavedChanges = changes
                android.util.Log.w("CollectionVM", "악세서리 저장 실패", e)
                _loadError.value = "바꾼 차림을 저장하지 못했어요"
            }
        }
    }

    companion object {
        /** 앱 컨테이너의 실제 구현체를 연결한 ViewModel 팩토리. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = oneStepApp().container
                CollectionViewModel(container.userRepository, container.petRepository)
            }
        }
    }
}
