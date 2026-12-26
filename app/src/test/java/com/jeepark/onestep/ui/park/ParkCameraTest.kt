package com.jeepark.onestep.ui.park

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkCameraTest {

    private val viewport = ParkViewport(396f, 605f)

    @Test
    fun `카메라는 지도 밖을 비추지 않는다`() {
        assertEquals(MapPoint(0f, 0f), clampCamera(MapPoint(-50f, -10f), viewport))
        assertEquals(MapPoint(804f, 1395f), clampCamera(MapPoint(5000f, 5000f), viewport))
    }

    @Test
    fun `고른 지점이 화면 가운데에 온다`() {
        assertEquals(MapPoint(402f, 697.5f), cameraCenteredOn(MapPoint(600f, 1000f), viewport))
    }

    @Test
    fun `화면 가장자리로 끌 때만 맵이 따라 움직인다`() {
        assertEquals(MapPoint(0f, 0f), edgeScrollVelocity(MapPoint(200f, 300f), viewport))
        assertTrue(edgeScrollVelocity(MapPoint(5f, 300f), viewport).x < 0f)
        assertTrue(edgeScrollVelocity(MapPoint(200f, 600f), viewport).y > 0f)
    }
}
