package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

enum class TxType(val label: String) {
    EXPENSE("Chi tiêu"),
    INCOME("Thu nhập"),
    TRANSFER("Chuyển khoản")
}

enum class WalletType(val label: String) {
    CASH("Tiền mặt"),
    BANK("Ngân hàng"),
    EWALLET("Ví điện tử"),
    CREDIT_CARD("Thẻ tín dụng"),
    SAVINGS("Quỹ tiết kiệm")
}

enum class BudgetMode(val label: String) {
    CATEGORY("Danh mục"),
    RULE_50_30_20("50/30/20"),
    ZERO_BASED("Phân bổ hết")
}

enum class RuleGroup(val label: String) {
    NEEDS("Thiết yếu (50%)"),
    WANTS("Mong muốn (30%)"),
    SAVINGS("Tiết kiệm & Đầu tư (20%)"),
    INCOME("Thu nhập")
}

enum class BillCycle(val label: String) {
    WEEKLY("Hàng tuần"),
    MONTHLY("Hàng tháng"),
    YEARLY("Hàng năm")
}

enum class DebtType(val label: String) {
    LEND("Cho vay"),
    BORROW("Đi vay")
}

enum class DebtStatus(val label: String) {
    ACTIVE("Đang theo dõi"),
    SETTLED("Đã tất toán")
}

enum class GoalStatus(val label: String) {
    ACTIVE("Đang tích lũy"),
    COMPLETED("Hoàn thành")
}

enum class CoolingDecision(val label: String) {
    WAITING("Đang cân nhắc"),
    SKIPPED("Đã bỏ qua - Tiết kiệm"),
    BOUGHT("Đã quyết định mua")
}

enum class DarkThemeMode(val label: String) {
    SYSTEM("Theo hệ thống"),
    LIGHT("Giao diện sáng"),
    DARK("Giao diện tối")
}

enum class AvatarPreset(val key: String, val label: String, val bgHex: String) {
    ELDER_MAN("preset:elder_man", "Bác trai", "#059669"),
    ELDER_WOMAN("preset:elder_woman", "Bác gái", "#0D9488"),
    OFFICE("preset:office", "Công sở", "#0284C7"),
    BUSINESS("preset:business", "Kinh doanh", "#D97706"),
    FAMILY("preset:family", "Gia đình", "#7C3AED"),
    SAVINGS("preset:savings", "Tích lũy", "#10B981")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUri: String = "",
    val incomeSources: List<String> = emptyList(),
    val defaultCurrency: String = "VND",
    val budgetMode: String = BudgetMode.CATEGORY.name,
    val monthlyIncomeTarget: Double = 0.0,
    val privacyMode: Boolean = false,
    val darkThemeMode: String = DarkThemeMode.SYSTEM.name,
    val noSpendStreak: Int = 0,
    val exchangeRates: Map<String, Double> = DefaultSeedData.defaultExchangeRates,
    val seeded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val largeTextMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val walletType: String = WalletType.CASH.name,
    val currencyCode: String = "VND",
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val colorHex: String = "#059669",
    val iconName: String = "payments",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val txType: String = TxType.EXPENSE.name,
    val ruleGroup: String = RuleGroup.NEEDS.name,
    val fixedCost: Boolean = false,
    val subcategories: List<String> = emptyList(),
    val colorHex: String = "#059669",
    val iconName: String = "category",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SplitItem(
    val categoryId: String = "",
    val categoryName: String = "",
    val amountInVnd: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = TxType.EXPENSE.name,
    val originalAmount: Double = 0.0,
    val currencyCode: String = "VND",
    val exchangeRateToVnd: Double = 1.0,
    val amountInVnd: Double = 0.0,
    val walletId: String = "",
    val toWalletId: String? = null,
    val categoryId: String = "",
    val subcategory: String? = null,
    val tags: List<String> = emptyList(),
    val splitItems: List<SplitItem> = emptyList(),
    val note: String? = null,
    val merchant: String? = null,
    val receiptUri: String? = null,
    val occurredAtEpochMs: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Budget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val monthKey: String = "",
    val limitVnd: Double = 0.0,
    val rolloverEnabled: Boolean = false,
    val rolloverBalanceVnd: Double = 0.0,
    val alertThresholdPercent: Int = 80,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecurringBill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val currencyCode: String = "VND",
    val cycle: String = BillCycle.MONTHLY.name,
    val nextDueEpochMs: Long = System.currentTimeMillis(),
    val walletId: String = "",
    val categoryId: String = "",
    val active: Boolean = true,
    val reminderDaysBefore: Int = 3,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DebtRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val debtType: String = DebtType.LEND.name,
    val personName: String = "",
    val totalAmountVnd: Double = 0.0,
    val paidAmountVnd: Double = 0.0,
    val dueEpochMs: Long? = null,
    val note: String? = null,
    val status: String = DebtStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmountVnd: Double = 0.0,
    val savedAmountVnd: Double = 0.0,
    val targetEpochMs: Long? = null,
    val walletId: String? = null,
    val colorHex: String = "#059669",
    val status: String = GoalStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuickTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val txType: String = TxType.EXPENSE.name,
    val amountInVnd: Double = 0.0,
    val walletId: String = "",
    val categoryId: String = "",
    val subcategory: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoolingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val priceVnd: Double = 0.0,
    val addedEpochMs: Long = System.currentTimeMillis(),
    val coolingHours: Int = 48,
    val decision: String = CoolingDecision.WAITING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
