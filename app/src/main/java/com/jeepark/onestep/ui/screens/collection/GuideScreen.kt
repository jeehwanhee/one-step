package com.jeepark.onestep.ui.screens.collection

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeepark.onestep.ui.components.LoadErrorEffect
import com.jeepark.onestep.ui.components.TabScreen

/** 도감 화면. */
@Composable
fun GuideScreen(
    onNavigateToMeet: () -> Unit,
    modifier: Modifier = Modifier,
    vm: CollectionViewModel = viewModel(factory = CollectionViewModel.Factory),
) {
    val user by vm.user.collectAsState()
    val guide by vm.guide.collectAsState()
    val loadError by vm.loadError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    LoadErrorEffect(loadError, snackbarHostState, onRetry = vm::loadUser)

    TabScreen(title = "도감", pawPrints = user?.pawPrints, snackbarHostState = snackbarHostState, modifier = modifier) {
        AnimalGuideGrid(guide, onMeet = onNavigateToMeet, Modifier.weight(1f))
    }
}
