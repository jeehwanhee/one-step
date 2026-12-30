package com.jeepark.onestep.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnconfirmedAbsenceTest {

    @Test
    fun `서버가 확인하기 전에 문서가 없다고 나온 것은 넘긴다`() {
        assertTrue(isUnconfirmedAbsence(exists = false, isFromCache = true, hasPendingWrites = false))
        assertTrue(isUnconfirmedAbsence(exists = false, isFromCache = false, hasPendingWrites = true))
    }

    @Test
    fun `서버가 없다고 확인했거나 문서가 있으면 넘기지 않는다`() {
        assertFalse(isUnconfirmedAbsence(exists = false, isFromCache = false, hasPendingWrites = false))
        assertFalse(isUnconfirmedAbsence(exists = true, isFromCache = true, hasPendingWrites = true))
    }
}
