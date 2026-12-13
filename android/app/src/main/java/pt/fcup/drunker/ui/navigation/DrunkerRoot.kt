@file:OptIn(ExperimentalLayoutApi::class)

package pt.fcup.drunker.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.flow.StateFlow
import pt.fcup.drunker.AppContainer
import pt.fcup.drunker.notifications.NotificationWorker
import pt.fcup.drunker.ui.auth.LoginScreen
import pt.fcup.drunker.ui.auth.RegisterScreen
import pt.fcup.drunker.ui.components.OfflineBanner
import pt.fcup.drunker.ui.detail.DetailScreen
import pt.fcup.drunker.ui.explore.ExploreScreen
import pt.fcup.drunker.ui.home.HomeScreen
import pt.fcup.drunker.ui.lists.ListDetailScreen
import pt.fcup.drunker.ui.lists.ListsScreen
import pt.fcup.drunker.ui.messages.ChatScreen
import pt.fcup.drunker.ui.messages.ConversationsScreen
import pt.fcup.drunker.ui.notifications.NotificationsScreen
import pt.fcup.drunker.ui.people.PeopleScreen
import pt.fcup.drunker.ui.profile.EditProfileScreen
import pt.fcup.drunker.ui.profile.ProfileScreen
import pt.fcup.drunker.ui.publish.PublishScreen
import pt.fcup.drunker.ui.stats.StatsScreen

private data class Tab(val label: String, val icon: ImageVector, val route: String)

private val TOP_LEVEL = setOf(Routes.HOME, Routes.EXPLORE, Routes.PUBLISH, Routes.MESSAGES, Routes.PROFILE)

/** A "moldura" da app: barra de baixo + faixa offline + todos os ecrãs (NavHost). */
@Composable
fun DrunkerRoot(
    container: AppContainer,
    pendingRoute: StateFlow<String?>,
    onRouteHandled: () -> Unit,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val session by container.session.session.collectAsStateWithLifecycle()
    val network by container.connectivity.status.collectAsStateWithLifecycle()
    val route by pendingRoute.collectAsStateWithLifecycle()

    // Uma notificação foi tocada → abrir o ecrã certo.
    LaunchedEffect(route) {
        route?.let {
            navController.navigate(it)
            onRouteHandled()
        }
    }
    // Acabou de entrar na conta → verificar já as notificações.
    LaunchedEffect(session?.userId) {
        if (session != null) NotificationWorker.checkNow(context)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TOP_LEVEL
    val myId = session?.userId

    val tabs = listOf(
        Tab("Início", Icons.Outlined.Home, Routes.HOME),
        Tab("Explorar", Icons.Outlined.Explore, Routes.EXPLORE),
        Tab("Publicar", Icons.Outlined.AddAPhoto, Routes.PUBLISH),
        Tab("Mensagens", Icons.Outlined.Email, Routes.MESSAGES),
        Tab("Perfil", Icons.Outlined.Person, Routes.PROFILE),
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Column {
                if (!network.online) {
                    OfflineBanner(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
                }
                if (showBottomBar) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    when {
                                        tab.route == Routes.HOME || tab.route == Routes.EXPLORE ->
                                            navController.goToTab(tab.route)
                                        myId == null -> navController.navigate(Routes.LOGIN)  // visitante
                                        tab.route == Routes.PROFILE -> navController.goToTab(Routes.profile(myId))
                                        else -> navController.goToTab(tab.route)
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(inner).consumeWindowInsets(inner),
        ) {
            val openContent: (Int) -> Unit = { navController.navigate(Routes.detail(it)) }
            val openProfile: (Int) -> Unit = { navController.navigate(Routes.profile(it)) }
            val back: () -> Unit = { navController.popBackStack() }

            composable(Routes.HOME) {
                HomeScreen(
                    onOpenContent = openContent,
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onLogin = { navController.navigate(Routes.LOGIN) },
                )
            }
            composable(Routes.EXPLORE) {
                ExploreScreen(onOpenContent = openContent, onOpenProfile = openProfile)
            }
            composable(Routes.PUBLISH) {
                PublishScreen(onPublished = { id ->
                    navController.navigate(Routes.detail(id)) { popUpTo(Routes.PUBLISH) { inclusive = true } }
                })
            }
            composable(Routes.MESSAGES) {
                ConversationsScreen(onOpenChat = { id, name -> navController.navigate(Routes.chat(id, name)) })
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoggedIn = back,
                    onGoToRegister = { navController.navigate(Routes.REGISTER) },
                    onContinueAsGuest = back,
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    onRegistered = { navController.popBackStack(Routes.LOGIN, inclusive = true) },
                    onBack = back,
                )
            }
            composable(
                Routes.DETAIL,
                arguments = listOf(navArgument("contentId") { type = NavType.IntType }),
            ) {
                DetailScreen(
                    onBack = back,
                    onOpenProfile = openProfile,
                    onLogin = { navController.navigate(Routes.LOGIN) },
                )
            }
            composable(
                Routes.PROFILE,
                arguments = listOf(navArgument("userId") { type = NavType.IntType }),
            ) { entry ->
                val userId = entry.arguments?.getInt("userId")
                ProfileScreen(
                    canGoBack = userId != myId,
                    onBack = back,
                    onOpenContent = openContent,
                    onOpenPeople = { id, mode -> navController.navigate(Routes.people(id, mode)) },
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onOpenStats = { navController.navigate(Routes.STATS) },
                    onOpenLists = { navController.navigate(Routes.LISTS) },
                    onMessage = { id, name -> navController.navigate(Routes.chat(id, name)) },
                    onLoggedOut = {
                        navController.navigate(Routes.HOME) { popUpTo(navController.graph.id) { inclusive = true } }
                    },
                )
            }
            composable(Routes.EDIT_PROFILE) { EditProfileScreen(onBack = back) }
            composable(Routes.STATS) { StatsScreen(onBack = back, onOpenContent = openContent) }
            composable(Routes.LISTS) {
                ListsScreen(onBack = back, onOpenList = { id, name -> navController.navigate(Routes.listDetail(id, name)) })
            }
            composable(
                Routes.LIST_DETAIL,
                arguments = listOf(
                    navArgument("listId") { type = NavType.IntType },
                    navArgument("listName") { type = NavType.StringType },
                ),
            ) {
                ListDetailScreen(onBack = back, onOpenContent = openContent)
            }
            composable(
                Routes.CHAT,
                arguments = listOf(
                    navArgument("userId") { type = NavType.IntType },
                    navArgument("username") { type = NavType.StringType },
                ),
            ) {
                ChatScreen(onBack = back)
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(onBack = back, onNavigate = { navController.navigate(it) })
            }
            composable(
                Routes.PEOPLE,
                arguments = listOf(
                    navArgument("userId") { type = NavType.IntType },
                    navArgument("mode") { type = NavType.StringType },
                ),
            ) {
                PeopleScreen(onBack = back, onOpenProfile = openProfile)
            }
        }
    }
}

/** Navegação "de separador": não empilha ecrãs repetidos e guarda o estado de cada separador. */
private fun NavHostController.goToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
