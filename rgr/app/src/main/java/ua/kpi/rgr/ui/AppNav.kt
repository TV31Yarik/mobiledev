package ua.kpi.rgr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import ua.kpi.rgr.di.AppContainer
import ua.kpi.rgr.monitor.ThemeMode
import ua.kpi.rgr.ui.screens.AddReadingScreen
import ua.kpi.rgr.ui.screens.AlarmsScreen
import ua.kpi.rgr.ui.screens.AnalyticsScreen
import ua.kpi.rgr.ui.screens.DashboardScreen
import ua.kpi.rgr.ui.screens.DocActions
import ua.kpi.rgr.ui.screens.DocumentsScreen
import ua.kpi.rgr.ui.screens.MapScreen
import ua.kpi.rgr.ui.screens.PostDetailsScreen
import ua.kpi.rgr.ui.screens.PostsScreen
import ua.kpi.rgr.ui.screens.SettingsScreen
import ua.kpi.rgr.ui.screens.SyncBanner
import ua.kpi.rgr.ui.theme.NppTheme

/** Маршрути навігації. Екрани верхнього рівня доступні з бічного меню. */
enum class Dest(val route: String, val title: String, val icon: ImageVector) {
    DASHBOARD("dashboard", "Огляд", Icons.Default.Home),
    POSTS("posts", "Пости ПРК", Icons.AutoMirrored.Filled.List),
    ALARMS("alarms", "Тривоги", Icons.Default.Warning),
    MAP("map", "Мапа", Icons.Default.LocationOn),
    ANALYTICS("analytics", "Аналітика", Icons.Default.DateRange),
    DOCUMENTS("documents", "Документи і звіти", Icons.Default.Edit),
    SETTINGS("settings", "Налаштування", Icons.Default.Settings)
}

/** Кореневий composable: тема (за налаштуваннями), бічне меню, верхня панель і граф навігації. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NppRoot(
    c: AppContainer,
    startRoute: String = Dest.DASHBOARD.route,
    docActions: @Composable (DocumentsViewModel) -> DocActions = { DocActions() },
    requestLocation: () -> Unit = {},
    nav: NavHostController = rememberNavController()
) {
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val dark = when (settings.theme) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    NppTheme(dark) {
        val drawer = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route ?: startRoute
        val top = Dest.entries.firstOrNull { it.route == route }
        val status by c.monitoring.status.collectAsStateWithLifecycle()
        val unack by c.monitoring.unacknowledged.collectAsStateWithLifecycle(0)
        fun go(d: Dest) { nav.navigate(d.route) { popUpTo(Dest.DASHBOARD.route) { saveState = true }; launchSingleTop = true; restoreState = true } }
        LaunchedEffect(startRoute) { if (startRoute != Dest.DASHBOARD.route && nav.currentDestination?.route != startRoute) runCatching { nav.navigate(startRoute) } }

        ModalNavigationDrawer(drawerState = drawer, drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.padding(16.dp)) {
                    Text("Радіаційний моніторинг", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Умовна АЕС · 8 постів ПРК", style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                Dest.entries.forEach { d ->
                    NavigationDrawerItem(label = { Text(d.title) }, selected = d == top, icon = {
                        if (d == Dest.ALARMS && unack > 0) BadgedBox(badge = { Badge { Text("$unack") } }) { Icon(d.icon, null) } else Icon(d.icon, null)
                    }, onClick = { scope.launch { drawer.close() }; go(d) }, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }) {
            Scaffold(topBar = {
                Column {
                    TopAppBar(
                        title = { Text(top?.title ?: when { route.startsWith("post/") -> "Пост ПРК"; route.startsWith("add") -> "Новий вимір"; else -> "" }) },
                        navigationIcon = {
                            if (top != null) IconButton(onClick = { scope.launch { drawer.open() } }) { Icon(Icons.Default.Menu, "Меню") }
                            else IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                        },
                        actions = { IconButton(onClick = { scope.launch { c.monitoring.sync() } }) { Icon(Icons.Default.Refresh, "Оновити") } },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary, actionIconContentColor = MaterialTheme.colorScheme.onPrimary)
                    )
                    SyncBanner(status)
                }
            }) { pad ->
                NavHost(nav, startDestination = Dest.DASHBOARD.route, modifier = Modifier.padding(pad)) {
                    composable(Dest.DASHBOARD.route) {
                        DashboardScreen(viewModel { DashboardViewModel(c) }, onPost = { nav.navigate("post/$it") }, onAlarms = { go(Dest.ALARMS) })
                    }
                    composable(Dest.POSTS.route) { PostsScreen(viewModel { PostsViewModel(c) }) { nav.navigate("post/$it") } }
                    composable("post/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                        val id = e.arguments?.getString("id") ?: "P1"
                        PostDetailsScreen(viewModel(key = "post_$id") { PostDetailsViewModel(c, id) }, onAdd = { nav.navigate("add?post=$id") }, onDocs = { go(Dest.DOCUMENTS) })
                    }
                    composable("add?post={post}", arguments = listOf(navArgument("post") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                        val id = e.arguments?.getString("post")
                        AddReadingScreen(viewModel(key = "add_$id") { AddReadingViewModel(c, id) }) { nav.popBackStack() }
                    }
                    composable(Dest.ALARMS.route) { AlarmsScreen(viewModel { AlarmsViewModel(c) }) }
                    composable(Dest.MAP.route) { MapScreen(viewModel { MapViewModel(c) }, onPost = { nav.navigate("post/$it") }, onRequestLocation = requestLocation) }
                    composable(Dest.ANALYTICS.route) { AnalyticsScreen(viewModel { AnalyticsViewModel(c) }) }
                    composable(Dest.DOCUMENTS.route) { val vm = viewModel { DocumentsViewModel(c) }; DocumentsScreen(vm, docActions(vm)) }
                    composable(Dest.SETTINGS.route) { SettingsScreen(viewModel { SettingsViewModel(c) }) }
                }
            }
        }
    }
}
