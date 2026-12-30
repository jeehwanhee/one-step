package com.jeepark.onestep.ui.screens.main

import com.jeepark.onestep.MainDispatcherRule
import com.jeepark.onestep.data.repository.FakeActiveQuestStore
import com.jeepark.onestep.data.repository.FakeAuthRepository
import com.jeepark.onestep.data.repository.FakePetRepository
import com.jeepark.onestep.data.repository.FakeQuestRepository
import com.jeepark.onestep.data.repository.FakeSettingsRepository
import com.jeepark.onestep.data.repository.FakeUserRepository
import com.jeepark.onestep.domain.model.GiveUpReason
import com.jeepark.onestep.domain.model.IsolatedRecord
import com.jeepark.onestep.domain.model.Mood
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.model.Quest
import com.jeepark.onestep.domain.model.User
import com.jeepark.onestep.domain.model.assessmentState
import com.jeepark.onestep.domain.rules.DAILY_QUEST_LIMIT
import com.jeepark.onestep.domain.rules.QuestDate
import com.jeepark.onestep.domain.rules.needsAssessment
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val quest = Quest(
        index = 7,
        questName = "공원 벤치에 앉기",
        difficulty = 3,
        confirmQuestion = "무슨 냄새가 났나요?",
        questEXP = 15,
    )

    // 서울 기준 2026-09-28 10:00:05
    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-09-28T01:00:05Z"), ZoneId.of("Asia/Seoul"))

    private inner class Fixture(
        user: User?,
        failUserLoad: Boolean = false,
        activeQuest: Quest? = null,
        uid: String? = "uid-1",
        writeGate: CompletableDeferred<Unit>? = null,
        petFailure: Exception? = null,
    ) {
        val userRepo = FakeUserRepository(user = user, shouldFail = failUserLoad).also { it.writeGate = writeGate }
        val petRepo = FakePetRepository(userRepo, failure = petFailure)
        val questRepo = FakeQuestRepository()
        val store = FakeActiveQuestStore(activeQuest)
        val auth = FakeAuthRepository(uid = uid)
        val settings = FakeSettingsRepository(lastAccessMillis = 0L, lastCheckInMark = 7)
        val viewModel = MainViewModel(
            repo = userRepo,
            petRepository = petRepo,
            questRepository = questRepo,
            activeQuestStore = store,
            authRepository = auth,
            settingsRepository = settings,
            clock = fixedClock,
        )
    }

    private fun todayDate(): String = QuestDate.todayKey(fixedClock)

    // ===== 퀘스트 완료 =====

    @Test
    fun `퀘스트 완료에 성공하면 사용자 상태가 갱신되고 발자국을 받는다`() {
        val f = Fixture(User(tier = 0, progress = 0, questsSinceAssessment = 2))
        var success = false
        var error: String? = null

        f.viewModel.saveCompletedQuest(
            quest = quest,
            answer = "풀 냄새",
            onSuccess = { success = true },
            onError = { error = it },
        )

        val updated = f.viewModel.user.value!!
        assertEquals(1, updated.tier) // EXP 15 = tier 0 문턱
        assertEquals(15, updated.pawPrints)
        assertEquals(1, updated.prevQuests.size)
        assertEquals("풀 냄새", updated.prevQuests[0].confirmAnswer)
        assertEquals(3, updated.questsSinceAssessment)
        assertEquals(updated.questsSinceAssessment, f.userRepo.user!!.questsSinceAssessment) // 저장소와 화면 상태가 일치
        assertEquals(updated.prevQuests, f.userRepo.user!!.prevQuests)
        assertFalse(f.viewModel.isSavingQuest.value)
        assertTrue(success)
        assertNull(error)
    }

    @Test
    fun `퀘스트 완료 저장에 실패하면 onError만 호출되고 사용자와 진행 중 퀘스트는 유지된다`() {
        val f = Fixture(User(tier = 0, progress = 0))
        f.viewModel.startQuest(quest)
        val user = f.viewModel.user.value
        f.userRepo.shouldFail = true
        var success = false
        var error: String? = null

        f.viewModel.saveCompletedQuest(
            quest = quest,
            answer = "답",
            onSuccess = { success = true },
            onError = { error = it },
        )

        assertEquals("저장하지 못했어요. 다시 시도해주세요", error)
        assertFalse(success)
        assertFalse(f.viewModel.isSavingQuest.value)
        assertEquals(user, f.viewModel.user.value)
        assertEquals(quest, f.viewModel.activeQuest.value)
    }

    // ===== 퀘스트 포기 =====

    @Test
    fun `퀘스트 포기에 성공하면 결과 큐에 실패가 추가되고 포기 사유가 기록된다`() {
        val f = Fixture(User(questResultsQueue = listOf(1, 1)))
        var success = false

        f.viewModel.saveGiveUpQuest(quest, reason = GiveUpReason.BAD_SITUATION, onSuccess = { success = true }, onError = {})

        assertEquals(listOf(1, 1, 0), f.viewModel.user.value!!.questResultsQueue)
        assertTrue(success)
        assertEquals(listOf(7 to GiveUpReason.BAD_SITUATION), f.questRepo.giveUpRecords)
    }

    @Test
    fun `포기 기록에는 화면용 이름이 아닌 원래 문구를 저장한다`() {
        val f = Fixture(User())
        val shown = com.jeepark.onestep.domain.service.resolvePlaceholders(
            listOf(quest.copy(questName = "{공원} 벤치에 앉기")),
        ).single()

        f.viewModel.saveGiveUpQuest(shown, reason = GiveUpReason.BAD_SITUATION, onSuccess = {}, onError = {})

        assertEquals("{공원} 벤치에 앉기", f.userRepo.lastGiveUpEntry!!["questName"])
    }

    // ===== 퀘스트 조회 =====

    @Test
    fun `퀘스트 조회에 성공하면 목록이 채워지고 onReady가 호출되며 일일 카운트가 오른다`() {
        val f = Fixture(User())
        val fetched = listOf(quest, quest.copy(index = 8))
        f.questRepo.quests = fetched
        var ready: List<Quest>? = null

        f.viewModel.loadFilteredQuests(mood = Mood.NEUTRAL, onReady = { ready = it }, onError = {})

        assertEquals(fetched, f.viewModel.questList.value)
        assertEquals(fetched, ready)
        assertFalse(f.viewModel.isLoadingQuests.value)
        assertEquals(true, f.questRepo.lastUseGemini)
        assertEquals(5, f.questRepo.lastRatios!!.size)
        assertEquals(1, f.viewModel.user.value!!.dailyQuestCount)
    }

    @Test
    fun `일일 한도에 도달했으면 Gemini를 쓰지 않고 카운트도 올리지 않는다`() {
        val f = Fixture(User(dailyQuestDate = todayDate(), dailyQuestCount = DAILY_QUEST_LIMIT))
        f.questRepo.quests = listOf(quest)
        var ready = false

        f.viewModel.loadFilteredQuests(mood = Mood.NEUTRAL, onReady = { ready = true }, onError = {})

        assertEquals(false, f.questRepo.lastUseGemini)
        assertEquals(DAILY_QUEST_LIMIT, f.viewModel.user.value!!.dailyQuestCount)
        assertTrue(ready)
    }

    // ===== 첫 동물과 자리 =====

    private val surveyed = listOf(IsolatedRecord(score = 50, recordedAt = 1L))

    @Test
    fun `동물이 없는 사용자는 병아리와 발자국을 한 번 받고 환영 안내를 본다`() {
        val f = Fixture(User(isolatedHistory = surveyed))

        val user = f.viewModel.user.value!!
        val chick = user.pets.values.single()
        assertEquals("chick" to "병아리", chick.animalId to chick.name)
        assertEquals(fixedClock.millis(), chick.metAt)
        assertEquals(50, user.pawPrints)
        assertTrue(f.viewModel.isWelcoming.value)

        f.viewModel.finishWelcome()
        f.viewModel.loadUser()
        assertFalse(f.viewModel.isWelcoming.value)
        assertEquals(50, f.viewModel.user.value!!.pawPrints)
    }

    @Test
    fun `설문을 마치지 않은 사용자에게는 아직 첫 동물을 주지 않는다`() {
        assertTrue(Fixture(User()).viewModel.user.value!!.pets.isEmpty())
    }

    @Test
    fun `첫 동물을 주지 못하면 안내하고 다시 불러오면 준다`() {
        val f = Fixture(User(isolatedHistory = surveyed), petFailure = Exception("연결 안 됨"))
        assertNotNull(f.viewModel.loadError.value)
        assertFalse(f.viewModel.isWelcoming.value)

        f.petRepo.failure = null
        f.viewModel.loadUser()
        assertNull(f.viewModel.loadError.value)
        assertEquals(1, f.viewModel.user.value!!.pets.size)
    }

    @Test
    fun `옮겨 놓은 자리를 그 동물에 저장한다`() {
        val pets = listOf("a", "b").associateWith { Pet(id = it, animalId = "cat") }
        val f = Fixture(User(isolatedHistory = surveyed, pets = pets))

        f.viewModel.savePetPosition("b", 600f, 960f)

        val saved = f.viewModel.user.value!!.pets
        assertEquals(600.0 to 960.0, saved.getValue("b").let { it.x to it.y })
        assertNull(saved.getValue("a").x)
        assertFalse(f.viewModel.isWelcoming.value)
    }

    // ===== 재설문 =====

    private fun completeOnce(f: Fixture) = f.viewModel.saveCompletedQuest(
        quest = quest, answer = "답", onSuccess = {}, onError = {},
    )

    @Test
    fun `설문 후 아홉 번째 완료까지는 재설문이 필요 없고 열 번째 완료에서 필요해진다`() {
        val f = Fixture(User(isolatedHistory = surveyed, questsSinceAssessment = 8))

        completeOnce(f)
        assertFalse(needsAssessment(f.viewModel.user.value!!.assessmentState())) // 9번째

        completeOnce(f)
        assertTrue(needsAssessment(f.viewModel.user.value!!.assessmentState())) // 10번째
        assertTrue(needsAssessment(f.userRepo.user!!.assessmentState())) // 저장소 쪽 상태도 같은 판단
    }

    // ===== 서버 확인(Firestore 쓰기 응답)을 기다리는 것과 기다리지 않는 것 =====
    // 게이트를 열지 않으면 서버가 응답하지 않는 상황(오프라인·지연)이다. Firestore 쓰기는 서버가 확인해야 끝나지만,
    // 쓴 내용 자체는 확인 전에 사용자 구독으로 바로 돌아온다.

    @Test
    fun `서버 확인이 오지 않아도 사용자 로드는 끝나고 이 기기의 접속 기록은 갱신된다`() {
        val gate = CompletableDeferred<Unit>()
        val f = Fixture(User(uid = "uid-1", lastAccessDate = 0L), writeGate = gate)

        assertNotNull(f.viewModel.user.value)
        assertNull(f.viewModel.loadError.value)
        assertEquals(fixedClock.millis(), f.settings.lastAccessMillis)
    }

    @Test
    fun `일일 카운트의 서버 확인이 늦어도 퀘스트 목록과 카운트가 바로 반영된다`() {
        val gate = CompletableDeferred<Unit>()
        val f = Fixture(User(), writeGate = gate)
        f.questRepo.quests = listOf(quest)
        var ready: List<Quest>? = null

        f.viewModel.loadFilteredQuests(mood = Mood.NEUTRAL, onReady = { ready = it }, onError = {})

        assertEquals(listOf(quest), ready)
        assertFalse(f.viewModel.isLoadingQuests.value)
        assertEquals(1, f.viewModel.user.value!!.dailyQuestCount)
    }

    @Test
    fun `완료 기록은 바로 반영되고 저장 완료 처리는 서버 확인이 온 뒤에 한다`() {
        val gate = CompletableDeferred<Unit>()
        val f = Fixture(User(tier = 0), writeGate = gate)
        var success = false

        f.viewModel.saveCompletedQuest(
            quest = quest, answer = "답", onSuccess = { success = true }, onError = {},
        )

        assertEquals(1, f.viewModel.user.value!!.prevQuests.size)
        assertTrue(f.viewModel.isSavingQuest.value)
        assertFalse(success)

        gate.complete(Unit)

        assertFalse(f.viewModel.isSavingQuest.value)
        assertTrue(success)
    }
}
