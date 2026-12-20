package com.mowasalah.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mowasalah.app.MowasalahApp
import com.mowasalah.app.ui.auth.AuthViewModel
import com.mowasalah.app.ui.auth.DriverGateScreen
import com.mowasalah.app.ui.auth.ForgotScreen
import com.mowasalah.app.ui.auth.Gate
import com.mowasalah.app.ui.auth.LoginScreen
import com.mowasalah.app.ui.auth.SetupScreen
import com.mowasalah.app.ui.auth.SignUpScreen
import com.mowasalah.app.ui.auth.SplashScreen
import com.mowasalah.app.ui.driver.DriverAlertsScreen
import com.mowasalah.app.ui.driver.DriverHomeScreen
import com.mowasalah.app.ui.driver.DriverProfileScreen
import com.mowasalah.app.ui.driver.QrBoardScreen
import com.mowasalah.app.ui.driver.ReportsScreen
import com.mowasalah.app.ui.driver.SeatMapScreen
import com.mowasalah.app.ui.driver.TripSummaryScreen
import com.mowasalah.app.ui.passenger.HelpScreen
import com.mowasalah.app.ui.passenger.HistoryScreen
import com.mowasalah.app.ui.passenger.NotificationsScreen
import com.mowasalah.app.ui.passenger.PassengerHomeScreen
import com.mowasalah.app.ui.passenger.PaymentScreen
import com.mowasalah.app.ui.passenger.ProfileScreen
import com.mowasalah.app.ui.passenger.ScanScreen
import com.mowasalah.app.ui.theme.AppSurface

private object Routes {
    const val Login = "login"
    const val SignUp = "signup"
    const val Forgot = "forgot"
    const val Home = "home"
    const val Scan = "scan"
    const val History = "history"
    const val Profile = "profile"
    const val Seats = "seats"
    const val Reports = "reports"
    const val Qr = "qr"
    const val Alerts = "alerts"
    const val Payment = "payment/{sessionId}"
    const val Summary = "summary/{tripId}"
    const val Help = "help/{page}"
    fun payment(id: String) = "payment/$id"
    fun summary(id: String) = "summary/$id"
    fun help(page: String) = "help/$page"
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as MowasalahApp
    if (!app.firebaseReady) {
        SetupScreen()
        return
    }
    val auth = mowasalahViewModel { AuthViewModel(it) }
    val gate by auth.gate.collectAsState()
    val biometric by auth.biometricEnabled.collectAsState()
    val unlocked by auth.unlocked.collectAsState()
    val activity = context as FragmentActivity
    when (val current = gate) {
        Gate.Loading -> SplashScreen()
        Gate.SignedOut -> AuthGraph(auth)
        is Gate.MissingProfile -> DriverGateScreen(
            "تعذر تحميل الحساب",
            "حساب الدخول موجود لكن بياناته غير مكتملة في Firestore.",
            auth::signOut,
        )
        is Gate.DriverPending -> DriverGateScreen(
            "بانتظار موافقة المسؤول",
            "حساب السائق لا يستطيع بدء رحلة حتى يغيّر المسؤول approvalStatus إلى approved من لوحة Firebase. لا يمكن للحساب الموافقة على نفسه.",
            auth::signOut,
        )
        is Gate.DriverRejected -> DriverGateScreen(
            "تم رفض حساب السائق",
            "لا يمكنك بدء رحلة. إذا كان هذا خطأ، راجع المسؤول.",
            auth::signOut,
        )
        is Gate.Passenger, is Gate.Driver -> {
            val locked = biometric && !unlocked
            if (locked) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("التطبيق مقفل", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
                    PrimaryButton("فتح بالبصمة", {
                        activity.promptBiometric(auth::unlock) { }
                    })
                    PrimaryButton("تسجيل الخروج", auth::signOut)
                }
            } else if (current is Gate.Passenger) {
                PassengerGraph(
                    onLogout = auth::signOut,
                    biometric = biometric,
                    onBiometric = { enable ->
                        if (enable) activity.promptBiometric({ auth.setBiometric(true); auth.unlock() }) { }
                        else auth.setBiometric(false)
                    },
                )
            } else {
                DriverGraph(
                    onLogout = auth::signOut,
                    biometric = biometric,
                    onBiometric = { enable ->
                        if (enable) activity.promptBiometric({ auth.setBiometric(true); auth.unlock() }) { }
                        else auth.setBiometric(false)
                    },
                )
            }
        }
    }
}

