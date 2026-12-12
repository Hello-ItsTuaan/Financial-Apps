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
    ALL("Tất cả")
}

data class DonutSlice(
    val categoryId: String,
    val label: String,
    val amountVnd: Double,
    val colorHex: String,
    val percentage: Float
)

data class BarPeriodPoint(
    val label: String,
    val incomeVnd: Double,
    val expenseVnd: Double
)

data class LineTrendPoint(
    val label: String,
    val valueVnd: Double
)

data class HeatmapDay(
    val dayOfMonth: Int,
    val amountVnd: Double,
    val intensity: Float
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
    val netWorthVnd: Double,
    val totalAssetsVnd: Double,
    val totalLiabilitiesVnd: Double,
    val fixedExpenseVnd: Double,
    val variableExpenseVnd: Double,
    val donutSlices: List<DonutSlice>,
    val barSeries: List<BarPeriodPoint>,
    val assetTrendSeries: List<LineTrendPoint>,
    val heatmapDays: List<HeatmapDay>,
    val budgetStatuses: List<BudgetStatus>,
    val safeToSpendDailyVnd: Double,
    val ruleSummary: Rule503020Summary
)

object AnalyticsEngine {

    fun filterByPreset(
        transactions: List<FinanceTransaction>,
        preset: TimeRangePreset,
        selectedMonthKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<FinanceTransaction>, List<FinanceTransaction>> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return when (preset) {
            TimeRangePreset.WEEK -> {
                val end = nowMs
                val start = nowMs - 7L * 86_400_000L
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
                val end = nowMs
                val start = nowMs - 90L * 86_400_000L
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
        selectedMonthKey: String
    ): AnalyticsSnapshot {
        val rates = profile.exchangeRates
        val catMap = categories.associateBy { it.id }

        val (periodTxs, prevTxs) = filterByPreset(allTransactions, preset, selectedMonthKey)

        val periodIncome = periodTxs.filter { it.txType == TxType.INCOME.name }.sumOf { it.amountInVnd }
        val periodExpense = periodTxs.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amountInVnd }
        val prevExpense = prevTxs.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amountInVnd }
        val deltaPercent = if (prevExpense > 0.0) {
            ((periodExpense - prevExpense) / prevExpense) * 100.0
        } else {
            null
        }

        // Net worth across wallets + active debts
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

        // Fixed vs variable expenses
        var fixedExpense = 0.0
        var variableExpense = 0.0
        val categoryTotals = mutableMapOf<String, Double>()

        periodTxs.filter { it.txType == TxType.EXPENSE.name }.forEach { tx ->
            if (tx.splitItems.isNotEmpty()) {
                tx.splitItems.forEach { split ->
                    val c = catMap[split.categoryId]
                    if (c?.fixedCost == true) fixedExpense += split.amountInVnd else variableExpense += split.amountInVnd
                    categoryTotals[split.categoryId] = (categoryTotals[split.categoryId] ?: 0.0) + split.amountInVnd
                }
            } else {
                val c = catMap[tx.categoryId]
                if (c?.fixedCost == true) fixedExpense += tx.amountInVnd else variableExpense += tx.amountInVnd
                categoryTotals[tx.categoryId] = (categoryTotals[tx.categoryId] ?: 0.0) + tx.amountInVnd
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
                    percentage = (amount / totalCatExpense).toFloat()
                )
            }

        // Monthly bar series (last 6 months)
        val recentMonths = DateTimeHelper.recentMonthKeys(6)
        val barSeries = recentMonths.map { mk ->
            val monthTxs = allTransactions.filter { DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == mk }
            BarPeriodPoint(
                label = mk.substring(5) + "/" + mk.substring(2, 4),
                incomeVnd = monthTxs.filter { it.txType == TxType.INCOME.name }.sumOf { it.amountInVnd },
                expenseVnd = monthTxs.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amountInVnd }
            )
        }

        // Asset trend line series across the 6 months ending at current Net Worth
        val netChangesDesc = barSeries.reversed().map { it.incomeVnd - it.expenseVnd }
        val reconstructedReversed = mutableListOf<Double>()
        var runningWorth = netWorth
        for (i in barSeries.indices) {
            reconstructedReversed.add(runningWorth)
            runningWorth -= netChangesDesc[i]
        }
        val assetTrendSeries = barSeries.zip(reconstructedReversed.reversed()).map { (pt, worth) ->
            LineTrendPoint(label = pt.label, valueVnd = worth)
        }

        // Heatmap for selected month
        val daysCount = DateTimeHelper.daysInMonth(selectedMonthKey)
        val dailySums = DoubleArray(daysCount + 1)
        allTransactions
            .filter {
                it.txType == TxType.EXPENSE.name &&
                    DateTimeHelper.monthKeyOf(it.occurredAtEpochMs) == selectedMonthKey
            }
            .forEach { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.occurredAtEpochMs }
                val dom = c.get(Calendar.DAY_OF_MONTH).coerceIn(1, daysCount)
                dailySums[dom] += tx.amountInVnd
            }
        val maxDaySpend = dailySums.maxOrNull()?.takeIf { it > 0 } ?: 1.0
        val heatmapDays = (1..daysCount).map { dom ->
            HeatmapDay(
                dayOfMonth = dom,
                amountVnd = dailySums[dom],
                intensity = (dailySums[dom] / maxDaySpend).toFloat().coerceIn(0f, 1f)
            )
        }

        // Budgets for selectedMonthKey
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
            netWorthVnd = netWorth,
            totalAssetsVnd = assets,
            totalLiabilitiesVnd = liabilities,
            fixedExpenseVnd = fixedExpense,
            variableExpenseVnd = variableExpense,
            donutSlices = donutSlices,
            barSeries = barSeries,
            assetTrendSeries = assetTrendSeries,
            heatmapDays = heatmapDays,
            budgetStatuses = budgetStatuses,
            safeToSpendDailyVnd = safeToSpend,
            ruleSummary = ruleSummary
        )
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
