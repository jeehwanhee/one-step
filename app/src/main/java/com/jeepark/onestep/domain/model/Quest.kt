package com.jeepark.onestep.domain.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

// `quests` 문서에는 앱이 쓰기만 하는 통계용 필드 giveUpReasons가 있다([QuestFields.GIVE_UP_REASONS]).
// 읽을 필요가 없어 모델에 두지 않고, @IgnoreExtraProperties로 모델에 없는 필드는 조용히 넘어간다.
@IgnoreExtraProperties
data class Quest(
    val index: Int = 0,
    /** 화면에 보여줄 이름. 자리표시자를 "근처 공원" 같은 일반 이름으로 바꾼 뒤의 값일 수 있다. */
    val questName: String = "",
    val difficulty: Int = 1,
    val confirmQuestion: String = "",
    val questEXP: Int = 0,
    /**
     * 자리표시자를 바꾸기 전의 원래 문구("{공원}에서 산책하기"). 자리표시자를 바꾼 적이 없으면 빈 문자열.
     * 이전 버전이 저장한 진행 중 퀘스트에는 [questName]에 실제 장소 이름이 들어 있을 수 있으므로, 서버에 저장할 때는 [storedName]을 쓴다.
     */
    val templateName: String = "",
    val templateQuestion: String = "",
) {
    /** 서버에 저장할 이름: 자리표시자를 바꾸기 전의 원래 문구. */
    @get:Exclude
    val storedName: String get() = templateName.ifEmpty { questName }

    /** 서버에 저장할 확인 질문: 자리표시자를 바꾸기 전의 원래 문구. */
    @get:Exclude
    val storedQuestion: String get() = templateQuestion.ifEmpty { confirmQuestion }
}

@IgnoreExtraProperties
data class PrevQuest(
    val questName: String = "",
    val questEXP: Int = 0,
    val difficulty: Int = 1,
    val confirmQuestion: String = "",
    val confirmAnswer: String = "",
    val doneDate: String = "",
)
