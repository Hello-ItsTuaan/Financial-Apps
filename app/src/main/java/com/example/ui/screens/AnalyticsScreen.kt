package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormatter
import com.example.core.DateTimeHelper
import com.example.core.ExportManager
import com.example.data.model.TxType
import com.example.ui.components.AssetTrendLineChart
import com.example.ui.components.GroupedIncomeExpenseBarChart
import com.example.ui.components.IconCatalog
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.SpendingHeatmapCalendar
import com.example.ui.state.FinanceDashboardData
import com.example.ui.state.TimeRangePreset
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.WarningAmber

private enum class DonutViewMode(val label: String) {
    EXPENSE("Chi tiêu"),
    INCOME("Thu nhập"),
    TAGS("Thẻ #tag")
}

private enum class TrendLineMode(val label: String) {
    NET_WORTH("Tài sản"),
    CASHFLOW("Dòng tiền"),
    SAVINGS_RATE("Tiết kiệm %")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    data: FinanceDashboardData,
    onSelectPreset: (TimeRangePreset) -> Unit,
    onSelectMonthKey: (String) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onSelectWalletId: (String?) -> Unit,
    onDrillDown: (
        txType: String?,
        categoryId: String?,
        tag: String?,
        walletId: String?,
        startMs: Long?,
        endMs: Long?
    ) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val privacy = data.profile.privacyMode
    val a = data.analytics
    val recentMonths = DateTimeHelper.recentMonthKeys(6)
    val catMap = remember(data.categories) { data.categories.associateBy { it.id } }
    val walletMap = remember(data.wallets) { data.wallets.associateBy { it.id } }

    var showDateRangeDialog by remember { mutableStateOf(false) }
    var donutMode by remember { mutableStateOf(DonutViewMode.EXPENSE) }
    var trendMode by remember { mutableStateOf(TrendLineMode.NET_WORTH) }

    val activePeriodSubtitle = remember(data.timePreset, data.selectedMonthKey, data.customDateRange) {
        if (data.timePreset == TimeRangePreset.CUSTOM && data.customDateRange != null) {
            "${DateTimeHelper.formatShortDate(data.customDateRange.first)} – ${DateTimeHelper.formatShortDate(data.customDateRange.second)}"
        } else if (data.timePreset == TimeRangePreset.MONTH) {
            "Tháng ${DateTimeHelper.monthLabelOf(data.selectedMonthKey)}"
        } else {
            data.timePreset.label
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Thống kê & Biểu đồ",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activePeriodSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            ExportManager.exportPdfAndShare(
                                context = context,
                                periodLabel = activePeriodSubtitle,
                                totalIncomeVnd = a.periodIncomeVnd,
                                totalExpenseVnd = a.periodExpenseVnd,
                                netWorthVnd = a.netWorthVnd,
                                transactions = a.periodTransactions,
                                categories = catMap
                            ).onSuccess { onStatusMessage("Đã xuất báo cáo PDF: $it") }
                                .onFailure { onStatusMessage("Lỗi xuất PDF: ${it.localizedMessage}") }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("analytics_export_pdf")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Xuất báo cáo PDF", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            ExportManager.exportCsvAndShare(
                                context = context,
                                transactions = a.periodTransactions,
                                wallets = walletMap,
                                categories = catMap
                            ).onSuccess { onStatusMessage("Đã xuất file Excel CSV: $it") }
                                .onFailure { onStatusMessage("Lỗi xuất CSV: ${it.localizedMessage}") }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("analytics_export_csv")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Xuất báo cáo Excel CSV", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Flexible Time & Wallet Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeRangePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = data.timePreset == preset,
                            onClick = {
                                if (preset == TimeRangePreset.CUSTOM) {
                                    showDateRangeDialog = true
                                } else {
                                    onSelectPreset(preset)
                                }
                            },
                            leadingIcon = if (preset == TimeRangePreset.CUSTOM) {
                                { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = {
                                if (preset == TimeRangePreset.CUSTOM && data.timePreset == TimeRangePreset.CUSTOM && data.customDateRange != null) {
                                    Text(
                                        "${DateTimeHelper.formatShortDate(data.customDateRange.first).take(5)}–${DateTimeHelper.formatShortDate(data.customDateRange.second).take(5)}"
                                    )
                                } else {
                                    Text(preset.label)
                                }
                            },
                            modifier = Modifier.testTag("analytics_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                if (data.timePreset == TimeRangePreset.MONTH) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recentMonths.forEach { mk ->
                            FilterChip(
                                selected = data.selectedMonthKey == mk,
                                onClick = { onSelectMonthKey(mk) },
                                label = { Text("Tháng ${DateTimeHelper.monthLabelOf(mk)}") }
                            )
                        }
                    }
                }

