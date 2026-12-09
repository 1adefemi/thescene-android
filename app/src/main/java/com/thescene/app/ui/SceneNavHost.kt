package com.thescene.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.thescene.app.LocalRepo
import com.thescene.app.ui.screens.CreateOrgScreen
import com.thescene.app.ui.screens.DiscoverScreen
import com.thescene.app.ui.screens.EventDetailScreen
import com.thescene.app.ui.screens.FollowingScreen
import com.thescene.app.ui.screens.FriendsScreen
import com.thescene.app.ui.screens.InboxScreen
import com.thescene.app.ui.screens.OrgScreen
import com.thescene.app.ui.screens.OrgsBrowseScreen
import com.thescene.app.ui.screens.PostEventScreen
import com.thescene.app.ui.screens.ProfileScreen
import com.thescene.app.ui.screens.SavedScreen

object Routes {
    const val DISCOVER = "discover"
    const val FOLLOWING = "following"
    const val SAVED = "saved"
    const val INBOX = "inbox"
    const val PROFILE = "profile"
    const val EVENT = "event/{eventId}"
    const val ORG = "org/{orgId}"
    const val ORGS = "orgs"
    const val POST = "post?orgId={orgId}"
    const val CREATE_ORG = "createOrg"
    const val FRIENDS = "friends"

    fun event(id: String) = "event/$id"
    fun org(id: String) = "org/$id"
    fun post(orgId: String? = null) = if (orgId == null) "post" else "post?orgId=$orgId"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DISCOVER, "Discover", Icons.Outlined.Explore, Icons.Filled.Explore),
    Tab(Routes.FOLLOWING, "Following", Icons.Outlined.Groups, Icons.Filled.Groups),
    Tab(Routes.SAVED, "Saved", Icons.Outlined.Bookmarks, Icons.Filled.Bookmarks),
    Tab(Routes.INBOX, "Inbox", Icons.Outlined.Inbox, Icons.Filled.Inbox),
    Tab(Routes.PROFILE, "Profile", Icons.Outlined.Person, Icons.Filled.Person),
)

private fun NavController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun SceneNavHost() {
    val nav = rememberNavController()
    val inbox by LocalRepo.current.inbox.collectAsStateWithLifecycle()
    val unread = inbox.count { !it.read }
    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val showBar = tabs.any { it.route == destination?.route }

    val openEvent: (String) -> Unit = { nav.navigate(Routes.event(it)) }
    val openOrg: (String) -> Unit = { nav.navigate(Routes.org(it)) }
    val back: () -> Unit = { nav.navigateUp() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = destination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { nav.switchTab(tab.route) },
                            icon = {
                                BadgedBox(badge = {
                                    if (tab.route == Routes.INBOX && unread > 0) Badge { Text("$unread") }
                                }) {
                                    Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null)
                                }
                            },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { inner ->
        NavHost(
            navController = nav,
            startDestination = Routes.DISCOVER,
            modifier = Modifier.padding(inner).consumeWindowInsets(inner),
        ) {
            composable(Routes.DISCOVER) {
                DiscoverScreen(onEvent = openEvent, onPost = { nav.navigate(Routes.post()) })
            }
            composable(Routes.FOLLOWING) {
                FollowingScreen(onEvent = openEvent, onOrg = openOrg, onBrowseOrgs = { nav.navigate(Routes.ORGS) })
            }
            composable(Routes.SAVED) {
                SavedScreen(onEvent = openEvent, onDiscover = { nav.switchTab(Routes.DISCOVER) })
            }
            composable(Routes.INBOX) {
                InboxScreen(onEvent = openEvent, onFriends = { nav.navigate(Routes.FRIENDS) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onOrg = openOrg,
                    onCreateOrg = { nav.navigate(Routes.CREATE_ORG) },
                    onBrowseOrgs = { nav.navigate(Routes.ORGS) },
                    onFriends = { nav.navigate(Routes.FRIENDS) },
                )
            }
            composable(
                Routes.EVENT,
                arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
                deepLinks = listOf(navDeepLink { uriPattern = "thescene://event/{eventId}" }),
            ) { entry ->
                EventDetailScreen(
                    eventId = entry.arguments?.getString("eventId").orEmpty(),
                    onBack = back,
                    onOrg = openOrg,
                    onFriends = { nav.navigate(Routes.FRIENDS) },
                )
            }
            composable(Routes.ORG, arguments = listOf(navArgument("orgId") { type = NavType.StringType })) { entry ->
                val orgId = entry.arguments?.getString("orgId").orEmpty()
                OrgScreen(orgId = orgId, onBack = back, onEvent = openEvent, onPost = { nav.navigate(Routes.post(orgId)) })
            }
            composable(Routes.ORGS) {
                OrgsBrowseScreen(onBack = back, onOrg = openOrg, onCreateOrg = { nav.navigate(Routes.CREATE_ORG) })
            }
            composable(
                Routes.POST,
                arguments = listOf(navArgument("orgId") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                PostEventScreen(
                    initialOrgId = entry.arguments?.getString("orgId"),
                    onBack = back,
                    onCreateOrg = { nav.navigate(Routes.CREATE_ORG) },
                    onPosted = { id ->
                        nav.navigate(Routes.event(id)) { popUpTo(Routes.POST) { inclusive = true } }
                    },
                )
            }
            composable(Routes.CREATE_ORG) {
                CreateOrgScreen(
                    onBack = back,
                    onCreated = { id ->
                        nav.navigate(Routes.org(id)) { popUpTo(Routes.CREATE_ORG) { inclusive = true } }
                    },
                )
            }
            composable(Routes.FRIENDS) {
                FriendsScreen(onBack = back)
            }
        }
    }
}
