package com.example.ui.state

import com.example.core.DateTimeHelper
import com.example.data.model.Budget
import com.example.data.model.Category
import com.example.data.model.DebtRecord
import com.example.data.model.DebtStatus
import com.example.data.model.DebtType
import com.example.data.model.FinanceTransaction
import com.example.data.model.RuleGroup
import com.example.data.model.TxType
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import java.util.Calendar
import kotlin.math.pow

enum class TimeRangePreset(val label: String) {
    WEEK("Tuần này"),
    MONTH("Tháng này"),
    QUARTER("Quý này"),
    YEAR("Năm nay"),
    ALL("Tất cả"),
    CUSTOM("Tùy chỉnh")
}

data class DonutSlice(
    val categoryId: String,
    val label: String,
    val amountVnd: Double,
    val colorHex: String,
    val percentage: Float,
    val txCount: Int = 0,
    val isTagSlice: Boolean = false
)

data class BarPeriodPoint(
    val label: String,
    val incomeVnd: Double,
    val expenseVnd: Double,
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0
)

data class LineTrendPoint(
    val label: String,
    val valueVnd: Double
)

data class HeatmapDay(
    val dayOfMonth: Int,
    val amountVnd: Double,
    val intensity: Float,
    val txCount: Int = 0,
    val dateStartMs: Long = 0L,
    val dateEndMs: Long = 0L
)

data class TagSpendStat(
    val tag: String,
    val amountVnd: Double,
    val txCount: Int,
    val percentage: Float
)

data class WeekdayWeekendStats(
    val weekdayTotalVnd: Double,
    val weekdayAvgPerTxVnd: Double,
    val weekdayTxCount: Int,
    val weekendTotalVnd: Double,
    val weekendAvgPerTxVnd: Double,
    val weekendTxCount: Int,
    val peakDayLabel: String,
    val peakDayTotalVnd: Double
)

data class SavingsForecastStats(
    val savingsRatePercent: Double,
    val dailyAverageExpenseVnd: Double,
    val projectedMonthEndExpenseVnd: Double,
    val remainingDailyBudgetVnd: Double
)

data class WalletCashflowStat(
    val walletId: String,
    val walletName: String,
    val colorHex: String,
    val incomeVnd: Double,
    val expenseVnd: Double,
    val netVnd: Double,
    val txCount: Int
)

data class BudgetStatus(
    val budget: Budget,
    val category: Category?,
    val spentVnd: Double,
    val effectiveLimitVnd: Double,
    val progressRatio: Float,
    val projectedMonthEndVnd: Double,
    val isOverThreshold: Boolean,
    val isExceeded: Boolean
)

data class Rule503020Summary(
    val targetIncomeVnd: Double,
    val needsSpentVnd: Double,
    val wantsSpentVnd: Double,
    val savingsSpentVnd: Double,
    val needsTargetVnd: Double,
    val wantsTargetVnd: Double,
    val savingsTargetVnd: Double
)

data class AnalyticsSnapshot(
    val periodIncomeVnd: Double,
    val periodExpenseVnd: Double,
    val prevPeriodExpenseVnd: Double,
    val expenseDeltaPercent: Double?,
    val activePeriodStartMs: Long?,
    val activePeriodEndMs: Long?,
    val periodTransactions: List<FinanceTransaction>,
    val netWorthVnd: Double,
    val totalAssetsVnd: Double,
    val totalLiabilitiesVnd: Double,
    val fixedExpenseVnd: Double,
    val variableExpenseVnd: Double,
    val donutSlices: List<DonutSlice>,
    val incomeDonutSlices: List<DonutSlice>,
    val tagDonutSlices: List<DonutSlice>,
    val barSeries: List<BarPeriodPoint>,
    val assetTrendSeries: List<LineTrendPoint>,
    val cumulativeCashflowSeries: List<LineTrendPoint>,
    val savingsRateSeries: List<LineTrendPoint>,
    val heatmapDays: List<HeatmapDay>,
    val topTags: List<TagSpendStat>,
    val weekdayWeekend: WeekdayWeekendStats,
    val savingsForecast: SavingsForecastStats,
    val walletCashflows: List<WalletCashflowStat>,
    val budgetStatuses: List<BudgetStatus>,
    val safeToSpendDailyVnd: Double,
    val ruleSummary: Rule503020Summary
)

