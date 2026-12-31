package com.jeepark.onestep.domain.rules

import com.jeepark.onestep.domain.model.OwnedAccessory
import com.jeepark.onestep.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Test

class AccessoryRulesTest {

    private val cap = OwnedAccessory(id = "new", accessoryId = "cap")

    @Test
    fun `발자국이 딱 맞으면 살 수 있고 하나라도 모자라면 못 산다`() {
        assertEquals(BuyResult.BOUGHT, purchase(User(pawPrints = 30), cap, price = 30))
        assertEquals(BuyResult.NOT_ENOUGH_PAW_PRINTS, purchase(User(pawPrints = 29), cap, price = 30))
    }

    @Test
    fun `이미 저장된 요청을 다시 보내면 또 사지 않는다`() {
        val user = User(pawPrints = 100, accessories = mapOf(cap.id to cap))
        assertEquals(BuyResult.ALREADY_BOUGHT, purchase(user, cap, price = 30))
    }

    @Test
    fun `같은 종류를 여러 개 살 수 있다`() {
        val user = User(pawPrints = 30, accessories = mapOf("old" to cap.copy(id = "old")))
        assertEquals(BuyResult.BOUGHT, purchase(user, cap, price = 30))
    }
}
