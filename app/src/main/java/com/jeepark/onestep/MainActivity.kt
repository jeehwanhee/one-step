package com.jeepark.onestep

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jeepark.onestep.platform.permission.PermissionRequestPolicy
import com.jeepark.onestep.ui.components.OneStepBottomBar
import com.jeepark.onestep.ui.components.navigateToTab
import com.jeepark.onestep.ui.screens.auth.AuthScreen
import com.jeepark.onestep.ui.screens.collection.CollectionScreen
import com.jeepark.onestep.ui.screens.collection.FriendsTab
import com.jeepark.onestep.ui.screens.collection.GuideScreen
import com.jeepark.onestep.ui.screens.footprints.FootprintsScreen
import com.jeepark.onestep.ui.screens.main.MainScreen
import com.jeepark.onestep.ui.screens.meet.MeetScreen
import com.jeepark.onestep.ui.screens.meet.MeetViewModel
import com.jeepark.onestep.ui.screens.members.MembersScreen
import com.jeepark.onestep.ui.screens.settings.SettingScreen
import com.jeepark.onestep.ui.screens.shop.ShopScreen
import com.jeepark.onestep.ui.screens.shop.ShopTab
import com.jeepark.onestep.ui.screens.signup.SignupScreen
import com.jeepark.onestep.ui.screens.start.InitScreen
import com.jeepark.onestep.ui.screens.survey.InitQuestionScreen
import com.jeepark.onestep.ui.theme.OneStepTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent {
            OneStepTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MyNavGraph()
                }
            }
        }
    }
}

