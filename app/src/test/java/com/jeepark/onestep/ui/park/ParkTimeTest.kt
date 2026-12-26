package com.jeepark.onestep.ui.park

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ParkTimeTest {

    private fun at(hour: Int, minute: Int = 0) = ParkTime.at(LocalTime.of(hour, minute))

    @Test
    fun `낮은 6시, 저녁은 17시, 밤은 20시에 시작한다`() {
        assertEquals(ParkTime.NIGHT, at(5, 59))
        assertEquals(ParkTime.DAY, at(6))
        assertEquals(ParkTime.DAY, at(16, 59))
        assertEquals(ParkTime.EVENING, at(17))
        assertEquals(ParkTime.EVENING, at(19, 59))
        assertEquals(ParkTime.NIGHT, at(20))
        assertEquals(ParkTime.NIGHT, at(0))
    }

    @Test
    fun `저녁과 밤에는 낮 색이 하나도 남지 않는다`() {
        fun colorsAt(time: ParkTime) =
            listOf(paintParkGround(time), paintTree(time), paintBench(time)).flatMap { it.pixels.toSet() }.toSet() - 0
        val day = colorsAt(ParkTime.DAY)

        listOf(ParkTime.EVENING, ParkTime.NIGHT).forEach { time ->
            val left = day intersect colorsAt(time)
            assertTrue("$time ${left.map { it.toUInt().toString(16) }}", left.isEmpty())
        }
    }
}
