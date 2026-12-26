package com.jeepark.onestep.ui.park

import androidx.lifecycle.ViewModel

/** 다른 탭에 다녀와도 동물들이 있던 자리와 보던 곳이 그대로 남도록 공원 상태를 들고 있는다. */
class ParkViewModel : ViewModel() {
    val park = ParkState()
}