                // Wallet Scope Filter
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = data.analyticsWalletId == null,
                        onClick = { onSelectWalletId(null) },
                        label = { Text("Tất cả ví") },
                        modifier = Modifier.testTag("analytics_wallet_all")
                    )
                    data.wallets.filter { !it.archived }.forEach { w ->
                        FilterChip(
                            selected = data.analyticsWalletId == w.id,
                            onClick = {
                                onSelectWalletId(if (data.analyticsWalletId == w.id) null else w.id)
                            },
                            label = { Text(w.name) }
                        )
                    }
                }
            }
        }

        // Period Summary & Period-over-Period Delta
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnalyticsKpiCard(
                    title = "Tổng Thu",
                    value = CurrencyFormatter.formatCompactVnd(a.periodIncomeVnd, privacy),
                    subtitle = activePeriodSubtitle,
                    accent = IncomeGreen,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onDrillDown(
                                TxType.INCOME.name,
                                null,
                                null,
                                data.analyticsWalletId,
                                a.activePeriodStartMs,
                                a.activePeriodEndMs
                            )
                        }
                )
                val deltaText = a.expenseDeltaPercent?.let { pct ->
                    val sign = if (pct >= 0) "+" else ""
                    "$sign${pct.toInt()}% so với kỳ trước"
                } ?: "Chưa có dữ liệu kỳ trước"
                AnalyticsKpiCard(
                    title = "Tổng Chi",
                    value = CurrencyFormatter.formatCompactVnd(a.periodExpenseVnd, privacy),
                    subtitle = deltaText,
                    accent = ExpenseCoral,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onDrillDown(
                                TxType.EXPENSE.name,
                                null,
                                null,
                                data.analyticsWalletId,
                                a.activePeriodStartMs,
                                a.activePeriodEndMs
                            )
                        }
                )
            }
        }

        // 1. Multi-mode Donut Chart with Drill-down
        item {
            ChartContainerCard(
                title = "Phân bổ dòng tiền theo cấu trúc",
                subtitle = "Chạm lát cắt để xem chi tiết & lọc thẳng sang danh sách giao dịch"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DonutViewMode.entries.forEach { mode ->
                        FilterChip(
                            selected = donutMode == mode,
                            onClick = { donutMode = mode },
                            label = { Text(mode.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                val (slices, totalVal, centerLbl) = when (donutMode) {
                    DonutViewMode.EXPENSE -> Triple(a.donutSlices, a.periodExpenseVnd, "Tổng chi")
                    DonutViewMode.INCOME -> Triple(a.incomeDonutSlices, a.periodIncomeVnd, "Tổng thu")
                    DonutViewMode.TAGS -> Triple(
                        a.tagDonutSlices,
                        a.tagDonutSlices.sumOf { it.amountVnd },
                        "Theo #tag"
                    )
                }
                InteractiveDonutChart(
                    slices = slices,
                    totalExpenseVnd = totalVal,
                    privacyMode = privacy,
                    centerLabel = centerLbl,
                    onInspectSlice = { slice ->
                        if (slice.isTagSlice) {
                            onDrillDown(
                                TxType.EXPENSE.name,
                                null,
                                slice.categoryId,
                                data.analyticsWalletId,
                                a.activePeriodStartMs,
                                a.activePeriodEndMs
                            )
                        } else {
                            onDrillDown(
                                if (donutMode == DonutViewMode.INCOME) TxType.INCOME.name else TxType.EXPENSE.name,
                                slice.categoryId,
                                null,
                                data.analyticsWalletId,
                                a.activePeriodStartMs,
                                a.activePeriodEndMs
                            )
                        }
                    }
                )
            }
        }

        // 2. Adaptive Grouped Bar Chart: Income vs Expense + Drill-down
        item {
            val barSubtitle = if (data.timePreset == TimeRangePreset.WEEK) {
                "So sánh dòng tiền từng ngày trong 7 ngày qua"
            } else {
                "Chạm cột kỳ để đối chiếu Thu – Chi và lọc giao dịch của kỳ đó"
            }
            ChartContainerCard(
                title = "So sánh Thu – Chi theo thời gian",
                subtitle = barSubtitle
            ) {
                GroupedIncomeExpenseBarChart(
                    points = a.barSeries,
                    privacyMode = privacy,
                    onInspectPeriod = { pt ->
                        onDrillDown(
                            null,
                            null,
                            null,
                            data.analyticsWalletId,
                            pt.startEpochMs,
                            pt.endEpochMs
                        )
                    }
                )
            }
        }

        // 3. Multi-mode Line Chart: Net Worth / Cumulative Cashflow / Savings Rate
        item {
            ChartContainerCard(
                title = "Biểu đồ xu hướng tài chính",
                subtitle = "Theo dõi diễn biến Tài sản ròng, Dòng tiền tích lũy và Tỷ lệ tiết kiệm"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendLineMode.entries.forEach { mode ->
                        FilterChip(
                            selected = trendMode == mode,
                            onClick = { trendMode = mode },
                            label = { Text(mode.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                val (linePoints, isPct) = when (trendMode) {
                    TrendLineMode.NET_WORTH -> a.assetTrendSeries to false
                    TrendLineMode.CASHFLOW -> a.cumulativeCashflowSeries to false
                    TrendLineMode.SAVINGS_RATE -> a.savingsRateSeries to true
                }
                AssetTrendLineChart(
                    points = linePoints,
                    privacyMode = privacy,
                    isPercentage = isPct
                )
            }
        }

        // 4. Calendar Heatmap with Day Drill-down
        item {
            ChartContainerCard(
                title = "Bản đồ nhiệt chi tiêu (${DateTimeHelper.monthLabelOf(data.selectedMonthKey)})",
                subtitle = "Chạm ngày bất kỳ để xem mức chi & mở giao dịch trong ngày"
            ) {
                SpendingHeatmapCalendar(
                    days = a.heatmapDays,
                    privacyMode = privacy,
                    onInspectDay = { day ->
                        onDrillDown(
                            TxType.EXPENSE.name,
                            null,
                            null,
                            data.analyticsWalletId,
                            day.dateStartMs,
                            day.dateEndMs
                        )
                    }
                )
            }
        }

        // 5. Habit Lens 1: Savings Rate & Month-End Forecast
        item {
            val sf = a.savingsForecast
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tỷ lệ Tiết kiệm & Dự báo Cuối tháng", style = MaterialTheme.typography.titleMedium)
                    }
                    val rateRatio = (sf.savingsRatePercent / 100.0).toFloat().coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tỷ lệ giữ lại trong kỳ", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (privacy) "••%" else "${sf.savingsRatePercent.toInt()}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (sf.savingsRatePercent >= 20.0) IncomeGreen else WarningAmber
                        )
                    }
                    LinearProgressIndicator(
                        progress = { rateRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (sf.savingsRatePercent >= 20.0) IncomeGreen else WarningAmber,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TB chi / ngày", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(
                                CurrencyFormatter.formatCompactVnd(sf.dailyAverageExpenseVnd, privacy),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Dự báo cuối tháng", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(
                                CurrencyFormatter.formatCompactVnd(sf.projectedMonthEndExpenseVnd, privacy),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = ExpenseCoral,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 6. Habit Lens 2: Weekday vs Weekend + Top #tags
        item {
            val ww = a.weekdayWeekend
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Weekend, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Thói quen Ngày thường vs Cuối tuần", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Ngày thường (T2–T6)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    CurrencyFormatter.formatCompactVnd(ww.weekdayTotalVnd, privacy),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${ww.weekdayTxCount} GD • TB ${CurrencyFormatter.formatCompactVnd(ww.weekdayAvgPerTxVnd, privacy)}/lần",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarningAmber.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Cuối tuần (T7–CN)", style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    CurrencyFormatter.formatCompactVnd(ww.weekendTotalVnd, privacy),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold),
                                    color = WarningAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${ww.weekendTxCount} GD • TB ${CurrencyFormatter.formatCompactVnd(ww.weekendAvgPerTxVnd, privacy)}/lần",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (ww.peakDayTotalVnd > 0.0) {
                        Text(
                            text = "Ngày tiêu nhiều nhất trong tuần: ${ww.peakDayLabel} (${CurrencyFormatter.formatVnd(ww.peakDayTotalVnd, privacy)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Top thẻ #tag chi tiêu nhiều nhất", style = MaterialTheme.typography.titleSmall)
                    }
                    if (a.topTags.isEmpty()) {
                        Text(
                            text = "Chưa có giao dịch gắn #tag trong kỳ này. Hãy thêm #tag khi ghi chi tiêu để theo dõi thói quen chi tiết.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            a.topTags.forEach { ts ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onDrillDown(
                                            TxType.EXPENSE.name,
                                            null,
                                            ts.tag,
                                            data.analyticsWalletId,
                                            a.activePeriodStartMs,
                                            a.activePeriodEndMs
                                        )
                                    },
                                    label = {
                                        Text("#${ts.tag} • ${CurrencyFormatter.formatCompactVnd(ts.amountVnd, privacy)} (${ts.txCount})")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Habit Lens 3: Per-Wallet Cashflow Variation
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Biến động Thu – Chi theo từng Ví", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Chạm vào ví để xem toàn bộ giao dịch của ví đó trong kỳ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    a.walletCashflows.forEach { wc ->
                        val dotColor = IconCatalog.parseColor(wc.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDrillDown(
                                        null,
                                        null,
                                        null,
                                        wc.walletId,
                                        a.activePeriodStartMs,
                                        a.activePeriodEndMs
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(wc.walletName, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = CurrencyFormatter.formatVnd(wc.netVnd, privacy, showSign = true),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (wc.netVnd >= 0) IncomeGreen else ExpenseCoral
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Vào: ${CurrencyFormatter.formatCompactVnd(wc.incomeVnd, privacy)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IncomeGreen
                                    )
                                    Text(
                                        "Ra: ${CurrencyFormatter.formatCompactVnd(wc.expenseVnd, privacy)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ExpenseCoral
                                    )
                                    Text(
                                        "${wc.txCount} giao dịch",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Fixed vs Variable & Net Worth Breakdown
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Cơ cấu Chi phí Cố định vs Biến đổi", style = MaterialTheme.typography.titleMedium)
                    val total = (a.fixedExpenseVnd + a.variableExpenseVnd).coerceAtLeast(1.0)
                    val fixedRatio = (a.fixedExpenseVnd / total).toFloat().coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { fixedRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = TransferBlue,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cố định: ${CurrencyFormatter.formatCompactVnd(a.fixedExpenseVnd, privacy)} (${(fixedRatio * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TransferBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Biến đổi: ${CurrencyFormatter.formatCompactVnd(a.variableExpenseVnd, privacy)} (${((1f - fixedRatio) * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tổng hợp Tài sản ròng", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tài sản: ${CurrencyFormatter.formatCompactVnd(a.totalAssetsVnd, privacy)}",
                            color = IncomeGreen,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Nợ: ${CurrencyFormatter.formatCompactVnd(a.totalLiabilitiesVnd, privacy)}",
                            color = ExpenseCoral,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showDateRangeDialog) {
        val initialStart = data.customDateRange?.first ?: (System.currentTimeMillis() - 14L * 86_400_000L)
        val initialEnd = data.customDateRange?.second ?: System.currentTimeMillis()
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialStart,
            initialSelectedEndDateMillis = initialEnd
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            onSelectCustomRange(s, e)
                        }
                        showDateRangeDialog = false
                    },
                    enabled = pickerState.selectedStartDateMillis != null
                ) {
                    Text("Áp dụng")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("Hủy")
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        "Chọn khoảng thời gian phân tích",
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                modifier = Modifier.height(460.dp)
            )
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartContainerCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