@Composable
private fun AuthGraph(auth: AuthViewModel) {
    val nav = rememberNavController()
    NavHost(nav, Routes.Login) {
        composable(Routes.Login) {
            LoginScreen(auth, { nav.navigate(Routes.SignUp) }, { nav.navigate(Routes.Forgot) })
        }
        composable(Routes.SignUp) {
            SignUpScreen(auth) { nav.popBackStack() }
        }
        composable(Routes.Forgot) {
            ForgotScreen(auth) { nav.popBackStack() }
        }
    }
}

@Composable
private fun PassengerGraph(onLogout: () -> Unit, biometric: Boolean, onBiometric: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tabs = listOf(
        NavItem(Routes.Home, "الرئيسية", Icons.Filled.Home),
        NavItem(Routes.Scan, "مسح", Icons.Filled.QrCode),
        NavItem(Routes.History, "السجل", Icons.Filled.Schedule),
        NavItem(Routes.Profile, "حسابي", Icons.Filled.Person),
    )
    val showBar = route in tabs.map { it.route } || route?.startsWith("payment") == true
    Scaffold(containerColor = AppSurface, bottomBar = {
        if (showBar) BottomPill(tabs, route?.substringBefore("/"), nav::selectTab)
    }) { padding ->
        NavHost(nav, Routes.Home, Modifier.padding(padding)) {
            composable(Routes.Home) {
                PassengerHomeScreen(
                    onScan = { nav.selectTab(Routes.Scan) },
                    onResume = { nav.navigate(Routes.payment(it)) },
                    onNotifications = { nav.navigate(Routes.Alerts) },
                )
            }
            composable(Routes.Scan) { ScanScreen { nav.navigate(Routes.payment(it)) } }
            composable(Routes.History) { HistoryScreen() }
            composable(Routes.Profile) {
                ProfileScreen(onLogout, { nav.navigate(Routes.Alerts) }, { nav.navigate(Routes.help(it)) }, biometric, onBiometric)
            }
            composable(Routes.Alerts) { NotificationsScreen { nav.popBackStack() } }
            composable(Routes.Help, listOf(navArgument("page") { type = NavType.StringType })) { entry ->
                HelpScreen(entry.arguments?.getString("page").orEmpty()) { nav.popBackStack() }
            }
            composable(Routes.Payment, listOf(navArgument("sessionId") { type = NavType.StringType })) { entry ->
                PaymentScreen(entry.arguments?.getString("sessionId").orEmpty()) {
                    nav.navigate(Routes.Home) { popUpTo(Routes.Home) { inclusive = true } }
                }
            }
        }
    }
}

@Composable
private fun DriverGraph(onLogout: () -> Unit, biometric: Boolean, onBiometric: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tabs = listOf(
        NavItem(Routes.Home, "الرئيسية", Icons.Filled.Home),
        NavItem(Routes.Seats, "المقاعد", Icons.Filled.DirectionsBus),
        NavItem(Routes.Reports, "التقارير", Icons.Filled.BarChart),
        NavItem(Routes.Profile, "حسابي", Icons.Filled.Person),
    )
    val showBar = route in tabs.map { it.route }
    Scaffold(containerColor = AppSurface, bottomBar = {
        if (showBar) BottomPill(tabs, route, nav::selectTab)
    }) { padding ->
        NavHost(nav, Routes.Home, Modifier.padding(padding)) {
            composable(Routes.Home) {
                DriverHomeScreen(
                    onSeats = { nav.selectTab(Routes.Seats) },
                    onSummary = { nav.navigate(Routes.summary(it)) },
                    onNotifications = { nav.navigate(Routes.Alerts) },
                )
            }
            composable(Routes.Seats) { SeatMapScreen { nav.navigate(Routes.Qr) } }
            composable(Routes.Reports) { ReportsScreen() }
            composable(Routes.Profile) { DriverProfileScreen(onLogout, { nav.navigate(Routes.help(it)) }, biometric, onBiometric) }
            composable(Routes.Qr) { QrBoardScreen { nav.popBackStack() } }
            composable(Routes.Alerts) { DriverAlertsScreen { nav.popBackStack() } }
            composable(Routes.Help, listOf(navArgument("page") { type = NavType.StringType })) { entry ->
                HelpScreen(entry.arguments?.getString("page").orEmpty()) { nav.popBackStack() }
            }
            composable(Routes.Summary, listOf(navArgument("tripId") { type = NavType.StringType })) { entry ->
                TripSummaryScreen(entry.arguments?.getString("tripId").orEmpty()) {
                    nav.navigate(Routes.Home) { popUpTo(Routes.Home) { inclusive = true } }
                }
            }
        }
    }
}

private fun androidx.navigation.NavHostController.selectTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
