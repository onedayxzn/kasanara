package com.kasanara.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kasanara.app.ui.KasanaraViewModel
import com.kasanara.app.ui.screens.BackupSyncScreen
import com.kasanara.app.ui.screens.BudgetsScreen
import com.kasanara.app.ui.screens.DashboardScreen
import com.kasanara.app.ui.screens.NotificationsDropdown
import com.kasanara.app.ui.screens.TransactionsScreen
import com.kasanara.app.ui.screens.WalletsScreen
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.KasanaraTheme
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight

class MainActivity : ComponentActivity() {
    private val vm: KasanaraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent?.data?.let { vm.handleOAuthUri(it) }
        setContent {
            KasanaraTheme {
                KasanaraApp(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let { vm.handleOAuthUri(it) }
    }
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

@Composable
private fun KasanaraApp(vm: KasanaraViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "dashboard"
    val upcomingBills by vm.upcomingBills.collectAsStateWithLifecycle()
    val groupedBudgets by vm.groupedBudgets.collectAsStateWithLifecycle()
    val debtViews by vm.debtViews.collectAsStateWithLifecycle()
    val alertCount = remember(upcomingBills, groupedBudgets, debtViews) {
        upcomingBills.count { it.daysLeft <= 7 } +
            groupedBudgets.count { it.totalPercentage >= 80 || it.totalRemaining < 0 || it.unallocatedSpent > 0 } +
            debtViews.count { it.debt.status != "paid" && it.daysLeft != null && it.daysLeft <= 7 }
    }
    val context = LocalContext.current
    var showNotifications by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val requestNotifPerm = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val tabs = listOf(
        NavTab("dashboard", "Home", Icons.Default.Dashboard),
        NavTab("wallets", "Dompet", Icons.Default.Wallet),
        NavTab("transactions", "Catat", Icons.Default.SwapHoriz),
        NavTab("budgets", "Budget", Icons.Default.PieChart),
        NavTab("backup", "Sheets", Icons.Default.Backup)
    )
    val sheetsCfg by vm.sheetsConfig.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Washi,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WashiLight)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(Vermilion, RoundedCornerShape(6.dp))
                                .border(1.dp, Sumi, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Washi, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Kasanara", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Sumi)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clickable { showNotifications = true }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Washi, RoundedCornerShape(8.dp))
                                    .border(1.5.dp, Sumi, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Pemberitahuan", tint = Sumi, modifier = Modifier.size(17.dp))
                            }
                            if (alertCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .size(17.dp)
                                        .background(Vermilion, CircleShape)
                                        .border(1.dp, Sumi, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$alertCount", fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Washi)
                                }
                            }
                            NotificationsDropdown(
                                expanded = showNotifications,
                                vm = vm,
                                onDismiss = { showNotifications = false },
                                onOpenBillsTab = { navController.navigate("budgets?tab=bills") { launchSingleTop = true } },
                                onOpenBudgetsTab = { navController.navigate("budgets?tab=budgets") { launchSingleTop = true } },
                                onOpenDebtsTab = { navController.navigate("wallets?tab=debts") { launchSingleTop = true } }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(Washi, RoundedCornerShape(8.dp))
                                .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                if (sheetsCfg.isConnected) "Sheets" else "Offline",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Prussian
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 2.dp, color = Sumi)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Prussian)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 2.dp, color = Sumi)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    tabs.forEach { tab ->
                        val active = currentRoute.startsWith(tab.route)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    navController.navigate(tab.route) {
                                        popUpTo("dashboard") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                tint = if (active) Vermilion else Washi.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                tab.label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) Vermilion else Washi.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(navController = navController, startDestination = "dashboard") {
                composable("dashboard") {
                    DashboardScreen(
                        vm = vm,
                        onNavigateBills = { navController.navigate("budgets?tab=bills") { launchSingleTop = true } },
                        onNavigateWallets = { navController.navigate("wallets?tab=wallets") { launchSingleTop = true } },
                        onNavigateBudgets = { navController.navigate("budgets?tab=budgets") { launchSingleTop = true } },
                        onNavigateDebts = { navController.navigate("wallets?tab=debts") { launchSingleTop = true } }
                    )
                }
                composable(
                    route = "wallets?tab={tab}",
                    arguments = listOf(navArgument("tab") { type = NavType.StringType; defaultValue = "wallets" })
                ) { entry ->
                    val tab = entry.arguments?.getString("tab") ?: "wallets"
                    WalletsScreen(vm = vm, initialTab = tab)
                }
                composable("transactions") { TransactionsScreen(vm) }
                composable(
                    route = "budgets?tab={tab}",
                    arguments = listOf(navArgument("tab") { type = NavType.StringType; defaultValue = "budgets" })
                ) { entry ->
                    val tab = entry.arguments?.getString("tab") ?: "budgets"
                    BudgetsScreen(vm = vm, initialTab = tab, onRequestNotificationPermission = requestNotifPerm)
                }
                composable("backup") { BackupSyncScreen(vm) }
            }
        }
    }
}
