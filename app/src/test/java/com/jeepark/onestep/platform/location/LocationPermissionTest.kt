package com.jeepark.onestep.platform.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 정밀 위치(ACCESS_FINE_LOCATION)를 쓰지 않는다.
 * 날씨(5km 격자)와 근처 공원 찾기에는 대략적인 위치로 충분하고,
 * 정밀 위치를 쓰면 Google Play에 별도 선언이 필요하다 (2027-01 의무화).
 */
class LocationPermissionTest {

    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test
    fun `매니페스트는 정밀 위치 권한을 요청하지 않는다`() {
        assertFalse(manifest.contains("android.permission.ACCESS_FINE_LOCATION"))
    }

    @Test
    fun `매니페스트는 대략적인 위치 권한만 요청한다`() {
        assertTrue(manifest.contains("android.permission.ACCESS_COARSE_LOCATION"))
    }

    @Test
    fun `앱이 요청하고 확인하는 위치 권한은 대략적인 위치다`() {
        assertEquals("android.permission.ACCESS_COARSE_LOCATION", LOCATION_PERMISSION)
    }
}
