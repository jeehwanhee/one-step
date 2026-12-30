package com.jeepark.onestep.ui.screens.meet

import org.junit.Assert.assertEquals
import org.junit.Test

class MeetTextsTest {

    @Test
    fun `모자란 발자국 수를 알려 주고 충분하면 만날 수 있다고 한다`() {
        assertEquals("발자국 15개를 더 모으면 만날 수 있어요", readyTitle(35))
        assertEquals("지금 새 친구를 만날 수 있어요", readyTitle(50))
    }

    @Test
    fun `받침에 맞는 조사를 쓴다`() {
        assertEquals("오리를 만났어요!", metTitle("오리", 1))
        assertEquals("펭귄을 만났어요!", metTitle("펭귄", 1))
        assertEquals("고양이를 또 만났어요!", metTitle("고양이", 2))
        assertEquals("12마리까지 함께 지낼 수 있어요.\n꽥꽥이는 쉼터에서 기다리고 있을게요.", noRoomMessage("꽥꽥이"))
        assertEquals("12마리까지 함께 지낼 수 있어요.\n곰곰은 쉼터에서 기다리고 있을게요.", noRoomMessage("곰곰"))
    }

    @Test
    fun `같은 종류를 또 만나면 몇 번째인지 적는다`() {
        assertEquals("새 친구", metBadge("고양이", 1))
        assertEquals("두 번째 고양이", metBadge("고양이", 2))
        assertEquals("열 번째 고양이", metBadge("고양이", 10))
        assertEquals("11번째 고양이", metBadge("고양이", 11))
    }
}
