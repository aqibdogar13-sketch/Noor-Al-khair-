package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.localization.AppLanguage
import com.example.localization.ArabicStrings
import com.example.localization.EnglishStrings
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.UserRole
import com.example.ui.components.formatFeedbackMessage
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateOrderScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrdersDashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NoorAlKhairTheme
import com.example.ui.viewmodel.MainViewModel

object NoorRoutes {
    const val ORDERS = "orders"
    const val CREATE_ORDER = "create_order"
    const val ORDER_DETAIL = "order_detail/{orderId}"
    const val SETTINGS = "settings"

    fun orderDetail(orderId: String) = "order_detail/$orderId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            NoorAlKhairApp(viewModel = viewModel)
        }
    }
}

@Composable
fun NoorAlKhairApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = uiState.settings.language
    val isArabic = language == AppLanguage.AR
    val strings = if (isArabic) ArabicStrings else EnglishStrings
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedback, language) {
        val fb = uiState.feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(formatFeedbackMessage(fb, strings))
        viewModel.clearFeedback()
    }

    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        NoorAlKhairTheme(
            darkTheme = uiState.settings.darkMode,
            isArabic = isArabic
        ) {
            if (uiState.isInitializing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (uiState.currentUser == null) {
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { padding ->
                    AuthScreen(
                        uiState = uiState,
                        onLogin = viewModel::login,
                        onQuickDemo = viewModel::quickDemoSignIn,
                        onRegister = viewModel::register,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onConnectionModeChange = viewModel::setConnectionMode,
                        onSaveBaseUrl = viewModel::saveApiBaseUrl,
                        onCheckHealth = viewModel::checkServerHealth,
                        modifier = Modifier.padding(padding)
                    )
                }
            } else {
                val user = uiState.currentUser!!
                val navController = rememberNavController()
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                val showBottomBar = currentRoute == NoorRoutes.ORDERS ||
                    currentRoute == NoorRoutes.CREATE_ORDER ||
                    currentRoute == NoorRoutes.SETTINGS

                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = currentRoute == NoorRoutes.ORDERS,
                                    onClick = {
                                        navController.navigate(NoorRoutes.ORDERS) {
                                            popUpTo(NoorRoutes.ORDERS) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = {
                                        val icon = when {
                                            user.role == UserRole.DRIVER && currentRoute == NoorRoutes.ORDERS -> Icons.Filled.LocalShipping
                                            user.role == UserRole.DRIVER -> Icons.Outlined.LocalShipping
                                            currentRoute == NoorRoutes.ORDERS -> Icons.Filled.Inventory2
                                            else -> Icons.Outlined.Inventory2
                                        }
                                        Icon(icon, contentDescription = null)
                                    },
                                    label = {
                                        Text(
                                            when (user.role) {
                                                UserRole.ADMIN -> strings.navAdmin
                                                UserRole.DRIVER -> strings.navDeliveries
                                                UserRole.CUSTOMER -> strings.navOrders
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_orders_tab")
                                )

                                if (user.role == UserRole.CUSTOMER || user.role == UserRole.ADMIN) {
                                    NavigationBarItem(
                                        selected = currentRoute == NoorRoutes.CREATE_ORDER,
                                        onClick = {
                                            navController.navigate(NoorRoutes.CREATE_ORDER) {
                                                launchSingleTop = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                if (currentRoute == NoorRoutes.CREATE_ORDER) Icons.Filled.AddBox else Icons.Outlined.AddBox,
                                                contentDescription = null
                                            )
                                        },
                                        label = { Text(strings.navBook) },
                                        modifier = Modifier.testTag("nav_book_tab")
                                    )
                                }

                                NavigationBarItem(
                                    selected = currentRoute == NoorRoutes.SETTINGS,
                                    onClick = {
                                        navController.navigate(NoorRoutes.SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (currentRoute == NoorRoutes.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(strings.navSettings) },
                                    modifier = Modifier.testTag("nav_settings_tab")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = NoorRoutes.ORDERS,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(NoorRoutes.ORDERS) {
                            OrdersDashboardScreen(
                                uiState = uiState,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onRefresh = viewModel::refreshOrders,
                                onSearchChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setStatusFilter,
                                onOrderClick = { orderId ->
                                    navController.navigate(NoorRoutes.orderDetail(orderId))
                                },
                                onBookParcelClick = {
                                    navController.navigate(NoorRoutes.CREATE_ORDER)
                                }
                            )
                        }

                        composable(NoorRoutes.CREATE_ORDER) {
                            CreateOrderScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onSubmit = { input ->
                                    viewModel.createOrder(input) { newOrderId ->
                                        navController.navigate(NoorRoutes.orderDetail(newOrderId)) {
                                            popUpTo(NoorRoutes.ORDERS)
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = NoorRoutes.ORDER_DETAIL,
                            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                        ) { entry ->
                            val orderId = entry.arguments?.getString("orderId").orEmpty()
                            val order by viewModel.observeOrderDetail(orderId)
                                .collectAsStateWithLifecycle()

                            OrderDetailScreen(
                                order = order,
                                currentUser = user,
                                drivers = uiState.drivers,
                                isBusy = uiState.isBusy,
                                onBack = { navController.popBackStack() },
                                onAssignDriver = { driverId ->
                                    viewModel.assignDriver(orderId, driverId)
                                },
                                onUpdateStatus = { newStatus ->
                                    viewModel.updateOrderStatus(orderId, newStatus)
                                },
                                onVerifyOtp = { otp ->
                                    viewModel.verifyDeliveryOtp(orderId, otp)
                                }
                            )
                        }

                        composable(NoorRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onDarkModeChange = viewModel::setDarkMode,
                                onConnectionModeChange = viewModel::setConnectionMode,
                                onSaveBaseUrl = viewModel::saveApiBaseUrl,
                                onCheckHealth = viewModel::checkServerHealth,
                                onResetSandbox = viewModel::resetSandboxData,
                                onSignOut = viewModel::logout
                            )
                        }
                    }
                }
            }
        }
    }
}
