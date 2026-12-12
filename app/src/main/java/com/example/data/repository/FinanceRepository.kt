package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.DateTimeHelper
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.CoolingDecision
import com.example.data.model.CoolingItem
import com.example.data.model.DebtRecord
import com.example.data.model.DebtStatus
import com.example.data.model.DefaultSeedData
import com.example.data.model.FinanceTransaction
import com.example.data.model.GoalStatus
import com.example.data.model.QuickTemplate
import com.example.data.model.RecurringBill
import com.example.data.model.RuleGroup
import com.example.data.model.SavingsGoal
import com.example.data.model.SplitItem
import com.example.data.model.TxType
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Người dùng chưa đăng nhập Google.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Tài khoản đăng nhập đã thay đổi." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(uid: String): Flow<UserProfile?> =
        userDoc(uid).snapshots().map { snap ->
            if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
        }

    fun observeWallets(uid: String): Flow<List<Wallet>> =
        userDoc(uid).collection("wallets").snapshots().map { snap ->
            snap.toObjects(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeCategories(uid: String): Flow<List<Category>> =
        userDoc(uid).collection("categories").snapshots().map { snap ->
            snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeTransactions(uid: String): Flow<List<FinanceTransaction>> =
        userDoc(uid).collection("transactions").snapshots().map { snap ->
            snap.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.occurredAtEpochMs }
        }

    fun observeBudgets(uid: String): Flow<List<Budget>> =
        userDoc(uid).collection("budgets").snapshots().map { snap ->
            snap.toObjects(Budget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeRecurringBills(uid: String): Flow<List<RecurringBill>> =
        userDoc(uid).collection("recurringBills").snapshots().map { snap ->
            snap.toObjects(RecurringBill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.nextDueEpochMs }
        }

    fun observeDebts(uid: String): Flow<List<DebtRecord>> =
        userDoc(uid).collection("debts").snapshots().map { snap ->
            snap.toObjects(DebtRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeGoals(uid: String): Flow<List<SavingsGoal>> =
        userDoc(uid).collection("goals").snapshots().map { snap ->
            snap.toObjects(SavingsGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeTemplates(uid: String): Flow<List<QuickTemplate>> =
        userDoc(uid).collection("templates").snapshots().map { snap ->
            snap.toObjects(QuickTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeWishlist(uid: String): Flow<List<CoolingItem>> =
        userDoc(uid).collection("wishlist").snapshots().map { snap ->
            snap.toObjects(CoolingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.addedEpochMs }
        }

    suspend fun ensureSeeded(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            val alreadySeeded = snap.exists() && (snap.getBoolean("seeded") == true)
            if (alreadySeeded) return Result.success(Unit)

            val batch = db.batch()
            if (!snap.exists()) {
                val profileMap = mapOf(
                    "userId" to uid,
                    "displayName" to (auth.currentUser?.displayName.orEmpty().take(80)),
                    "avatarUri" to "preset:elder_man",
                    "incomeSources" to emptyList<String>(),
                    "defaultCurrency" to "VND",
                    "budgetMode" to "CATEGORY",
                    "monthlyIncomeTarget" to 0.0,
                    "privacyMode" to false,
                    "darkThemeMode" to "SYSTEM",
                    "noSpendStreak" to 0,
                    "exchangeRates" to DefaultSeedData.defaultExchangeRates,
                    "seeded" to true,
                    "onboardingCompleted" to false,
                    "largeTextMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(userDoc(uid), profileMap)

                // Seed only clean category definitions (zero wallets with fake money, zero starter budgets)
                DefaultSeedData.defaultCategories.forEach { c ->
                    val ref = userDoc(uid).collection("categories").document(c.id)
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "name" to c.name,
                            "txType" to c.txType,
                            "ruleGroup" to c.ruleGroup,
                            "fixedCost" to c.fixedCost,
                            "subcategories" to c.subcategories,
                            "colorHex" to c.colorHex,
                            "iconName" to c.iconName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.update(
                    userDoc(uid),
                    mapOf("seeded" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    data class OnboardingSourceInput(
        val name: String,
        val walletType: WalletType,
        val initialAmountVnd: Double,
        val isIncomeSource: Boolean,
        val categoryId: String
    )

    suspend fun completeOnboarding(
        userId: String,
        largeTextMode: Boolean,
        sources: List<OnboardingSourceInput>,
        customExpenseNames: List<String>,
        budgetLimits: Map<String, Double>
    ): Result<Unit> {
        val path = "users/$userId/onboarding"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            val existingWallets = userDoc(uid).collection("wallets").get().await()

            val effectiveSources = if (sources.isEmpty() && existingWallets.isEmpty) {
                listOf(
                    OnboardingSourceInput(
                        name = "Ví tiền mặt",
                        walletType = WalletType.CASH,
                        initialAmountVnd = 0.0,
                        isIncomeSource = false,
                        categoryId = "cat_other_income"
                    )
                )
            } else {
                sources
            }

            var totalInitialIncome = 0.0
            effectiveSources.forEach { src ->
                val cleanName = src.name.trim().take(50)
                if (cleanName.isNotEmpty()) {
                    val walletRef = userDoc(uid).collection("wallets").document()
                    val (colorHex, iconName) = when (src.walletType) {
                        WalletType.CASH -> "#059669" to "payments"
                        WalletType.BANK -> "#0284C7" to "account_balance"
                        WalletType.EWALLET -> "#7C3AED" to "smartphone"
                        WalletType.CREDIT_CARD -> "#D97706" to "credit_card"
                        WalletType.SAVINGS -> "#0D9488" to "savings"
                    }
                    val amt = src.initialAmountVnd.coerceAtLeast(0.0)
                    batch.set(
                        walletRef,
                        mapOf(
                            "userId" to uid,
                            "name" to cleanName,
                            "walletType" to src.walletType.name,
                            "currencyCode" to "VND",
                            "balance" to amt,
                            "creditLimit" to 0.0,
                            "colorHex" to colorHex,
                            "iconName" to iconName,
                            "archived" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (amt > 0.0 && src.isIncomeSource) {
                        totalInitialIncome += amt
                        val txRef = userDoc(uid).collection("transactions").document()
                        batch.set(
                            txRef,
                            mapOf(
                                "userId" to uid,
                                "txType" to TxType.INCOME.name,
                                "originalAmount" to amt,
                                "currencyCode" to "VND",
                                "exchangeRateToVnd" to 1.0,
                                "amountInVnd" to amt,
                                "walletId" to walletRef.id,
                                "categoryId" to src.categoryId.ifBlank { "cat_salary" },
                                "tags" to listOf("nguon-ban-dau"),
                                "splitItems" to emptyList<Map<String, Any>>(),
                                "note" to "Khởi tạo nguồn tiền: $cleanName",
                                "occurredAtEpochMs" to System.currentTimeMillis(),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            customExpenseNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10).forEach { catName ->
                val catRef = userDoc(uid).collection("categories").document()
                batch.set(
                    catRef,
                    mapOf(
                        "userId" to uid,
                        "name" to catName.take(50),
                        "txType" to TxType.EXPENSE.name,
                        "ruleGroup" to RuleGroup.NEEDS.name,
                        "fixedCost" to false,
                        "subcategories" to emptyList<String>(),
                        "colorHex" to "#059669",
                        "iconName" to "category",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val currentMonth = DateTimeHelper.currentMonthKey()
            budgetLimits.forEach { (catId, limit) ->
                if (limit > 0.0 && catId.isNotBlank()) {
                    val bId = "${catId}_${currentMonth.replace("-", "_")}"
                    val bRef = userDoc(uid).collection("budgets").document(bId)
                    batch.set(
                        bRef,
                        mapOf(
                            "userId" to uid,
                            "categoryId" to catId,
                            "monthKey" to currentMonth,
                            "limitVnd" to limit,
                            "rolloverEnabled" to true,
                            "rolloverBalanceVnd" to 0.0,
                            "alertThresholdPercent" to 80,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val sourceNames = sources.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct().take(20)
            val profileUpdates = mutableMapOf<String, Any>(
                "onboardingCompleted" to true,
                "largeTextMode" to largeTextMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (sourceNames.isNotEmpty()) {
                profileUpdates["incomeSources"] = sourceNames
            }
            if (totalInitialIncome > 0.0) {
                profileUpdates["monthlyIncomeTarget"] = totalInitialIncome
            }
            batch.update(userDoc(uid), profileUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAllDataToClean(userId: String): Result<Unit> {
        val path = "users/$userId/reset"
        return try {
            val uid = requireUserId(userId)
            val subcollections = listOf(
                "wallets",
                "transactions",
                "budgets",
                "recurringBills",
                "debts",
                "goals",
                "templates",
                "wishlist"
            )
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            for (sub in subcollections) {
                val docs = userDoc(uid).collection(sub).get().await()
                docs.documents.forEach { refsToDelete.add(it.reference) }
            }
            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            userDoc(uid).update(
                mapOf(
                    "onboardingCompleted" to false,
                    "monthlyIncomeTarget" to 0.0,
                    "noSpendStreak" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalProfile(
        userId: String,
        displayName: String,
        avatarUri: String,
        incomeSources: List<String>,
        monthlyIncomeTarget: Double
    ): Result<Unit> {
        val cleanName = displayName.trim().take(80)
        val cleanAvatar = avatarUri.trim().take(500)
        val cleanSources = incomeSources.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(20)
        return updateProfilePreferences(
            userId = userId,
            updates = mapOf(
                "displayName" to cleanName,
                "avatarUri" to cleanAvatar,
                "incomeSources" to cleanSources,
                "monthlyIncomeTarget" to monthlyIncomeTarget.coerceAtLeast(0.0)
            )
        )
    }

    suspend fun saveWallet(userId: String, wallet: Wallet): Result<Unit> {
        val path = "users/$userId/wallets"
        return try {
            val uid = requireUserId(userId)
            require(wallet.name.trim().length in 1..50) { "Tên ví phải từ 1 đến 50 ký tự." }
            val ref = if (wallet.id.isBlank()) {
                userDoc(uid).collection("wallets").document()
            } else {
                userDoc(uid).collection("wallets").document(wallet.id)
            }
            if (wallet.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to wallet.name.trim(),
                        "walletType" to wallet.walletType,
                        "currencyCode" to wallet.currencyCode,
                        "balance" to wallet.balance,
                        "creditLimit" to wallet.creditLimit.coerceAtLeast(0.0),
                        "colorHex" to wallet.colorHex,
                        "iconName" to wallet.iconName,
                        "archived" to wallet.archived,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to wallet.name.trim(),
                        "walletType" to wallet.walletType,
                        "currencyCode" to wallet.currencyCode,
                        "balance" to wallet.balance,
                        "creditLimit" to wallet.creditLimit.coerceAtLeast(0.0),
                        "colorHex" to wallet.colorHex,
                        "iconName" to wallet.iconName,
                        "archived" to wallet.archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWallet(userId: String, walletId: String): Result<Unit> {
        val path = "users/$userId/wallets/$walletId"
        return try {
            val uid = requireUserId(userId)
            require(walletId.isNotBlank())
            userDoc(uid).collection("wallets").document(walletId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(userId: String, category: Category): Result<Unit> {
        val path = "users/$userId/categories"
        return try {
            val uid = requireUserId(userId)
            require(category.name.trim().length in 1..50) { "Tên danh mục phải từ 1 đến 50 ký tự." }
            val cleanSubs = category.subcategories.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            val ref = if (category.id.isBlank()) {
                userDoc(uid).collection("categories").document()
            } else {
                userDoc(uid).collection("categories").document(category.id)
            }
            if (category.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to category.name.trim(),
                        "txType" to category.txType,
                        "ruleGroup" to category.ruleGroup,
                        "fixedCost" to category.fixedCost,
                        "subcategories" to cleanSubs,
                        "colorHex" to category.colorHex,
                        "iconName" to category.iconName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to category.name.trim(),
                        "txType" to category.txType,
                        "ruleGroup" to category.ruleGroup,
                        "fixedCost" to category.fixedCost,
                        "subcategories" to cleanSubs,
                        "colorHex" to category.colorHex,
                        "iconName" to category.iconName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        userId: String,
        tx: FinanceTransaction,
        walletsById: Map<String, Wallet>
    ): Result<Unit> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            require(tx.originalAmount > 0 && tx.amountInVnd > 0) { "Số tiền phải lớn hơn 0." }
            require(tx.walletId.isNotBlank()) { "Vui lòng chọn ví." }
            require(tx.categoryId.isNotBlank()) { "Vui lòng chọn danh mục." }

            val batch = db.batch()
            val txRef = userDoc(uid).collection("transactions").document()
            val splitMaps = tx.splitItems.take(10).map { item ->
                mapOf(
                    "categoryId" to item.categoryId,
                    "categoryName" to item.categoryName,
                    "amountInVnd" to item.amountInVnd
                )
            }
            val payload = mapOf(
                "userId" to uid,
                "txType" to tx.txType,
                "originalAmount" to tx.originalAmount,
                "currencyCode" to tx.currencyCode,
                "exchangeRateToVnd" to tx.exchangeRateToVnd,
                "amountInVnd" to tx.amountInVnd,
                "walletId" to tx.walletId,
                "toWalletId" to tx.toWalletId?.takeIf { it.isNotBlank() },
                "categoryId" to tx.categoryId,
                "subcategory" to tx.subcategory?.takeIf { it.isNotBlank() }?.take(60),
                "tags" to tx.tags.take(10),
                "splitItems" to splitMaps,
                "note" to tx.note?.takeIf { it.isNotBlank() }?.take(300),
                "merchant" to tx.merchant?.takeIf { it.isNotBlank() }?.take(100),
                "receiptUri" to tx.receiptUri?.takeIf { it.isNotBlank() }?.take(500),
                "occurredAtEpochMs" to tx.occurredAtEpochMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            batch.set(txRef, payload)

            // Sync wallet balance(s) atomically
            val sourceWallet = walletsById[tx.walletId]
            if (sourceWallet != null) {
                val deltaInWalletCurrency = if (sourceWallet.currencyCode == tx.currencyCode) {
                    tx.originalAmount
                } else {
                    tx.amountInVnd // fallback if wallet is VND
                }
                val newSourceBalance = when (tx.txType) {
                    TxType.INCOME.name -> sourceWallet.balance + deltaInWalletCurrency
                    TxType.EXPENSE.name -> sourceWallet.balance - deltaInWalletCurrency
                    TxType.TRANSFER.name -> sourceWallet.balance - deltaInWalletCurrency
                    else -> sourceWallet.balance
                }
                batch.update(
                    userDoc(uid).collection("wallets").document(sourceWallet.id),
                    mapOf("balance" to newSourceBalance, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            if (tx.txType == TxType.TRANSFER.name && !tx.toWalletId.isNullOrBlank()) {
                val destWallet = walletsById[tx.toWalletId]
                if (destWallet != null) {
                    val destDelta = if (destWallet.currencyCode == tx.currencyCode) {
                        tx.originalAmount
                    } else {
                        tx.amountInVnd
                    }
                    batch.update(
                        userDoc(uid).collection("wallets").document(destWallet.id),
                        mapOf(
                            "balance" to (destWallet.balance + destDelta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(
        userId: String,
        tx: FinanceTransaction,
        walletsById: Map<String, Wallet>
    ): Result<Unit> {
        val path = "users/$userId/transactions/${tx.id}"
        return try {
            val uid = requireUserId(userId)
            require(tx.id.isNotBlank())
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("transactions").document(tx.id))

            val sourceWallet = walletsById[tx.walletId]
            if (sourceWallet != null) {
                val delta = if (sourceWallet.currencyCode == tx.currencyCode) tx.originalAmount else tx.amountInVnd
                val reverted = when (tx.txType) {
                    TxType.INCOME.name -> sourceWallet.balance - delta
                    TxType.EXPENSE.name -> sourceWallet.balance + delta
                    TxType.TRANSFER.name -> sourceWallet.balance + delta
                    else -> sourceWallet.balance
                }
                batch.update(
                    userDoc(uid).collection("wallets").document(sourceWallet.id),
                    mapOf("balance" to reverted, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            if (tx.txType == TxType.TRANSFER.name && !tx.toWalletId.isNullOrBlank()) {
                val destWallet = walletsById[tx.toWalletId]
                if (destWallet != null) {
                    val destDelta = if (destWallet.currencyCode == tx.currencyCode) tx.originalAmount else tx.amountInVnd
                    batch.update(
                        userDoc(uid).collection("wallets").document(destWallet.id),
                        mapOf(
                            "balance" to (destWallet.balance - destDelta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBudget(userId: String, budget: Budget): Result<Unit> {
        val path = "users/$userId/budgets"
        return try {
            val uid = requireUserId(userId)
            require(budget.limitVnd > 0) { "Hạn mức ngân sách phải lớn hơn 0." }
            val docId = if (budget.id.isNotBlank()) {
                budget.id
            } else {
                "${budget.categoryId}_${budget.monthKey.replace("-", "_")}"
            }
            val ref = userDoc(uid).collection("budgets").document(docId)
            val existingSnap = ref.get().await()
            if (!existingSnap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "categoryId" to budget.categoryId,
                        "monthKey" to budget.monthKey,
                        "limitVnd" to budget.limitVnd,
                        "rolloverEnabled" to budget.rolloverEnabled,
                        "rolloverBalanceVnd" to budget.rolloverBalanceVnd,
                        "alertThresholdPercent" to budget.alertThresholdPercent.coerceIn(10, 100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "limitVnd" to budget.limitVnd,
                        "rolloverEnabled" to budget.rolloverEnabled,
                        "rolloverBalanceVnd" to budget.rolloverBalanceVnd,
                        "alertThresholdPercent" to budget.alertThresholdPercent.coerceIn(10, 100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(userId: String, budgetId: String): Result<Unit> {
        val path = "users/$userId/budgets/$budgetId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("budgets").document(budgetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRecurringBill(userId: String, bill: RecurringBill): Result<Unit> {
        val path = "users/$userId/recurringBills"
        return try {
            val uid = requireUserId(userId)
            require(bill.title.trim().length in 1..80)
            require(bill.amount > 0)
            val ref = if (bill.id.isBlank()) {
                userDoc(uid).collection("recurringBills").document()
            } else {
                userDoc(uid).collection("recurringBills").document(bill.id)
            }
            if (bill.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to bill.title.trim(),
                        "amount" to bill.amount,
                        "currencyCode" to bill.currencyCode,
                        "cycle" to bill.cycle,
                        "nextDueEpochMs" to bill.nextDueEpochMs,
                        "walletId" to bill.walletId,
                        "categoryId" to bill.categoryId,
                        "active" to bill.active,
                        "reminderDaysBefore" to bill.reminderDaysBefore.coerceIn(0, 30),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to bill.title.trim(),
                        "amount" to bill.amount,
                        "currencyCode" to bill.currencyCode,
                        "cycle" to bill.cycle,
                        "nextDueEpochMs" to bill.nextDueEpochMs,
                        "walletId" to bill.walletId,
                        "categoryId" to bill.categoryId,
                        "active" to bill.active,
                        "reminderDaysBefore" to bill.reminderDaysBefore.coerceIn(0, 30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun payRecurringBill(
        userId: String,
        bill: RecurringBill,
        exchangeRates: Map<String, Double>,
        walletsById: Map<String, Wallet>
    ): Result<Unit> {
        val path = "users/$userId/recurringBills/${bill.id}"
        return try {
            val uid = requireUserId(userId)
            val rate = exchangeRates[bill.currencyCode] ?: 1.0
            val amountVnd = bill.amount * rate
            val tx = FinanceTransaction(
                userId = uid,
                txType = TxType.EXPENSE.name,
                originalAmount = bill.amount,
                currencyCode = bill.currencyCode,
                exchangeRateToVnd = rate,
                amountInVnd = amountVnd,
                walletId = bill.walletId,
                categoryId = bill.categoryId,
                tags = listOf("hoa-don-dinh-ky"),
                note = "Thanh toán hóa đơn: ${bill.title}",
                occurredAtEpochMs = System.currentTimeMillis()
            )
            addTransaction(uid, tx, walletsById).getOrThrow()
            val nextDue = DateTimeHelper.addCycleMs(bill.nextDueEpochMs, bill.cycle)
            userDoc(uid).collection("recurringBills").document(bill.id).update(
                mapOf(
                    "nextDueEpochMs" to nextDue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecurringBill(userId: String, billId: String): Result<Unit> {
        val path = "users/$userId/recurringBills/$billId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("recurringBills").document(billId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addDebtRecord(userId: String, debt: DebtRecord): Result<Unit> {
        val path = "users/$userId/debts"
        return try {
            val uid = requireUserId(userId)
            require(debt.personName.trim().length in 1..80)
            require(debt.totalAmountVnd > 0)
            val ref = userDoc(uid).collection("debts").document()
            val payload = mapOf(
                "userId" to uid,
                "debtType" to debt.debtType,
                "personName" to debt.personName.trim(),
                "totalAmountVnd" to debt.totalAmountVnd,
                "paidAmountVnd" to debt.paidAmountVnd.coerceIn(0.0, debt.totalAmountVnd),
                "dueEpochMs" to debt.dueEpochMs,
                "note" to debt.note?.takeIf { it.isNotBlank() }?.take(200),
                "status" to DebtStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDebtPayment(userId: String, debt: DebtRecord, paymentVnd: Double): Result<Unit> {
        val path = "users/$userId/debts/${debt.id}"
        return try {
            val uid = requireUserId(userId)
            require(debt.status == DebtStatus.ACTIVE.name) { "Khoản nợ đã được tất toán." }
            require(paymentVnd > 0)
            val newPaid = (debt.paidAmountVnd + paymentVnd).coerceAtMost(debt.totalAmountVnd)
            val newStatus = if (newPaid >= debt.totalAmountVnd - 1.0) {
                DebtStatus.SETTLED.name
            } else {
                DebtStatus.ACTIVE.name
            }
            userDoc(uid).collection("debts").document(debt.id).update(
                mapOf(
                    "paidAmountVnd" to newPaid,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDebt(userId: String, debtId: String): Result<Unit> {
        val path = "users/$userId/debts/$debtId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("debts").document(debtId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addSavingsGoal(userId: String, goal: SavingsGoal): Result<Unit> {
        val path = "users/$userId/goals"
        return try {
            val uid = requireUserId(userId)
            require(goal.title.trim().length in 1..80)
            require(goal.targetAmountVnd > 0)
            val ref = userDoc(uid).collection("goals").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to goal.title.trim(),
                "targetAmountVnd" to goal.targetAmountVnd,
                "savedAmountVnd" to goal.savedAmountVnd.coerceAtLeast(0.0),
                "targetEpochMs" to goal.targetEpochMs,
                "walletId" to goal.walletId?.takeIf { it.isNotBlank() },
                "colorHex" to goal.colorHex,
                "status" to GoalStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun contributeToGoal(userId: String, goal: SavingsGoal, amountVnd: Double): Result<Unit> {
        val path = "users/$userId/goals/${goal.id}"
        return try {
            val uid = requireUserId(userId)
            require(goal.status == GoalStatus.ACTIVE.name) { "Mục tiêu đã hoàn thành." }
            require(amountVnd > 0)
            val newSaved = goal.savedAmountVnd + amountVnd
            val newStatus = if (newSaved >= goal.targetAmountVnd) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name
            userDoc(uid).collection("goals").document(goal.id).update(
                mapOf(
                    "savedAmountVnd" to newSaved,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> {
        val path = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("goals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addQuickTemplate(userId: String, template: QuickTemplate): Result<Unit> {
        val path = "users/$userId/templates"
        return try {
            val uid = requireUserId(userId)
            require(template.title.trim().length in 1..60)
            require(template.amountInVnd > 0)
            val ref = userDoc(uid).collection("templates").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to template.title.trim(),
                "txType" to template.txType,
                "amountInVnd" to template.amountInVnd,
                "walletId" to template.walletId,
                "categoryId" to template.categoryId,
                "subcategory" to template.subcategory?.takeIf { it.isNotBlank() }?.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCoolingItem(userId: String, title: String, priceVnd: Double, coolingHours: Int): Result<Unit> {
        val path = "users/$userId/wishlist"
        return try {
            val uid = requireUserId(userId)
            require(title.trim().length in 1..80)
            require(priceVnd > 0)
            val ref = userDoc(uid).collection("wishlist").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim(),
                    "priceVnd" to priceVnd,
                    "addedEpochMs" to System.currentTimeMillis(),
                    "coolingHours" to coolingHours.coerceIn(1, 720),
                    "decision" to CoolingDecision.WAITING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveCoolingItem(userId: String, itemId: String, decision: CoolingDecision): Result<Unit> {
        val path = "users/$userId/wishlist/$itemId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("wishlist").document(itemId).update(
                mapOf(
                    "decision" to decision.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoolingItem(userId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/wishlist/$itemId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("wishlist").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