@Composable
fun MyNavGraph() {
    val context     = LocalContext.current
    val navController = rememberNavController()

    // 권한을 언제 물어보고 알림을 언제 예약할지는 정책 객체가 정하고, 이 화면에는 실제 요청 창(런처)만 남긴다
    val permissionPolicy = remember {
        PermissionRequestPolicy(
            context.appContainer.settingsRepository,
            context.appContainer.notificationScheduler,
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionPolicy.scheduleIfAllowed(granted) }

    LaunchedEffect(Unit) {
        // 권한 요청 1회만 (회전·재구성 시 다이얼로그 반복 방지)
        if (permissionPolicy.shouldRequestPermissions()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            // 이미 한 번 요청한 경우 권한 상태에 맞춰 알림 스케줄
            val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else true

            permissionPolicy.scheduleIfAllowed(notifGranted)
        }
    }

    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val bottomBarRoutes = setOf("main", "progress", "shop", "guide", "completed")

    // 발자취 탭(이전 퀘스트/통계): 처음 진입 시 통계가 먼저 보이고,
    // 발자취 화면에 있는 상태에서 발자취 버튼을 다시 누르면 탭이 토글된다.
    var footprintsTab by remember { mutableIntStateOf(1) }

    // 친구들·가게 화면에서 보고 있는 탭. 하단의 같은 버튼을 다시 누르면 다음 탭으로 넘어간다.
    var friendsTab by rememberSaveable { mutableStateOf(FriendsTab.FRIENDS) }
    var shopTab by rememberSaveable { mutableStateOf(ShopTab.MEET) }

    fun goToFriends() {
        friendsTab = FriendsTab.FRIENDS
        navController.navigateToTab("progress")
    }

    fun goToShop(tab: ShopTab) {
        shopTab = tab
        navController.navigateToTab("shop")
    }

    // 메인 화면에서 공원만 크게 보는 중인지. 하단 탭도 함께 숨긴다.
    var isParkFullScreen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute in bottomBarRoutes && !(isParkFullScreen && currentRoute == "main")) {
                OneStepBottomBar(
                    navController = navController,
                    currentRoute = currentRoute,
                    onReselect = { route ->
                        when (route) {
                            "completed" -> footprintsTab = if (footprintsTab == 0) 1 else 0
                            "progress" -> friendsTab = friendsTab.next()
                            "shop" -> shopTab = shopTab.next()
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
    NavHost(
        navController = navController,
        startDestination = "init",
        modifier = Modifier.padding(innerPadding)
    ) {

        composable(route = "init") {
            InitScreen(
                onNavigateToAuth = {
                    navController.navigate("auth") {
                        popUpTo("init") { inclusive = true }
                    }
                },
                onNavigateToMain = {
                    navController.navigate("main") {
                        popUpTo("init") { inclusive = true }
                    }
                },
                onNavigateToInitQuestion = {
                    navController.navigate("InitQuestion") {
                        popUpTo("init") { inclusive = true }
                    }
                }
            )
        }

        composable(route = "auth") {
            AuthScreen(
                onNavigateToMain = {
                    navController.navigate("main") {
                        popUpTo("auth") { inclusive = true }
                    }
                },
                onNavigateToSignup = {
                    navController.navigate("signup") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        composable(route = "signup") {
            SignupScreen(
                onNavigateToInitQuestion = {
                    navController.navigate("InitQuestion") {
                        popUpTo("signup") { inclusive = true }
                    }
                },
                onNavigateToInit = {
                    navController.navigate("init") {
                        popUpTo("signup") { inclusive = true }
                    }
                }
            )
        }

        composable(route = "InitQuestion") {
            InitQuestionScreen(
                onNavigateToMain = {
                    // 앱 사용 중 재설문이면 이전 main이 백스택에 남아 있으므로 함께 비운다
                    // (남아 있으면 뒤로가기로 돌아갔을 때 갱신 전 상태로 재설문이 다시 뜬다)
                    navController.navigate("main") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToInit = {
                    navController.navigate("init") {
                        popUpTo("InitQuestion") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "main",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            MainScreen(
                isFullScreen = isParkFullScreen,
                onFullScreenChange = { isParkFullScreen = it },
                onNavigateToSetting = {
                    navController.navigate("setting") {
                        launchSingleTop = true
                    }
                },
                onNavigateToInitQuestion = {
                    navController.navigate("InitQuestion") {
                        launchSingleTop = true
                    }
                },
                onNavigateToMeet = { goToShop(ShopTab.MEET) },
                onNavigateToMembers = {
                    navController.navigate("members") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = "progress",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            CollectionScreen(
                selectedTab = friendsTab,
                onSelectTab = { friendsTab = it },
                onNavigateToShop = { goToShop(ShopTab.ACCESSORIES) }
            )
        }

        composable(
            route = "shop",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            ShopScreen(
                selectedTab = shopTab,
                onSelectTab = { shopTab = it },
                onMeetingStarted = { navController.navigate("meet") { launchSingleTop = true } },
                onNavigateToMain = { navController.navigateToTab("main") }
            )
        }

        composable(
            route = "guide",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            GuideScreen(onNavigateToMeet = { goToShop(ShopTab.MEET) })
        }

        composable(
            route = "completed",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            FootprintsScreen(
                selectedTab = footprintsTab,
                onTabChange = { footprintsTab = it }
            )
        }

        composable(route = "meet") { entry ->
            // 만나기 탭에서 시작한 만남을 이어 가므로, 가게 화면의 ViewModel을 함께 쓴다
            val shopEntry = remember(entry) { navController.getBackStackEntry("shop") }
            // 버튼을 연달아 눌러도 이 화면만 닫는다
            val close = { navController.popBackStack("meet", inclusive = true) }
            MeetScreen(
                vm = viewModel(shopEntry, factory = MeetViewModel.Factory),
                onClose = { close() },
                onDone = {
                    close()
                    goToFriends()
                },
                onNavigateToMembers = {
                    close()
                    goToFriends()
                    navController.navigate("members") { launchSingleTop = true }
                }
            )
        }

        composable(route = "members") {
            MembersScreen(onNavigateBack = { navController.popBackStack("members", inclusive = true) })
        }

        composable(route = "setting") {
            SettingScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMain = {
                    navController.navigate("init") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToInitQuestion = {
                    navController.navigate("InitQuestion") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

    }
    }
}