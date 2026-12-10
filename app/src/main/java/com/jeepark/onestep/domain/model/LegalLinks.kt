package com.jeepark.onestep.domain.model

/** 약관·정책 웹 페이지 (one-step-landing 저장소에서 관리). */
object LegalLinks {
    private const val BASE = "https://onestep.jeehwanhee.com"

    const val TERMS = "$BASE/terms"
    const val PRIVACY = "$BASE/privacy"

    /** 이용약관·개인정보 처리방침·계정 삭제 방법 모음 */
    const val ALL = "$BASE/legal"
}
