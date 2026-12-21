package com.kazumaproject.markdownhelperkeyboard

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kazumaproject.markdownhelperkeyboard.ui.SumireViewModel
import com.kazumaproject.markdownhelperkeyboard.ui.screens.ClipboardScreen
import com.kazumaproject.markdownhelperkeyboard.ui.screens.CustomLayoutsScreen
import com.kazumaproject.markdownhelperkeyboard.ui.screens.DictionaryHubScreen
import com.kazumaproject.markdownhelperkeyboard.ui.screens.SettingsScreen
import com.kazumaproject.markdownhelperkeyboard.ui.screens.StudioHomeScreen
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireAppTheme
import kotlinx.serialization.Serializable

@Serializable object StudioRoute
@Serializable object DictionaryRoute
@Serializable object LayoutsRoute
@Serializable object ClipboardRoute
@Serializable object SettingsRoute

private data class SumireDestination(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: SumireViewModel by viewModels {
        SumireViewModel.Factory(application as SumireApplication)
    }

    private var openSettingsNonce by mutableIntStateOf(0)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == ACTION_OPEN_SETTINGS) {
            openSettingsNonce++
        }
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            SumireAppTheme {
                SumireMainScaffold(
                    viewModel = viewModel,
                    useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact,
                    openSettingsRequestKey = openSettingsNonce,
                    onFinishRequested = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_OPEN_SETTINGS) {
            openSettingsNonce++
        }
    }

    companion object {
        const val ACTION_OPEN_SETTINGS = "com.kazumaproject.markdownhelperkeyboard.OPEN_SETTINGS"
    }
}

@Composable
private fun SumireMainScaffold(
    viewModel: SumireViewModel,
    useNavRail: Boolean,
    openSettingsRequestKey: Int,
    onFinishRequested: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var settingsHasUnsavedChanges by remember { mutableStateOf(false) }
    var pendingRouteFromSettings by remember { mutableStateOf<Any?>(null) }
    var settingsExitRequestKey by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val destinations = remember {
        listOf(
            SumireDestination(StudioRoute, R.string.nav_studio, Icons.Default.Keyboard, "nav_studio"),
            SumireDestination(DictionaryRoute, R.string.nav_dictionary, Icons.Default.Book, "nav_dictionary"),
            SumireDestination(LayoutsRoute, R.string.nav_layouts, Icons.Default.GridView, "nav_layouts"),
            SumireDestination(ClipboardRoute, R.string.nav_clipboard, Icons.Default.ContentPaste, "nav_clipboard"),
            SumireDestination(SettingsRoute, R.string.nav_settings, Icons.Default.Settings, "nav_settings")
        )
    }

    fun navigateToDirect(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateTo(route: Any) {
        val isOnSettings = currentDestination?.hasRoute(SettingsRoute::class) == true
        if (isOnSettings && settingsHasUnsavedChanges && route::class != SettingsRoute::class) {
            pendingRouteFromSettings = route
            settingsExitRequestKey++
            return
        }
        navigateToDirect(route)
    }

    DisposableEffect(viewModel, navController) {
        viewModel.setOpenAppSettingsHandler { navigateTo(SettingsRoute) }
        onDispose { viewModel.setOpenAppSettingsHandler(null) }
    }

    LaunchedEffect(openSettingsRequestKey) {
        if (openSettingsRequestKey > 0) {
            navigateTo(SettingsRoute)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!useNavRail) {
                NavigationBar {
                    destinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        val label = stringResource(dest.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag(dest.testTag)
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
            if (useNavRail) {
                NavigationRail {
                    destinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        val label = stringResource(dest.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = StudioRoute,
                modifier = Modifier.weight(1f).fillMaxSize()
            ) {
                composable<StudioRoute> {
                    StudioHomeScreen(viewModel = viewModel)
                }
                composable<DictionaryRoute> {
                    DictionaryHubScreen(viewModel = viewModel)
                }
                composable<LayoutsRoute> {
                    CustomLayoutsScreen(viewModel = viewModel)
                }
                composable<ClipboardRoute> {
                    ClipboardScreen(viewModel = viewModel)
                }
                composable<SettingsRoute> {
                    SettingsScreen(
                        viewModel = viewModel,
                        externalExitRequestKey = settingsExitRequestKey,
                        onUnsavedChangesChanged = { settingsHasUnsavedChanges = it },
                        onExternalExitConfirmed = {
                            val target = pendingRouteFromSettings
                            pendingRouteFromSettings = null
                            settingsHasUnsavedChanges = false
                            if (target != null) {
                                navigateToDirect(target)
                            }
                        },
                        onExternalExitCancelled = {
                            pendingRouteFromSettings = null
                        },
                        onBackConfirmed = {
                            settingsHasUnsavedChanges = false
                            if (!navController.popBackStack()) {
                                onFinishRequested()
                            }
                        }
                    )
                }
            }
        }
    }
}
