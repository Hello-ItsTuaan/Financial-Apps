package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOut
import com.example.data.model.DarkThemeMode
import com.example.data.model.FinanceTransaction
import com.example.data.model.safeEnumValueOf
import com.example.data.repository.FinanceRepository
import com.example.ui.components.AddTransactionSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ToolDestination
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.state.AiCoachViewModel
import com.example.ui.state.FinanceUiState
import com.example.ui.state.FinanceViewModel
import com.example.ui.theme.SoChiTieuTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check before Compose UI or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Tổng quan", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TRANSACTIONS("Giao dịch", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BUDGETS("Ngân sách", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    ANALYTICS("Thống kê", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    TOOLS("Công cụ", Icons.Rounded.GridView, Icons.Outlined.GridView)
}

@Composable
private fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        SoChiTieuTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                AuthScreen(onAuthSuccess = {})
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAppShell(
                currentUserId = uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val financeViewModel: FinanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FinanceViewModel(FinanceRepository(db), currentUserId)
            }
        }
    )

    val aiViewModel: AiCoachViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { AiCoachViewModel() }
        }
    )

    val uiState by financeViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(financeViewModel) {
        financeViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val darkOverride = (uiState as? FinanceUiState.Ready)?.data?.profile?.darkThemeMode
    val isDark = when (safeEnumValueOf(darkOverride, DarkThemeMode.SYSTEM)) {
        DarkThemeMode.LIGHT -> false
        DarkThemeMode.DARK -> true
        DarkThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var activeToolSubScreen by remember { mutableStateOf(ToolDestination.HUB) }
    var showAddSheet by remember { mutableStateOf(false) }

    SoChiTieuTheme(darkTheme = isDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (uiState is FinanceUiState.Ready) {
                        FloatingActionButton(
                            onClick = { showAddSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_transaction")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ghi giao dịch mới")
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab != MainTab.TOOLS) {
                                            activeToolSubScreen = ToolDestination.HUB
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                    if (useRail) {
                        NavigationRail {
                            Spacer(modifier = Modifier.height(12.dp))
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab != MainTab.TOOLS) {
                                            activeToolSubScreen = ToolDestination.HUB
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 900.dp)
                                .fillMaxSize()
                        ) {
                            when (val state = uiState) {
                                is FinanceUiState.Loading -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                                    ) {
                                        CircularProgressIndicator()
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("Đang đồng bộ sổ chi tiêu...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                                is FinanceUiState.Error -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                                    ) {
                                        Text(
                                            text = "Không thể tải dữ liệu",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                                is FinanceUiState.Ready -> {
                                    val data = state.data
                                    when (currentTab) {
                                        MainTab.HOME -> HomeScreen(
                                            data = data,
                                            onTogglePrivacy = { financeViewModel.togglePrivacyMode(data.profile.privacyMode) },
                                            onQuickTemplateClick = { tpl ->
                                                financeViewModel.addTransaction(
                                                    FinanceTransaction(
                                                        txType = tpl.txType,
                                                        originalAmount = tpl.amountInVnd,
                                                        currencyCode = "VND",
                                                        exchangeRateToVnd = 1.0,
                                                        amountInVnd = tpl.amountInVnd,
                                                        walletId = tpl.walletId,
                                                        categoryId = tpl.categoryId,
                                                        subcategory = tpl.subcategory,
                                                        note = tpl.title,
                                                        occurredAtEpochMs = System.currentTimeMillis()
                                                    ),
                                                    data.wallets
                                                )
                                            },
                                            onPayBill = { bill ->
                                                financeViewModel.payRecurringBill(
                                                    bill,
                                                    data.profile.exchangeRates,
                                                    data.wallets
                                                )
                                            },
                                            onOpenAddTransaction = { showAddSheet = true },
                                            onOpenAnalytics = { currentTab = MainTab.ANALYTICS },
                                            onOpenAiCoach = {
                                                currentTab = MainTab.TOOLS
                                                activeToolSubScreen = ToolDestination.AI_COACH
                                            },
                                            onOpenTransactions = { currentTab = MainTab.TRANSACTIONS }
                                        )

                                        MainTab.TRANSACTIONS -> TransactionsScreen(
                                            data = data,
                                            onUpdateFilter = financeViewModel::updateFilter,
                                            onClearFilter = financeViewModel::clearFilter,
                                            onDeleteTransaction = { tx ->
                                                financeViewModel.deleteTransaction(tx, data.wallets)
                                            },
                                            onStatusMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )

                                        MainTab.BUDGETS -> BudgetsScreen(
                                            data = data,
                                            onSetBudgetMode = financeViewModel::setBudgetMode,
                                            onSaveBudget = financeViewModel::saveBudget,
                                            onDeleteBudget = financeViewModel::deleteBudget,
                                            onSetIncomeTarget = financeViewModel::setMonthlyIncomeTarget,
                                            onIncrementNoSpend = {
                                                financeViewModel.incrementNoSpendStreak(data.profile.noSpendStreak)
                                            },
                                            onResetNoSpend = financeViewModel::resetNoSpendStreak,
                                            onAddCoolingItem = financeViewModel::addCoolingItem,
                                            onResolveCoolingItem = financeViewModel::resolveCoolingItem
                                        )

                                        MainTab.ANALYTICS -> AnalyticsScreen(
                                            data = data,
                                            onSelectPreset = financeViewModel::setTimePreset,
                                            onSelectMonthKey = financeViewModel::setSelectedMonthKey
                                        )

                                        MainTab.TOOLS -> ToolsHubScreen(
                                            data = data,
                                            activeSubScreen = activeToolSubScreen,
                                            onNavigateSubScreen = { activeToolSubScreen = it },
                                            aiViewModel = aiViewModel,
                                            userEmail = userEmail,
                                            onSaveWallet = financeViewModel::saveWallet,
                                            onDeleteWallet = financeViewModel::deleteWallet,
                                            onUpdateRates = financeViewModel::updateExchangeRates,
                                            onSaveBill = financeViewModel::saveRecurringBill,
                                            onPayBill = { bill ->
                                                financeViewModel.payRecurringBill(
                                                    bill,
                                                    data.profile.exchangeRates,
                                                    data.wallets
                                                )
                                            },
                                            onDeleteBill = financeViewModel::deleteRecurringBill,
                                            onAddDebt = financeViewModel::addDebt,
                                            onPayDebt = financeViewModel::recordDebtPayment,
                                            onDeleteDebt = financeViewModel::deleteDebt,
                                            onAddGoal = financeViewModel::addGoal,
                                            onContributeGoal = financeViewModel::contributeGoal,
                                            onDeleteGoal = financeViewModel::deleteGoal,
                                            onSaveCategory = financeViewModel::saveCategory,
                                            onTogglePrivacy = { financeViewModel.togglePrivacyMode(data.profile.privacyMode) },
                                            onSelectTheme = financeViewModel::setDarkThemeMode,
                                            onSignOut = {
                                                signOut(credentialManager, scope)
                                            },
                                            onStatusMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }

                                    if (showAddSheet) {
                                        AddTransactionSheet(
                                            wallets = data.wallets,
                                            categories = data.categories,
                                            exchangeRates = data.profile.exchangeRates,
                                            defaultCurrency = data.profile.defaultCurrency,
                                            aiViewModel = aiViewModel,
                                            onDismiss = { showAddSheet = false },
                                            onSave = { tx ->
                                                financeViewModel.addTransaction(tx, data.wallets)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
