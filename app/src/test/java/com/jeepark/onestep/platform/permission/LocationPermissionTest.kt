package com.jeepark.onestep.platform.permission

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

/** 앱은 사용자 위치를 쓰지 않는다. 위치 권한이 실수로 다시 들어오는 것을 막는다. */
class LocationPermissionTest {

    @Test
    fun `매니페스트는 위치 권한을 요청하지 않는다`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()

        assertFalse(Regex("ACCESS_\\w*LOCATION").containsMatchIn(manifest))
    }
}
