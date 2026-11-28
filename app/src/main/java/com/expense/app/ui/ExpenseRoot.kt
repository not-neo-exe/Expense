package com.expense.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.expense.app.di.AppContainer
import com.expense.app.domain.util.Dates
import com.expense.app.ui.screens.expense.ExpenseFormScreen
import com.expense.app.ui.screens.history.HistoryScreen
import com.expense.app.ui.screens.home.HomeScreen
import com.expense.app.ui.screens.pdf.PdfPreviewScreen
import com.expense.app.ui.screens.reports.ReportsScreen
import com.expense.app.ui.screens.settings.AboutScreen
import com.expense.app.ui.screens.settings.ManageCategoriesScreen
import com.expense.app.ui.screens.settings.ManagePaymentMethodsScreen
import com.expense.app.ui.screens.settings.SettingsScreen
import com.expense.app.ui.theme.Background
import com.expense.app.ui.theme.BlueTint
import com.expense.app.ui.theme.DarkBlue
import com.expense.app.ui.theme.SurfaceWhite
import com.expense.app.ui.theme.TextPrimary
import com.expense.app.ui.theme.TextSecondary
import java.time.YearMonth

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val EXPENSE = "expense?expenseId={expenseId}"
    const val MANAGE_CATEGORIES = "manageCategories"
    const val MANAGE_PAYMENT_METHODS = "managePaymentMethods"
    const val ABOUT = "about"
    const val PDF_PREVIEW = "pdfPreview/{month}"

    val topLevel: Set<String> = setOf(HOME, HISTORY, REPORTS, SETTINGS)

    fun newExpense(): String = "expense"

    fun editExpense(id: Long): String = "expense?expenseId=$id"

    fun pdfPreview(month: YearMonth): String = "pdfPreview/${Dates.monthKey(month)}"
}

private data class Tab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab(Routes.HISTORY, "History", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    Tab(Routes.REPORTS, "Reports", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    Tab(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun ExpenseRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == null || currentRoute in Routes.topLevel
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(container) {
        container.messenger.messages.collect { message ->
            snackbarHostState.showSnackbar(message.text)
        }
    }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = TextPrimary,
                    contentColor = Color.White,
                    actionColor = Color.White,
                    dismissActionContentColor = Color.White.copy(alpha = 0.8f),
                    shape = MaterialTheme.shapes.small,
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                ExpenseBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { route -> navigateToTab(navController, route) },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    container = container,
                    onAddExpense = { navController.navigate(Routes.newExpense()) },
                    onEditExpense = { id -> navController.navigate(Routes.editExpense(id)) },
                    onViewHistory = { navigateToTab(navController, Routes.HISTORY) },
                    onViewReports = { navigateToTab(navController, Routes.REPORTS) },
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    container = container,
                    onAddExpense = { navController.navigate(Routes.newExpense()) },
                    onEditExpense = { id -> navController.navigate(Routes.editExpense(id)) },
                )
            }
            composable(Routes.REPORTS) {
                ReportsScreen(
                    container = container,
                    onOpenPdf = { month -> navController.navigate(Routes.pdfPreview(month)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    container = container,
                    onManageCategories = {
                        navController.navigate(Routes.MANAGE_CATEGORIES)
                    },
                    onManagePaymentMethods = {
                        navController.navigate(Routes.MANAGE_PAYMENT_METHODS)
                    },
                    onAbout = { navController.navigate(Routes.ABOUT) },
                )
            }
            composable(
                route = Routes.EXPENSE,
                arguments = listOf(
                    navArgument("expenseId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                ExpenseFormScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                    onSaved = { isEditing ->
                        if (isEditing) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
            composable(Routes.MANAGE_CATEGORIES) {
                ManageCategoriesScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.MANAGE_PAYMENT_METHODS) {
                ManagePaymentMethodsScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.PDF_PREVIEW,
                arguments = listOf(navArgument("month") { type = NavType.StringType }),
            ) {
                PdfPreviewScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun ExpenseBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
) {
    NavigationBar(
        containerColor = SurfaceWhite,
        tonalElevation = 0.dp,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                    )
                },
                label = {
                    Text(tab.label, style = MaterialTheme.typography.labelSmall)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DarkBlue,
                    selectedTextColor = DarkBlue,
                    indicatorColor = BlueTint,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}

private fun navigateToTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
