package com.scrolled.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.scrolled.app.shield.Shield
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.scrolled.app.data.Prefs
import com.scrolled.app.ui.StudyViewModel
import com.scrolled.app.ui.screens.HomeScreen
import com.scrolled.app.ui.screens.OnboardingScreen
import com.scrolled.app.ui.screens.ProgressScreen
import com.scrolled.app.ui.screens.QuizScreen
import com.scrolled.app.ui.screens.ReelsScreen
import com.scrolled.app.ui.screens.ResultScreen
import com.scrolled.app.ui.screens.ReviewScreen
import com.scrolled.app.ui.screens.ScanScreen
import com.scrolled.app.ui.screens.SettingsScreen
import com.scrolled.app.ui.theme.ScrollEdTheme

class MainActivity : ComponentActivity() {

    private val pendingRoute = mutableStateOf<String?>(null)
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { Shield.ensureRunning(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.init(this)
        pendingRoute.value = intent?.getStringExtra(EXTRA_ROUTE)
        setContent {
            ScrollEdTheme {
                val settings by Prefs.settings.collectAsState()
                if (!settings.onboardingDone) {
                    OnboardingScreen(onFinish = {
                        Prefs.update { it.copy(onboardingDone = true) }
                        askNotificationsForLite()
                        Shield.ensureRunning(this)
                    })
                } else {
                    AppShell(pendingRoute)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Shield.ensureRunning(this)
    }

    /** Lite runs a foreground service; on Android 13+ its status notification needs permission. */
    private fun askNotificationsForLite() {
        if (!Shield.IS_LITE || Build.VERSION.SDK_INT < 33) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_ROUTE)?.let { pendingRoute.value = it }
    }

    companion object {
        const val EXTRA_ROUTE = "route"
        const val ROUTE_SCAN = Routes.SCAN
        const val ROUTE_REELS = Routes.REELS
    }
}

object Routes {
    const val HOME = "home"
    const val REELS = "reels"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val SCAN = "scan"
    const val REVIEW = "review"
    const val QUIZ = "quiz"
    const val RESULT = "result"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home),
    Tab(Routes.REELS, "Study Reels", Icons.Outlined.PlayCircle),
    Tab(Routes.PROGRESS, "Progress", Icons.Outlined.Insights),
    Tab(Routes.SETTINGS, "Settings", Icons.Outlined.Settings),
)

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun AppShell(pendingRoute: MutableState<String?>) {
    val nav = rememberNavController()
    val study: StudyViewModel = viewModel()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = tabs.any { it.route == current }

    LaunchedEffect(pendingRoute.value) {
        when (val r = pendingRoute.value) {
            Routes.SCAN -> {
                study.startFresh()
                nav.navigate(Routes.SCAN) { launchSingleTop = true }
            }
            Routes.REELS -> nav.goTab(Routes.REELS)
            null -> Unit
            else -> nav.goTab(r)
        }
        pendingRoute.value = null
    }

    val startScan = {
        study.startFresh()
        nav.navigate(Routes.SCAN) { launchSingleTop = true }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = { nav.goTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onScan = startScan,
                    onReels = { nav.goTab(Routes.REELS) },
                    onProgress = { nav.goTab(Routes.PROGRESS) },
                    onSettings = { nav.goTab(Routes.SETTINGS) },
                )
            }
            composable(Routes.REELS) { ReelsScreen(onScan = startScan) }
            composable(Routes.PROGRESS) { ProgressScreen(onScan = startScan) }
            composable(Routes.SETTINGS) { SettingsScreen() }
            composable(Routes.SCAN) {
                ScanScreen(
                    vm = study,
                    onBack = { nav.popBackStack() },
                    onTextReady = {
                        if (nav.previousBackStackEntry?.destination?.route == Routes.REVIEW) {
                            nav.popBackStack()
                        } else {
                            nav.navigate(Routes.REVIEW) { popUpTo(Routes.SCAN) { inclusive = true } }
                        }
                    },
                    onTypeInstead = {
                        nav.navigate(Routes.REVIEW) { popUpTo(Routes.SCAN) { inclusive = true } }
                    },
                )
            }
            composable(Routes.REVIEW) {
                ReviewScreen(
                    vm = study,
                    onBack = { nav.popBackStack() },
                    onAddPage = {
                        study.appendNextScan = true
                        nav.navigate(Routes.SCAN)
                    },
                    onQuizReady = { nav.navigate(Routes.QUIZ) },
                )
            }
            composable(Routes.QUIZ) {
                QuizScreen(
                    vm = study,
                    onBack = { nav.popBackStack() },
                    onFinished = {
                        nav.navigate(Routes.RESULT) { popUpTo(Routes.QUIZ) { inclusive = true } }
                    },
                )
            }
            composable(Routes.RESULT) {
                ResultScreen(
                    vm = study,
                    onDone = { nav.goTab(Routes.HOME) },
                    onReels = { nav.goTab(Routes.REELS) },
                    onRetry = {
                        study.generateQuiz {
                            nav.navigate(Routes.QUIZ) { popUpTo(Routes.RESULT) { inclusive = true } }
                        }
                    },
                    onNewNotes = startScan,
                )
            }
        }
    }
}
