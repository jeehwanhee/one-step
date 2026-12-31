package com.jeepark.onestep.data.repository

import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.Pet
import com.jeepark.onestep.domain.rules.BuyResult
import com.jeepark.onestep.domain.rules.MeetResult

/**
 * 로그인한 사용자의 동물과 악세서리, 발자국을 바꾼다. 읽기는 [UserRepository.observeUser] 하나로 하고, 바꾼 내용도 그리로 돌아온다.
 * 퀘스트로 발자국을 받는 것은 완료 기록과 한 번에 저장해야 해서 [UserRepository.applyQuestCompletion]이 맡는다.
 *
 * [grantStarter]·[meet]·[setParkMembers]·[buyAccessory]는 서버의 최신 값을 확인하고 바꾸므로 인터넷이 필요하고, 없으면 [OfflineException]으로 실패한다.
 */
interface PetRepository {
    /** 동물이 하나도 없는 사용자에게 첫 동물 [pet]과 발자국을 준다. 이미 동물이 있으면 아무것도 바꾸지 않고 false. */
    suspend fun grantStarter(pet: Pet): Result<Boolean>

    /**
     * 발자국을 쓰고 [newcomer]를 만난다. 둘 중 하나만 저장되는 일은 없다.
     * 실패해서 다시 시도할 때는 같은 [Pet.id]를 넘겨야 발자국을 두 번 쓰지 않는다.
     */
    suspend fun meet(newcomer: Pet): Result<MeetResult>

    suspend fun rename(petId: String, name: String): Result<Unit>

    /** 사용자가 옮겨 놓은 자리를 저장한다. 오프라인이면 연결된 뒤에 끝나므로 기다리지 않는다. */
    suspend fun savePosition(petId: String, x: Float, y: Float): Result<Unit>

    /** [petIds]만 공원에 나오게 하고 나머지는 쉬게 한다. 공원 정원을 넘으면 실패한다. */
    suspend fun setParkMembers(petIds: Set<String>): Result<Unit>

    /**
     * 발자국 [price]개로 [item]을 산다. 실패해서 다시 시도할 때는 같은 [OwnedAccessory.id]를 넘겨야 발자국을 두 번 쓰지 않는다.
     * @param takenOff [item]을 바로 쓰느라 벗게 되는 악세서리들의 id.
     */
    suspend fun buyAccessory(item: OwnedAccessory, price: Int, takenOff: Set<String>): Result<BuyResult>

    /** 악세서리를 쓰는 친구를 바꾼다. [changes]는 악세서리 id → 쓰는 친구 id(벗으면 null). 오프라인이면 연결된 뒤에 끝나므로 기다리지 않는다. */
    suspend fun setWearers(changes: Map<String, String?>): Result<Unit>
}

/** 서버에 연결할 수 없어 저장하지 못했다. */
class OfflineException : Exception("인터넷에 연결되어 있지 않아요")