object AnalyticsEngine {

    private val tagPalette = listOf(
        "#059669", "#0284C7", "#D97706", "#7C3AED", "#DC2626", "#0D9488", "#EC4899"
    )

    fun resolvePeriodBounds(
        preset: TimeRangePreset,
        selectedMonthKey: String,
        customStartMs: Long? = null,
        customEndMs: Long? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<Long?, Long?> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return when (preset) {
            TimeRangePreset.WEEK -> {
                val end = DateTimeHelper.endOfDayMs(nowMs)
                val start = DateTimeHelper.startOfDayMs(nowMs - 6L * 86_400_000L)
                start to end
            }
            TimeRangePreset.MONTH -> DateTimeHelper.monthRangeOf(selectedMonthKey)
            TimeRangePreset.QUARTER -> {
                val end = DateTimeHelper.endOfDayMs(nowMs)
                val start = DateTimeHelper.startOfDayMs(nowMs - 89L * 86_400_000L)
                start to end
            }
            TimeRangePreset.YEAR -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = DateTimeHelper.startOfDayMs(cal.timeInMillis)
                cal.set(Calendar.MONTH, Calendar.DECEMBER)
                cal.set(Calendar.DAY_OF_MONTH, 31)
                val end = DateTimeHelper.endOfDayMs(cal.timeInMillis)
                start to end
            }
            TimeRangePreset.CUSTOM -> {
                if (customStartMs != null && customEndMs != null) {
                    val s = DateTimeHelper.startOfDayMs(minOf(customStartMs, customEndMs))
                    val e = DateTimeHelper.endOfDayMs(maxOf(customStartMs, customEndMs))
                    s to e
                } else {
                    DateTimeHelper.monthRangeOf(selectedMonthKey)
                }
            }
            TimeRangePreset.ALL -> null to null
        }
    }

    fun filterByPreset(
        transactions: List<FinanceTransaction>,
        preset: TimeRangePreset,
        selectedMonthKey: String,
        customStartMs: Long? = null,
        customEndMs: Long? = null,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<FinanceTransaction>, List<FinanceTransaction>> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return when (preset) {
            TimeRangePreset.WEEK -> {
                val end = DateTimeHelper.endOfDayMs(nowMs)
                val start = DateTimeHelper.startOfDayMs(nowMs - 6L * 86_400_000L)
                val prevStart = start - 7L * 86_400_000L
                transactions.filter { it.occurredAtEpochMs in start..end } to
                    transactions.filter { it.occurredAtEpochMs in prevStart until start }
            }
            TimeRangePreset.MONTH -> {
                val prevMonthKey = previousMonthKey(selectedMonthKey)
                transactions.filter { DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == selectedMonthKey } to
                    transactions.filter { DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == prevMonthKey }
            }
            TimeRangePreset.QUARTER -> {
                val end = DateTimeHelper.endOfDayMs(nowMs)
                val start = DateTimeHelper.startOfDayMs(nowMs - 89L * 86_400_000L)
                val prevStart = start - 90L * 86_400_000L
                transactions.filter { it.occurredAtEpochMs in start..end } to
                    transactions.filter { it.occurredAtEpochMs in prevStart until start }
            }
            TimeRangePreset.YEAR -> {
                val yearStr = cal.get(Calendar.YEAR).toString()
                val prevYearStr = (cal.get(Calendar.YEAR) - 1).toString()
                transactions.filter { DateTimeHelper.monthKeyOf(it.occurredAtEpochMs).startsWith(yearStr) } to
                    transactions.filter { DateTimeHelper.monthKeyOf(it.occurredAtEpochMs).startsWith(prevYearStr) }
            }
            TimeRangePreset.CUSTOM -> {
                val (s, e) = resolvePeriodBounds(preset, selectedMonthKey, customStartMs, customEndMs, nowMs)
                if (s != null && e != null) {
                    val span = (e - s + 1L).coerceAtLeast(86_400_000L)
                    val prevStart = s - span
                    transactions.filter { it.occurredAtEpochMs in s..e } to
                        transactions.filter { it.occurredAtEpochMs in prevStart until s }
                } else {
                    transactions to emptyList()
                }
            }
            TimeRangePreset.ALL -> transactions to emptyList()
        }
    }

    private fun previousMonthKey(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        var year = parts[0].toIntOrNull() ?: return monthKey
        var month = parts[1].toIntOrNull() ?: return monthKey
        month -= 1
        if (month <= 0) {
            month = 12
            year -= 1
        }
        return "%04d-%02d".format(year, month)
    }

    fun compute(
        profile: UserProfile,
        wallets: List<Wallet>,
        categories: List<Category>,
        allTransactions: List<FinanceTransaction>,
        budgets: List<Budget>,
        debts: List<DebtRecord>,
        preset: TimeRangePreset,
        selectedMonthKey: String,
        customStartMs: Long? = null,
        customEndMs: Long? = null,
        selectedWalletId: String? = null
    ): AnalyticsSnapshot {
        val rates = profile.exchangeRates
        val catMap = categories.associateBy { it.id }

        val scopedTransactions = if (selectedWalletId.isNullOrBlank()) {
            allTransactions
        } else {
            allTransactions.filter { it.walletId == selectedWalletId || it.toWalletId == selectedWalletId }
        }

        val (activeStartMs, activeEndMs) = resolvePeriodBounds(
            preset = preset,
            selectedMonthKey = selectedMonthKey,
            customStartMs = customStartMs,
            customEndMs = customEndMs
        )
        val (periodTxs, prevTxs) = filterByPreset(
            transactions = scopedTransactions,
            preset = preset,
            selectedMonthKey = selectedMonthKey,
            customStartMs = customStartMs,
            customEndMs = customEndMs
        )

        val periodIncome = periodTxs.filter { it.txType == TxType.INCOME.name }.sumOf { it.amountInVnd }
        val periodExpense = periodTxs.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amountInVnd }
        val prevExpense = prevTxs.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amountInVnd }
        val deltaPercent = if (prevExpense > 0.0) {
            ((periodExpense - prevExpense) / prevExpense) * 100.0
        } else {
            null
        }

        // Net worth across wallets + active debts (global)
        var assets = 0.0
        var liabilities = 0.0
        wallets.filter { !it.archived }.forEach { w ->
            val rate = rates[w.currencyCode] ?: 1.0
            val vndVal = w.balance * rate
            if (vndVal >= 0) assets += vndVal else liabilities += -vndVal
        }
        debts.filter { it.status == DebtStatus.ACTIVE.name }.forEach { d ->
            val remaining = (d.totalAmountVnd - d.paidAmountVnd).coerceAtLeast(0.0)
            if (d.debtType == DebtType.LEND.name) assets += remaining else liabilities += remaining
        }
        val netWorth = assets - liabilities

        // Fixed vs variable expenses & Category Donut (Expense)
        var fixedExpense = 0.0
        var variableExpense = 0.0
        val categoryTotals = mutableMapOf<String, Double>()
        val categoryCounts = mutableMapOf<String, Int>()

        val periodExpenseTxs = periodTxs.filter { it.txType == TxType.EXPENSE.name }
        periodExpenseTxs.forEach { tx ->
            if (tx.splitItems.isNotEmpty()) {
                tx.splitItems.forEach { split ->
                    val c = catMap[split.categoryId]
                    if (c?.fixedCost == true) fixedExpense += split.amountInVnd else variableExpense += split.amountInVnd
                    categoryTotals[split.categoryId] = (categoryTotals[split.categoryId] ?: 0.0) + split.amountInVnd
                    categoryCounts[split.categoryId] = (categoryCounts[split.categoryId] ?: 0) + 1
                }
            } else {
                val c = catMap[tx.categoryId]
                if (c?.fixedCost == true) fixedExpense += tx.amountInVnd else variableExpense += tx.amountInVnd
                categoryTotals[tx.categoryId] = (categoryTotals[tx.categoryId] ?: 0.0) + tx.amountInVnd
                categoryCounts[tx.categoryId] = (categoryCounts[tx.categoryId] ?: 0) + 1
            }
        }

        val totalCatExpense = categoryTotals.values.sum().coerceAtLeast(1.0)
        val donutSlices = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (catId, amount) ->
                val cat = catMap[catId]
                DonutSlice(
                    categoryId = catId,
                    label = cat?.name ?: "Khác",
                    amountVnd = amount,
                    colorHex = cat?.colorHex ?: "#64748B",
                    percentage = (amount / totalCatExpense).toFloat(),
                    txCount = categoryCounts[catId] ?: 0
                )
            }

        // Income Donut
        val incomeTotals = mutableMapOf<String, Double>()
        val incomeCounts = mutableMapOf<String, Int>()
        periodTxs.filter { it.txType == TxType.INCOME.name }.forEach { tx ->
            incomeTotals[tx.categoryId] = (incomeTotals[tx.categoryId] ?: 0.0) + tx.amountInVnd
            incomeCounts[tx.categoryId] = (incomeCounts[tx.categoryId] ?: 0) + 1
        }
        val totalIncomeCat = incomeTotals.values.sum().coerceAtLeast(1.0)
        val incomeDonutSlices = incomeTotals.entries
            .sortedByDescending { it.value }
            .map { (catId, amount) ->
                val cat = catMap[catId]
                DonutSlice(
                    categoryId = catId,
                    label = cat?.name ?: "Thu nhập khác",
                    amountVnd = amount,
                    colorHex = cat?.colorHex ?: "#059669",
                    percentage = (amount / totalIncomeCat).toFloat(),
                    txCount = incomeCounts[catId] ?: 0
                )
            }

        // Tag Donut & Top Tags
        val tagTotals = mutableMapOf<String, Double>()
        val tagCounts = mutableMapOf<String, Int>()
        periodExpenseTxs.forEach { tx ->
            tx.tags.forEach { rawTag ->
                val cleanTag = rawTag.trim()
                if (cleanTag.isNotEmpty()) {
                    tagTotals[cleanTag] = (tagTotals[cleanTag] ?: 0.0) + tx.amountInVnd
                    tagCounts[cleanTag] = (tagCounts[cleanTag] ?: 0) + 1
                }
            }
        }
        val totalTaggedExpense = tagTotals.values.sum().coerceAtLeast(1.0)
        val sortedTags = tagTotals.entries.sortedByDescending { it.value }
        val tagDonutSlices = sortedTags.take(7).mapIndexed { idx, (tag, amount) ->
            DonutSlice(
                categoryId = tag,
                label = "#$tag",
                amountVnd = amount,
                colorHex = tagPalette[idx % tagPalette.size],
                percentage = (amount / totalTaggedExpense).toFloat(),
                txCount = tagCounts[tag] ?: 0,
                isTagSlice = true
            )
        }
        val topTags = sortedTags.take(6).map { (tag, amount) ->
            TagSpendStat(
                tag = tag,
                amountVnd = amount,
                txCount = tagCounts[tag] ?: 0,
                percentage = (amount / totalTaggedExpense).toFloat()
            )
        }

        // Adaptive Grouped Bar Series
        val barSeries = buildBarSeries(scopedTransactions, preset, activeStartMs, activeEndMs)

        // Asset Trend, Cumulative Cashflow & Savings Rate Line Series
        val scopedNetWorthBase = if (selectedWalletId.isNullOrBlank()) {
            netWorth
        } else {
            val w = wallets.firstOrNull { it.id == selectedWalletId }
            if (w != null) w.balance * (rates[w.currencyCode] ?: 1.0) else 0.0
        }
        val netChangesDesc = barSeries.reversed().map { it.incomeVnd - it.expenseVnd }
        val reconstructedReversed = mutableListOf<Double>()
        var runningWorth = scopedNetWorthBase
        for (i in barSeries.indices) {
            reconstructedReversed.add(runningWorth)
            runningWorth -= netChangesDesc[i]
        }
        val assetTrendSeries = barSeries.zip(reconstructedReversed.reversed()).map { (pt, worth) ->
            LineTrendPoint(label = pt.label, valueVnd = worth)
        }

        var cumulativeFlow = 0.0
        val cumulativeCashflowSeries = barSeries.map { pt ->
            cumulativeFlow += (pt.incomeVnd - pt.expenseVnd)
            LineTrendPoint(label = pt.label, valueVnd = cumulativeFlow)
        }

        val savingsRateSeries = barSeries.map { pt ->
            val rate = if (pt.incomeVnd > 0.0) {
                (((pt.incomeVnd - pt.expenseVnd) / pt.incomeVnd) * 100.0).coerceIn(-100.0, 100.0)
            } else {
                0.0
            }
            LineTrendPoint(label = pt.label, valueVnd = rate)
        }

        // Heatmap for selected month (scoped to wallet if selected)
        val daysCount = DateTimeHelper.daysInMonth(selectedMonthKey)
        val dailySums = DoubleArray(daysCount + 1)
        val dailyCounts = IntArray(daysCount + 1)
        scopedTransactions
            .filter {
                it.txType == TxType.EXPENSE.name &&
                    DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == selectedMonthKey
            }
            .forEach { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.occurredAtEpochMs }
                val dom = c.get(Calendar.DAY_OF_MONTH).coerceIn(1, daysCount)
                dailySums[dom] += tx.amountInVnd
                dailyCounts[dom] += 1
            }
        val maxDaySpend = dailySums.maxOrNull()?.takeIf { it > 0 } ?: 1.0
        val heatmapDays = (1..daysCount).map { dom ->
            val (dStart, dEnd) = DateTimeHelper.dayRangeOf(selectedMonthKey, dom)
            HeatmapDay(
                dayOfMonth = dom,
                amountVnd = dailySums[dom],
                intensity = (dailySums[dom] / maxDaySpend).toFloat().coerceIn(0f, 1f),
                txCount = dailyCounts[dom],
                dateStartMs = dStart,
                dateEndMs = dEnd
            )
        }

        // Weekday vs Weekend Habit Stats
        var weekdayTotal = 0.0
        var weekdayCount = 0
        var weekendTotal = 0.0
        var weekendCount = 0
        val dowTotals = DoubleArray(8)
        periodExpenseTxs.forEach { tx ->
            val c = Calendar.getInstance().apply { timeInMillis = tx.occurredAtEpochMs }
            val dow = c.get(Calendar.DAY_OF_WEEK)
            dowTotals[dow] += tx.amountInVnd
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
                weekendTotal += tx.amountInVnd
                weekendCount++
            } else {
                weekdayTotal += tx.amountInVnd
                weekdayCount++
            }
        }
        var peakDow = Calendar.MONDAY
        var peakVal = 0.0
        for (dow in Calendar.SUNDAY..Calendar.SATURDAY) {
            if (dowTotals[dow] > peakVal) {
                peakVal = dowTotals[dow]
                peakDow = dow
            }
        }
        val weekdayWeekend = WeekdayWeekendStats(
            weekdayTotalVnd = weekdayTotal,
            weekdayAvgPerTxVnd = if (weekdayCount > 0) weekdayTotal / weekdayCount else 0.0,
            weekdayTxCount = weekdayCount,
            weekendTotalVnd = weekendTotal,
            weekendAvgPerTxVnd = if (weekendCount > 0) weekendTotal / weekendCount else 0.0,
            weekendTxCount = weekendCount,
            peakDayLabel = if (peakVal > 0.0) DateTimeHelper.dayOfWeekLabel(peakDow) else "Chưa có",
            peakDayTotalVnd = peakVal
        )

        // Per-wallet cashflow variation within active period bounds
        val periodAllWalletsTxs = if (activeStartMs != null && activeEndMs != null) {
            allTransactions.filter { it.occurredAtEpochMs in activeStartMs..activeEndMs }
        } else {
            allTransactions
        }
        val walletCashflows = wallets.filter { !it.archived }.map { w ->
            var wIn = 0.0
            var wOut = 0.0
            var wCnt = 0
            periodAllWalletsTxs.forEach { tx ->
                when (tx.txType) {
                    TxType.INCOME.name -> if (tx.walletId == w.id) {
                        wIn += tx.amountInVnd
                        wCnt++
                    }
                    TxType.EXPENSE.name -> if (tx.walletId == w.id) {
                        wOut += tx.amountInVnd
                        wCnt++
                    }
                    TxType.TRANSFER.name -> {
                        if (tx.walletId == w.id) {
                            wOut += tx.amountInVnd
                            wCnt++
                        } else if (tx.toWalletId == w.id) {
                            wIn += tx.amountInVnd
                            wCnt++
                        }
                    }
                }
            }
            WalletCashflowStat(
                walletId = w.id,
                walletName = w.name,
                colorHex = w.colorHex,
                incomeVnd = wIn,
                expenseVnd = wOut,
                netVnd = wIn - wOut,
                txCount = wCnt
            )
        }.sortedByDescending { it.incomeVnd + it.expenseVnd }

        // Budgets for selectedMonthKey (global for Home & BudgetsScreen consistency)
        val monthExpenseTxs = allTransactions.filter {
            it.txType == TxType.EXPENSE.name &&
                DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == selectedMonthKey
        }
        val monthSpentByCat = mutableMapOf<String, Double>()
        monthExpenseTxs.forEach { tx ->
            if (tx.splitItems.isNotEmpty()) {
                tx.splitItems.forEach { s ->
                    monthSpentByCat[s.categoryId] = (monthSpentByCat[s.categoryId] ?: 0.0) + s.amountInVnd
                }
            } else {
                monthSpentByCat[tx.categoryId] = (monthSpentByCat[tx.categoryId] ?: 0.0) + tx.amountInVnd
            }
        }

        val dayOfMonth = DateTimeHelper.currentDayOfMonth().coerceAtLeast(1)
        val monthBudgets = budgets.filter { it.monthKey == selectedMonthKey }
        val budgetStatuses = monthBudgets.map { b ->
            val spent = monthSpentByCat[b.categoryId] ?: 0.0
            val effectiveLimit = b.limitVnd + if (b.rolloverEnabled) b.rolloverBalanceVnd else 0.0
            val ratio = if (effectiveLimit > 0) (spent / effectiveLimit).toFloat() else 0f
            val projected = (spent / dayOfMonth) * daysCount
            BudgetStatus(
                budget = b,
                category = catMap[b.categoryId],
                spentVnd = spent,
                effectiveLimitVnd = effectiveLimit,
                progressRatio = ratio,
                projectedMonthEndVnd = projected,
                isOverThreshold = ratio * 100f >= b.alertThresholdPercent,
                isExceeded = spent > effectiveLimit
            )
        }.sortedByDescending { it.progressRatio }

        val totalBudgetLimit = budgetStatuses.sumOf { it.effectiveLimitVnd }
            .takeIf { it > 0 } ?: (profile.monthlyIncomeTarget * 0.8)
        val monthSpentTotal = monthExpenseTxs.sumOf { it.amountInVnd }
        val remainingDays = (daysCount - dayOfMonth + 1).coerceAtLeast(1)
        val safeToSpend = ((totalBudgetLimit - monthSpentTotal) / remainingDays).coerceAtLeast(0.0)

        // Savings rate & end-of-month forecast (for active period)
        val periodSavingsRate = if (periodIncome > 0.0) {
            (((periodIncome - periodExpense) / periodIncome) * 100.0).coerceIn(-100.0, 100.0)
        } else {
            0.0
        }
        val scopedMonthSpent = scopedTransactions.filter {
            it.txType == TxType.EXPENSE.name &&
                DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == selectedMonthKey
        }.sumOf { it.amountInVnd }
        val dailyAvgMonth = scopedMonthSpent / dayOfMonth.toDouble()
        val projectedMonthEnd = dailyAvgMonth * daysCount.toDouble()
        val savingsForecast = SavingsForecastStats(
            savingsRatePercent = periodSavingsRate,
            dailyAverageExpenseVnd = dailyAvgMonth,
            projectedMonthEndExpenseVnd = projectedMonthEnd,
            remainingDailyBudgetVnd = safeToSpend
        )

        // 50/30/20 summary for current month
        var needs = 0.0
        var wants = 0.0
        var savings = 0.0
        monthExpenseTxs.forEach { tx ->
            val group = catMap[tx.categoryId]?.ruleGroup
            when (group) {
                RuleGroup.NEEDS.name -> needs += tx.amountInVnd
                RuleGroup.WANTS.name -> wants += tx.amountInVnd
                RuleGroup.SAVINGS.name -> savings += tx.amountInVnd
                else -> needs += tx.amountInVnd
            }
        }
        val monthIncomeActual = allTransactions
            .filter { it.txType == TxType.INCOME.name && DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == selectedMonthKey }
            .sumOf { it.amountInVnd }
        val baseIncome = monthIncomeActual.takeIf { it > 0 } ?: profile.monthlyIncomeTarget
        val ruleSummary = Rule503020Summary(
            targetIncomeVnd = baseIncome,
            needsSpentVnd = needs,
            wantsSpentVnd = wants,
            savingsSpentVnd = savings,
            needsTargetVnd = baseIncome * 0.50,
            wantsTargetVnd = baseIncome * 0.30,
            savingsTargetVnd = baseIncome * 0.20
        )

        return AnalyticsSnapshot(
            periodIncomeVnd = periodIncome,
            periodExpenseVnd = periodExpense,
            prevPeriodExpenseVnd = prevExpense,
            expenseDeltaPercent = deltaPercent,
            activePeriodStartMs = activeStartMs,
            activePeriodEndMs = activeEndMs,
            periodTransactions = periodTxs,
            netWorthVnd = netWorth,
            totalAssetsVnd = assets,
            totalLiabilitiesVnd = liabilities,
            fixedExpenseVnd = fixedExpense,
            variableExpenseVnd = variableExpense,
            donutSlices = donutSlices,
            incomeDonutSlices = incomeDonutSlices,
            tagDonutSlices = tagDonutSlices,
            barSeries = barSeries,
            assetTrendSeries = assetTrendSeries,
            cumulativeCashflowSeries = cumulativeCashflowSeries,
            savingsRateSeries = savingsRateSeries,
            heatmapDays = heatmapDays,
            topTags = topTags,
            weekdayWeekend = weekdayWeekend,
            savingsForecast = savingsForecast,
            walletCashflows = walletCashflows,
            budgetStatuses = budgetStatuses,
            safeToSpendDailyVnd = safeToSpend,
            ruleSummary = ruleSummary
        )
    }

    private fun buildBarSeries(
        scopedTransactions: List<FinanceTransaction>,
        preset: TimeRangePreset,
        activeStartMs: Long?,
        activeEndMs: Long?
    ): List<BarPeriodPoint> {
        val customSpanDays = if (activeStartMs != null && activeEndMs != null) {
            ((activeEndMs - activeStartMs) / 86_400_000L).toInt() + 1
        } else {
            999
        }
        if (preset == TimeRangePreset.WEEK || (preset == TimeRangePreset.CUSTOM && customSpanDays <= 10)) {
            val endDay = activeEndMs ?: System.currentTimeMillis()
            val count = if (preset == TimeRangePreset.WEEK) 7 else customSpanDays.coerceIn(1, 10)
            val points = mutableListOf<BarPeriodPoint>()
            for (offset in (count - 1) downTo 0) {
                val targetMs = endDay - offset * 86_400_000L
                val s = DateTimeHelper.startOfDayMs(targetMs)
                val e = DateTimeHelper.endOfDayMs(targetMs)
                val dayTxs = scopedTransactions.filter { it.occurredAtEpochMs in s..e }
                val incTxs = dayTxs.filter { it.txType == TxType.INCOME.name }
                val expTxs = dayTxs.filter { it.txType == TxType.EXPENSE.name }
                val cal = Calendar.getInstance().apply { timeInMillis = s }
                val label = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
                points.add(
                    BarPeriodPoint(
                        label = label,
                        incomeVnd = incTxs.sumOf { it.amountInVnd },
                        expenseVnd = expTxs.sumOf { it.amountInVnd },
                        startEpochMs = s,
                        endEpochMs = e,
                        incomeCount = incTxs.size,
                        expenseCount = expTxs.size
                    )
                )
            }
            return points
        }

        val monthCount = if (preset == TimeRangePreset.YEAR || preset == TimeRangePreset.ALL) 12 else 6
        val recentMonths = DateTimeHelper.recentMonthKeys(monthCount)
        return recentMonths.map { mk ->
            val (s, e) = DateTimeHelper.monthRangeOf(mk)
            val monthTxs = scopedTransactions.filter { DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == mk }
            val incTxs = monthTxs.filter { it.txType == TxType.INCOME.name }
            val expTxs = monthTxs.filter { it.txType == TxType.EXPENSE.name }
            BarPeriodPoint(
                label = if (monthCount > 6) mk.substring(5) else mk.substring(5) + "/" + mk.substring(2, 4),
                incomeVnd = incTxs.sumOf { it.amountInVnd },
                expenseVnd = expTxs.sumOf { it.amountInVnd },
                startEpochMs = s,
                endEpochMs = e,
                incomeCount = incTxs.size,
                expenseCount = expTxs.size
            )
        }
    }

    // Financial Calculators
    fun compoundInterestFutureValue(
        principalVnd: Double,
        monthlyContributionVnd: Double,
        annualRatePercent: Double,
        years: Int
    ): Pair<Double, Double> {
        val months = (years * 12).coerceAtLeast(1)
        val monthlyRate = (annualRatePercent / 100.0) / 12.0
        val totalContributed = principalVnd + monthlyContributionVnd * months
        if (monthlyRate <= 0.0) return totalContributed to 0.0
        val factor = (1.0 + monthlyRate).pow(months)
        val fv = principalVnd * factor + monthlyContributionVnd * ((factor - 1.0) / monthlyRate)
        return fv to (fv - totalContributed).coerceAtLeast(0.0)
    }

    fun calculateMonthlyEmi(
        loanAmountVnd: Double,
        annualRatePercent: Double,
        months: Int
    ): Pair<Double, Double> {
        val n = months.coerceAtLeast(1)
        val r = (annualRatePercent / 100.0) / 12.0
        if (r <= 0.0) {
            val emi = loanAmountVnd / n
            return emi to 0.0
        }
        val factor = (1.0 + r).pow(n)
        val emi = loanAmountVnd * r * factor / (factor - 1.0)
        val totalInterest = (emi * n) - loanAmountVnd
        return emi to totalInterest.coerceAtLeast(0.0)
    }
}
