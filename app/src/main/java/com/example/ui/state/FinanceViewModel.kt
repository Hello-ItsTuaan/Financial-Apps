package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateTimeHelper
import com.example.data.model.Budget
import com.example.data.model.BudgetMode
import com.example.data.model.Category
import com.example.data.model.CoolingDecision
import com.example.data.model.CoolingItem
import com.example.data.model.DarkThemeMode
import com.example.data.model.DebtRecord
import com.example.data.model.QuickTemplate
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.FinanceTransaction
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.repository.FinanceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FinanceUiState {
    data object Loading : FinanceUiState
    data class Ready(val data: FinanceDashboardData) : FinanceUiState
    data class Error(val message: String) : FinanceUiState
}

enum class TxSortOrder(val label: String) {
    NEWEST("Mới nhất"),
    OLDEST("Cũ nhất"),
    HIGHEST("Số tiền cao nhất"),
    LOWEST("Số tiền thấp nhất")
}

data class TransactionFilter(
    val query: String = "",
    val txType: String? = null,
    val walletId: String? = null,
    val categoryId: String? = null,
    val tag: String? = null,
    val startEpochMs: Long? = null,
    val endEpochMs: Long? = null,
    val minAmountVnd: Double? = null,
    val maxAmountVnd: Double? = null,
    val sortOrder: TxSortOrder = TxSortOrder.NEWEST
)

data class FinanceDashboardData(
    val profile: UserProfile,
    val wallets: List<Wallet>,
    val categories: List<Category>,
    val transactions: List<FinanceTransaction>,
    val filteredTransactions: List<FinanceTransaction>,
    val budgets: List<Budget>,
    val bills: List<RecurringBill>,
    val debts: List<DebtRecord>,
    val goals: List<SavingsGoal>,
    val templates: List<QuickTemplate>,
    val wishlist: List<CoolingItem>,
    val analytics: AnalyticsSnapshot,
    val timePreset: TimeRangePreset,
    val selectedMonthKey: String,
    val customDateRange: Pair<Long, Long>?,
    val analyticsWalletId: String?,
    val filter: TransactionFilter
)

private data class CoreStreamsBundle(
    val profile: UserProfile?,
    val wallets: List<Wallet>,
    val categories: List<Category>,
    val transactions: List<FinanceTransaction>,
    val budgets: List<Budget>
)

private data class SecondaryStreamsBundle(
    val bills: List<RecurringBill>,
    val debts: List<DebtRecord>,
    val goals: List<SavingsGoal>,
    val templates: List<QuickTemplate>,
    val wishlist: List<CoolingItem>
)

