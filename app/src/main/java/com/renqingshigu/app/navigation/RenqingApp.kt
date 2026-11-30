package com.renqingshigu.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.feature.entry.EntryScreen
import com.renqingshigu.app.feature.events.EventCreateScreen
import com.renqingshigu.app.feature.events.EventDetailScreen
import com.renqingshigu.app.feature.events.EventsScreen
import com.renqingshigu.app.feature.home.HomeScreen
import com.renqingshigu.app.feature.people.PeopleScreen
import com.renqingshigu.app.feature.people.PersonCreateScreen
import com.renqingshigu.app.feature.people.PersonDetailScreen
import com.renqingshigu.app.feature.search.SearchScreen
import com.renqingshigu.app.feature.settings.BackupScreen
import com.renqingshigu.app.feature.settings.PermissionsScreen
import com.renqingshigu.app.feature.settings.SettingsScreen
import com.renqingshigu.app.feature.stats.StatsScreen
import com.renqingshigu.app.feature.trash.TrashScreen

@Composable
fun RenqingApp(
    initialEventId: String? = null,
    onInitialEventHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != null && currentRoute in AppRoutes.TOP_LEVEL_ROUTES

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopLevelDestination.HOME.route) {
                HomeScreen(
                    onSearch = { navController.navigate(AppRoutes.SEARCH) },
                    onOpenEvent = { eventId ->
                        navController.navigate(AppRoutes.eventDetail(eventId))
                    },
                    onOpenPerson = { personId ->
                        navController.navigate(AppRoutes.personDetail(personId))
                    },
                    onOpenEntry = { eventId ->
                        navController.navigate(AppRoutes.entry(eventId))
                    },
                    onCreateEvent = { direction ->
                        navController.navigate(AppRoutes.eventCreate(direction))
                    },
                    onOpenStats = {
                        navController.navigate(TopLevelDestination.STATS.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(TopLevelDestination.EVENTS.route) {
                EventsScreen(
                    onEventClick = { eventId ->
                        navController.navigate(AppRoutes.eventDetail(eventId))
                    },
                    onCreateEvent = {
                        navController.navigate(AppRoutes.eventCreate())
                    }
                )
            }
            composable(
                route = AppRoutes.EVENT_DETAIL,
                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
            ) { entry ->
                val eventId = entry.arguments?.getString("eventId").orEmpty()
                EventDetailScreen(
                    eventId = eventId,
                    onBack = { navController.popBackStack() },
                    onContinue = {
                        navController.navigate(AppRoutes.entry(eventId))
                    }
                )
            }
            composable(
                route = AppRoutes.EVENT_CREATE,
                arguments = listOf(
                    navArgument("direction") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("personId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val direction = entry.arguments
                    ?.getString("direction")
                    ?.let(Direction::fromWire)
                val personId = entry.arguments?.getString("personId")
                EventCreateScreen(
                    initialDirection = direction ?: Direction.IN,
                    onBack = { navController.popBackStack() },
                    onSaved = { eventId ->
                        if (direction != null || personId != null) {
                            // 从收 / 送入口或人员详情新建：保存后直接开始录入。
                            navController.navigate(AppRoutes.entry(eventId, personId)) {
                                popUpTo(AppRoutes.EVENT_CREATE) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(TopLevelDestination.PEOPLE.route) {
                PeopleScreen(
                    onPersonClick = { personId ->
                        navController.navigate(AppRoutes.personDetail(personId))
                    },
                    onCreatePerson = {
                        navController.navigate(AppRoutes.PERSON_CREATE)
                    }
                )
            }
            composable(
                route = AppRoutes.PERSON_DETAIL,
                arguments = listOf(navArgument("personId") { type = NavType.StringType })
            ) { entry ->
                val personId = entry.arguments?.getString("personId").orEmpty()
                PersonDetailScreen(
                    personId = personId,
                    onBack = { navController.popBackStack() },
                    onAddEntry = { selectedEventId ->
                        navController.navigate(AppRoutes.entry(selectedEventId, personId))
                    },
                    onCreateEvent = {
                        navController.navigate(AppRoutes.eventCreate(personId = personId))
                    }
                )
            }
            composable(AppRoutes.PERSON_CREATE) {
                PersonCreateScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = AppRoutes.ENTRY,
                arguments = listOf(
                    navArgument("eventId") { type = NavType.StringType },
                    navArgument("personId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                EntryScreen(
                    eventId = entry.arguments?.getString("eventId").orEmpty(),
                    personId = entry.arguments?.getString("personId"),
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.SEARCH) {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPerson = { personId ->
                        navController.navigate(AppRoutes.personDetail(personId))
                    },
                    onOpenEvent = { eventId ->
                        navController.navigate(AppRoutes.eventDetail(eventId))
                    }
                )
            }

            composable(TopLevelDestination.STATS.route) {
                StatsScreen()
            }
            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen(
                    onOpenPermissions = {
                        navController.navigate(AppRoutes.PERMISSIONS)
                    },
                    onOpenBackup = {
                        navController.navigate(AppRoutes.BACKUP)
                    },
                    onOpenTrash = {
                        navController.navigate(AppRoutes.TRASH)
                    }
                )
            }
            composable(AppRoutes.PERMISSIONS) {
                PermissionsScreen(onBack = { navController.popBackStack() })
            }
            composable(AppRoutes.BACKUP) {
                BackupScreen(onBack = { navController.popBackStack() })
            }
            composable(AppRoutes.TRASH) {
                TrashScreen(onBack = { navController.popBackStack() })
            }
        }
    }

    LaunchedEffect(initialEventId) {
        if (!initialEventId.isNullOrBlank()) {
            // 通知进入后，返回键回到首页，而不是系统桌面或其他深层页面。
            navController.navigate(AppRoutes.eventDetail(initialEventId)) {
                popUpTo(TopLevelDestination.HOME.route) { inclusive = false }
                launchSingleTop = true
            }
            onInitialEventHandled()
        }
    }
}
