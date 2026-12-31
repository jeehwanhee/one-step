package com.jeepark.onestep.domain.rules

import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.User

// 악세서리를 사는 규칙 (순수 함수, Firebase/Android 의존 없음).

enum class BuyResult {
    /** 샀다. 발자국을 쓰고 악세서리를 저장한다. */
    BOUGHT,

    /** 같은 요청이 이미 저장돼 있다(응답을 못 받아 다시 시도한 경우). 발자국을 또 쓰지 않는다. */
    ALREADY_BOUGHT,

    NOT_ENOUGH_PAW_PRINTS,
}

/** [item]을 발자국 [price]개로 산 결과. */
fun purchase(user: User, item: OwnedAccessory, price: Int): BuyResult = when {
    item.id in user.accessories -> BuyResult.ALREADY_BOUGHT
    user.pawPrints < price -> BuyResult.NOT_ENOUGH_PAW_PRINTS
    else -> BuyResult.BOUGHT
}
