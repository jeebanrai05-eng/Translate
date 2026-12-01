package com.example.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.screens.CameraScreen
import com.example.screens.ConversationScreen
import com.example.screens.DictionaryScreen
import com.example.screens.HistoryScreen
import com.example.screens.HomeScreen
import com.example.screens.ImageTranslatorScreen
import com.example.screens.ModelManagerScreen
import com.example.screens.SettingsScreen
import com.example.screens.VoiceScreen
import com.example.viewmodel.AppViewModelFactory
import com.example.viewmodel.CameraOcrViewModel
import com.example.viewmodel.ConversationViewModel
import com.example.viewmodel.DictionaryViewModel
import com.example.viewmodel.HistoryViewModel
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.TranslatorViewModel
import com.example.viewmodel.VoiceViewModel

private data class BottomNavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomNavTabs = listOf(
    BottomNavTab(
        route = HomeRoute,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    BottomNavTab(
        route = VoiceRoute,
        label = "Voice",
        selectedIcon = Icons.Filled.Mic,
        unselectedIcon = Icons.Outlined.Mic,
        testTag = "nav_voice"
    ),
    BottomNavTab(
        route = CameraRoute,
        label = "Camera",
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_camera"
    ),
    BottomNavTab(
        route = HistoryRoute,
        label = "History",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    BottomNavTab(
        route = SettingsRoute,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun TranslatorAppShell(
    factory: AppViewModelFactory,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val translatorViewModel: TranslatorViewModel = viewModel(factory = factory)
    val voiceViewModel: VoiceViewModel = viewModel(factory = factory)
    val conversationViewModel: ConversationViewModel = viewModel(factory = factory)
    val cameraOcrViewModel: CameraOcrViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)
    val dictionaryViewModel: DictionaryViewModel = viewModel(factory = factory)

    val showTopLevelNav = currentDestination == null || bottomNavTabs.any { tab ->
        when (tab.route) {
            is HomeRoute -> currentDestination.hasRoute<HomeRoute>()
            is VoiceRoute -> currentDestination.hasRoute<VoiceRoute>()
            is CameraRoute -> currentDestination.hasRoute<CameraRoute>()
            is HistoryRoute -> currentDestination.hasRoute<HistoryRoute>()
            is SettingsRoute -> currentDestination.hasRoute<SettingsRoute>()
            else -> false
        }
    }

    fun navigateToTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun isTabSelected(tab: BottomNavTab): Boolean {
        val dest = currentDestination ?: return tab.route is HomeRoute
        return when (tab.route) {
            is HomeRoute -> dest.hasRoute<HomeRoute>()
            is VoiceRoute -> dest.hasRoute<VoiceRoute>()
            is CameraRoute -> dest.hasRoute<CameraRoute>()
            is HistoryRoute -> dest.hasRoute<HistoryRoute>()
            is SettingsRoute -> dest.hasRoute<SettingsRoute>()
            else -> false
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        bottomNavTabs.forEach { tab ->
                            val selected = isTabSelected(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        bottomNavTabs.forEach { tab ->
                            val selected = isTabSelected(tab)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            viewModel = translatorViewModel,
                            settingsViewModel = settingsViewModel,
                            onNavigateToVoice = { navigateToTopTab(VoiceRoute) },
                            onNavigateToCamera = { navigateToTopTab(CameraRoute) },
                            onNavigateToImageTranslator = { navController.navigate(ImageTranslatorRoute) },
                            onNavigateToConversation = { navController.navigate(ConversationRoute) },
                            onNavigateToDictionary = { word ->
                                navController.navigate(DictionaryRoute(initialWord = word))
                            },
                            onNavigateToHistory = { navigateToTopTab(HistoryRoute) },
                            onNavigateToModels = { navController.navigate(ModelManagerRoute) }
                        )
                    }

                    composable<VoiceRoute> {
                        VoiceScreen(
                            viewModel = voiceViewModel,
                            settingsViewModel = settingsViewModel,
                            onOpenConversation = { navController.navigate(ConversationRoute) }
                        )
                    }

                    composable<CameraRoute> {
                        CameraScreen(
                            viewModel = cameraOcrViewModel,
                            settingsViewModel = settingsViewModel
                        )
                    }

                    composable<HistoryRoute> {
                        HistoryScreen(
                            viewModel = historyViewModel,
                            onOpenTranslation = { entity ->
                                translatorViewModel.loadFromHistory(entity)
                                navigateToTopTab(HomeRoute)
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onOpenModelManager = { navController.navigate(ModelManagerRoute) }
                        )
                    }

                    composable<ConversationRoute> {
                        ConversationScreen(
                            viewModel = conversationViewModel,
                            settingsViewModel = settingsViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<ImageTranslatorRoute> {
                        ImageTranslatorScreen(
                            viewModel = cameraOcrViewModel,
                            settingsViewModel = settingsViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<DictionaryRoute> { entry ->
                        val route = entry.toRoute<DictionaryRoute>()
                        DictionaryScreen(
                            initialWord = route.initialWord,
                            viewModel = dictionaryViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<ModelManagerRoute> {
                        ModelManagerScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