private data class AnalyticsFilterBundle(
    val preset: TimeRangePreset,
    val monthKey: String,
    val customRange: Pair<Long, Long>?,
    val walletId: String?,
    val txFilter: TransactionFilter
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _timePreset = MutableStateFlow(TimeRangePreset.MONTH)
    val timePreset: StateFlow<TimeRangePreset> = _timePreset.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(DateTimeHelper.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _customDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customDateRange: StateFlow<Pair<Long, Long>?> = _customDateRange.asStateFlow()

    private val _analyticsWalletId = MutableStateFlow<String?>(null)
    val analyticsWalletId: StateFlow<String?> = _analyticsWalletId.asStateFlow()

    private val _filter = MutableStateFlow(TransactionFilter())
    val filter: StateFlow<TransactionFilter> = _filter.asStateFlow()

    private val _showGuideOverlay = MutableStateFlow(false)
    val showGuideOverlay: StateFlow<Boolean> = _showGuideOverlay.asStateFlow()

    private val _showLiveTour = MutableStateFlow(false)
    val showLiveTour: StateFlow<Boolean> = _showLiveTour.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            val seedRes = repository.ensureSeeded(currentUserId)
            seedRes.onFailure { err ->
                Log.e(TAG, "Failed to seed initial profile/wallets", err)
                _messages.tryEmit("Không thể khởi tạo dữ liệu mặc định: ${err.localizedMessage ?: "Lỗi kết nối"}")
            }
        }
    }

    fun openGuide() {
        _showGuideOverlay.value = true
    }

    fun dismissGuide() {
        _showGuideOverlay.value = false
    }

    fun startLiveTour() {
        _showGuideOverlay.value = false
        _showLiveTour.value = true
    }

    fun dismissLiveTour() {
        _showLiveTour.value = false
    }

    private val coreFlow: Flow<CoreStreamsBundle> = combine(
        repository.observeProfile(currentUserId),
        repository.observeWallets(currentUserId),
        repository.observeCategories(currentUserId),
        repository.observeTransactions(currentUserId),
        repository.observeBudgets(currentUserId)
    ) { profile, wallets, categories, txs, budgets ->
        CoreStreamsBundle(profile, wallets, categories, txs, budgets)
    }

    private val secondaryFlow: Flow<SecondaryStreamsBundle> = combine(
        repository.observeRecurringBills(currentUserId),
        repository.observeDebts(currentUserId),
        repository.observeGoals(currentUserId),
        repository.observeTemplates(currentUserId),
        repository.observeWishlist(currentUserId)
    ) { bills, debts, goals, templates, wishlist ->
        SecondaryStreamsBundle(bills, debts, goals, templates, wishlist)
    }

    private val analyticsFilterFlow: Flow<AnalyticsFilterBundle> = combine(
        _timePreset,
        _selectedMonthKey,
        _customDateRange,
        _analyticsWalletId,
        _filter
    ) { preset, monthKey, customRange, walletId, txFilter ->
        AnalyticsFilterBundle(preset, monthKey, customRange, walletId, txFilter)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        coreFlow,
        secondaryFlow,
        analyticsFilterFlow
    ) { core, secondary, af ->
        val profile = core.profile ?: UserProfile(userId = currentUserId)
        val filteredTxs = applyTransactionFilter(core.transactions, af.txFilter, core.categories)
        val analytics = AnalyticsEngine.compute(
            profile = profile,
            wallets = core.wallets,
            categories = core.categories,
            allTransactions = core.transactions,
            budgets = core.budgets,
            debts = secondary.debts,
            preset = af.preset,
            selectedMonthKey = af.monthKey,
            customStartMs = af.customRange?.first,
            customEndMs = af.customRange?.second,
            selectedWalletId = af.walletId
        )
        FinanceDashboardData(
            profile = profile,
            wallets = core.wallets,
            categories = core.categories,
            transactions = core.transactions,
            filteredTransactions = filteredTxs,
            budgets = core.budgets,
            bills = secondary.bills,
            debts = secondary.debts,
            goals = secondary.goals,
            templates = secondary.templates,
            wishlist = secondary.wishlist,
            analytics = analytics,
            timePreset = af.preset,
            selectedMonthKey = af.monthKey,
            customDateRange = af.customRange,
            analyticsWalletId = af.walletId,
            filter = af.txFilter
        )
    }
        .map<FinanceDashboardData, FinanceUiState> { FinanceUiState.Ready(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.e(TAG, "Error observing finance streams", rootError)
            emit(FinanceUiState.Error(rootError.localizedMessage ?: "Không thể tải dữ liệu tài chính"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FinanceUiState.Loading
        )

    private fun applyTransactionFilter(
        transactions: List<FinanceTransaction>,
        filter: TransactionFilter,
        categories: List<Category>
    ): List<FinanceTransaction> {
        val catNames = categories.associate { it.id to it.name }
        val q = filter.query.trim().lowercase()
        val matched = transactions.filter { tx ->
            val matchesQuery = q.isEmpty() ||
                tx.note.orEmpty().lowercase().contains(q) ||
                tx.merchant.orEmpty().lowercase().contains(q) ||
                tx.subcategory.orEmpty().lowercase().contains(q) ||
                catNames[tx.categoryId].orEmpty().lowercase().contains(q) ||
                tx.tags.any { it.lowercase().contains(q) }
            val matchesType = filter.txType == null || tx.txType == filter.txType
            val matchesWallet = filter.walletId == null || tx.walletId == filter.walletId || tx.toWalletId == filter.walletId
            val matchesCat = filter.categoryId == null || tx.categoryId == filter.categoryId ||
                tx.splitItems.any { it.categoryId == filter.categoryId }
            val matchesTag = filter.tag == null || tx.tags.contains(filter.tag)
            val matchesStart = filter.startEpochMs == null || tx.occurredAtEpochMs >= filter.startEpochMs
            val matchesEnd = filter.endEpochMs == null || tx.occurredAtEpochMs <= filter.endEpochMs
            val matchesMin = filter.minAmountVnd == null || tx.amountInVnd >= filter.minAmountVnd
            val matchesMax = filter.maxAmountVnd == null || tx.amountInVnd <= filter.maxAmountVnd
            matchesQuery && matchesType && matchesWallet && matchesCat && matchesTag &&
                matchesStart && matchesEnd && matchesMin && matchesMax
        }
        return when (filter.sortOrder) {
            TxSortOrder.NEWEST -> matched.sortedByDescending { it.occurredAtEpochMs }
            TxSortOrder.OLDEST -> matched.sortedBy { it.occurredAtEpochMs }
            TxSortOrder.HIGHEST -> matched.sortedByDescending { it.amountInVnd }
            TxSortOrder.LOWEST -> matched.sortedBy { it.amountInVnd }
        }
    }

    fun setTimePreset(preset: TimeRangePreset) {
        _timePreset.value = preset
    }

    fun setSelectedMonthKey(monthKey: String) {
        _selectedMonthKey.value = monthKey
    }

    fun setCustomDateRange(startMs: Long, endMs: Long) {
        _customDateRange.value = DateTimeHelper.startOfDayMs(startMs) to DateTimeHelper.endOfDayMs(endMs)
        _timePreset.value = TimeRangePreset.CUSTOM
    }

    fun setAnalyticsWalletId(walletId: String?) {
        _analyticsWalletId.value = walletId
    }

    fun drillDownToTransactions(
        txType: String? = null,
        categoryId: String? = null,
        tag: String? = null,
        walletId: String? = null,
        startEpochMs: Long? = null,
        endEpochMs: Long? = null
    ) {
        _filter.value = TransactionFilter(
            txType = txType,
            categoryId = categoryId,
            tag = tag,
            walletId = walletId,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs
        )
    }

    fun updateFilter(transform: (TransactionFilter) -> TransactionFilter) {
        _filter.value = transform(_filter.value)
    }

    fun clearFilter() {
        _filter.value = TransactionFilter()
    }

    fun togglePrivacyMode(current: Boolean) = runAction("Đã cập nhật chế độ riêng tư") {
        repository.updateProfilePreferences(currentUserId, mapOf("privacyMode" to !current))
    }

    fun toggleLargeTextMode(current: Boolean) = runAction(
        if (!current) "Đã bật Chế độ Người lớn tuổi (Chữ to & Nút rõ)" else "Đã tắt Chế độ Người lớn tuổi"
    ) {
        repository.updateProfilePreferences(currentUserId, mapOf("largeTextMode" to !current))
    }

    fun updatePersonalProfile(
        displayName: String,
        avatarUri: String,
        incomeSources: List<String>,
        monthlyIncomeTarget: Double
    ) = runAction("Đã lưu thông tin cá nhân & nguồn thu") {
        repository.updatePersonalProfile(
            userId = currentUserId,
            displayName = displayName,
            avatarUri = avatarUri,
            incomeSources = incomeSources,
            monthlyIncomeTarget = monthlyIncomeTarget
        )
    }

    fun completeOnboarding(
        largeTextMode: Boolean,
        sources: List<FinanceRepository.OnboardingSourceInput>,
        customExpenseNames: List<String>,
        budgetLimits: Map<String, Double>
    ) = runAction("Đã hoàn tất thiết lập sổ chi tiêu") {
        repository.completeOnboarding(
            userId = currentUserId,
            largeTextMode = largeTextMode,
            sources = sources,
            customExpenseNames = customExpenseNames,
            budgetLimits = budgetLimits
        )
    }

    fun resetAllDataToClean() = runAction("Đã xóa sạch dữ liệu về 0 ₫") {
        repository.resetAllDataToClean(currentUserId)
    }

    fun setBudgetMode(mode: BudgetMode) = runAction("Đã chuyển chế độ ${mode.label}") {
        repository.updateProfilePreferences(currentUserId, mapOf("budgetMode" to mode.name))
    }

    fun setMonthlyIncomeTarget(amountVnd: Double) = runAction("Đã lưu thu nhập mục tiêu") {
        repository.updateProfilePreferences(currentUserId, mapOf("monthlyIncomeTarget" to amountVnd.coerceAtLeast(0.0)))
    }

    fun setDarkThemeMode(mode: DarkThemeMode) = runAction("Đã đổi giao diện ${mode.label}") {
        repository.updateProfilePreferences(currentUserId, mapOf("darkThemeMode" to mode.name))
    }

    fun incrementNoSpendStreak(currentStreak: Int) = runAction("Tuyệt vời! Đã ghi nhận 1 ngày không chi tiêu") {
        repository.updateProfilePreferences(currentUserId, mapOf("noSpendStreak" to (currentStreak + 1)))
    }

    fun resetNoSpendStreak() = runAction("Đã đặt lại chuỗi ngày No-Spend") {
        repository.updateProfilePreferences(currentUserId, mapOf("noSpendStreak" to 0))
    }

    fun updateExchangeRates(rates: Map<String, Double>) = runAction("Đã cập nhật tỷ giá quy đổi") {
        repository.updateProfilePreferences(currentUserId, mapOf("exchangeRates" to rates))
    }

    fun addTransaction(tx: FinanceTransaction, wallets: List<Wallet>) = runAction("Đã lưu giao dịch") {
        repository.addTransaction(currentUserId, tx, wallets.associateBy { it.id })
    }

    fun deleteTransaction(tx: FinanceTransaction, wallets: List<Wallet>) = runAction("Đã xóa giao dịch") {
        repository.deleteTransaction(currentUserId, tx, wallets.associateBy { it.id })
    }

    fun saveWallet(wallet: Wallet) = runAction("Đã lưu thông tin ví") {
        repository.saveWallet(currentUserId, wallet)
    }

    fun deleteWallet(walletId: String) = runAction("Đã xóa ví") {
        repository.deleteWallet(currentUserId, walletId)
    }

    fun saveCategory(category: Category) = runAction("Đã lưu danh mục") {
        repository.saveCategory(currentUserId, category)
    }

    fun saveBudget(budget: Budget) = runAction("Đã lưu ngân sách") {
        repository.saveBudget(currentUserId, budget)
    }

    fun deleteBudget(budgetId: String) = runAction("Đã xóa ngân sách") {
        repository.deleteBudget(currentUserId, budgetId)
    }

    fun saveRecurringBill(bill: RecurringBill) = runAction("Đã lưu hóa đơn định kỳ") {
        repository.saveRecurringBill(currentUserId, bill)
    }

    fun payRecurringBill(
        bill: RecurringBill,
        exchangeRates: Map<String, Double>,
        wallets: List<Wallet>
    ) = runAction("Đã thanh toán hóa đơn ${bill.title}") {
        repository.payRecurringBill(currentUserId, bill, exchangeRates, wallets.associateBy { it.id })
    }

    fun deleteRecurringBill(billId: String) = runAction("Đã xóa hóa đơn") {
        repository.deleteRecurringBill(currentUserId, billId)
    }

    fun addDebt(debt: DebtRecord) = runAction("Đã ghi nhận khoản nợ") {
        repository.addDebtRecord(currentUserId, debt)
    }

    fun recordDebtPayment(debt: DebtRecord, paymentVnd: Double) = runAction("Đã cập nhật thanh toán nợ") {
        repository.recordDebtPayment(currentUserId, debt, paymentVnd)
    }

    fun deleteDebt(debtId: String) = runAction("Đã xóa khoản nợ") {
        repository.deleteDebt(currentUserId, debtId)
    }

    fun addGoal(goal: SavingsGoal) = runAction("Đã tạo mục tiêu tiết kiệm") {
        repository.addSavingsGoal(currentUserId, goal)
    }

    fun contributeGoal(goal: SavingsGoal, amountVnd: Double) = runAction("Đã nạp vào mục tiêu ${goal.title}") {
        repository.contributeToGoal(currentUserId, goal, amountVnd)
    }

    fun deleteGoal(goalId: String) = runAction("Đã xóa mục tiêu") {
        repository.deleteGoal(currentUserId, goalId)
    }

    fun addQuickTemplate(template: QuickTemplate) = runAction("Đã lưu mẫu ghi nhanh") {
        repository.addQuickTemplate(currentUserId, template)
    }

    fun addCoolingItem(title: String, priceVnd: Double, hours: Int) = runAction("Đã thêm vào danh sách cân nhắc") {
        repository.addCoolingItem(currentUserId, title, priceVnd, hours)
    }

    fun resolveCoolingItem(itemId: String, decision: CoolingDecision) = runAction("Đã cập nhật quyết định mua sắm") {
        repository.resolveCoolingItem(currentUserId, itemId, decision)
    }

    fun deleteCoolingItem(itemId: String) = runAction("Đã xóa mục") {
        repository.deleteCoolingItem(currentUserId, itemId)
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val result = block()
            result.onSuccess {
                _messages.tryEmit(successMessage)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Thao tác thất bại, vui lòng thử lại.")
            }
        }
    }

    private companion object {
        const val TAG = "FinanceVM"
    }
}
