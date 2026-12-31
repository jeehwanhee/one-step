package com.jeepark.onestep.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import com.jeepark.onestep.ui.theme.CreamSurface
import com.jeepark.onestep.ui.theme.MutedText
import com.jeepark.onestep.ui.theme.PrimaryGreen

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

// 순서: 발자취 · 친구들 · 홈 · 가게 · 도감 (확정된 목업 순서)
private val bottomNavItems = listOf(
    BottomNavItem(route = "completed", label = "발자취", icon = Icons.AutoMirrored.Filled.DirectionsWalk),
    BottomNavItem(route = "progress", label = "친구들", icon = Icons.Filled.Favorite),
    BottomNavItem(route = "main", label = "홈", icon = Icons.Filled.Home),
    BottomNavItem(route = "shop", label = "가게", icon = Icons.Filled.Store),
    BottomNavItem(route = "guide", label = "도감", icon = Icons.Filled.Book)
)

/** 하단 탭의 화면으로 간다. 떠나는 탭의 상태는 남겨 두었다가 돌아올 때 되살린다. */
fun NavHostController.navigateToTab(route: String) = navigate(route) {
    launchSingleTop = true
    popUpTo("main") { saveState = true }
    restoreState = true
}

/**
 * 하단 탭 바. 스와이프 대신 탭으로만 전환한다.
 * @param onReselect 이미 보고 있는 화면의 버튼을 다시 눌렀을 때. 그 화면의 route를 넘긴다.
 */
@Composable
fun OneStepBottomBar(
    navController: NavHostController,
    currentRoute: String?,
    onReselect: (route: String) -> Unit = {}
) {
    NavigationBar(containerColor = CreamSurface) {
        bottomNavItems.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (selected) onReselect(item.route) else navController.navigateToTab(item.route)
                },
                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                label = { Text(text = item.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryGreen,
                    selectedTextColor = PrimaryGreen,
                    unselectedIconColor = MutedText,
                    unselectedTextColor = MutedText,
                    indicatorColor = CreamSurface
                )
            )
        }
    }
}
