package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormatter
import com.example.core.DateTimeHelper
import com.example.ui.components.AssetTrendLineChart
import com.example.ui.components.GroupedIncomeExpenseBarChart
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.SpendingHeatmapCalendar
import com.example.ui.state.FinanceDashboardData
import com.example.ui.state.TimeRangePreset
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TransferBlue

@Composable
fun AnalyticsScreen(
    data: FinanceDashboardData,
    onSelectPreset: (TimeRangePreset) -> Unit,
    onSelectMonthKey: (String) -> Unit
) {
    val privacy = data.profile.privacyMode
    val a = data.analytics
    val recentMonths = DateTimeHelper.recentMonthKeys(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Thống kê & Biểu đồ nâng cao", style = MaterialTheme.typography.titleLarge)
        }

        // Flexible Time Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeRangePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = data.timePreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.label) }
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
                    subtitle = "Kỳ ${data.timePreset.label}",
                    accent = IncomeGreen,
                    modifier = Modifier.weight(1f)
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
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 1. Donut Chart: Phân bổ chi phí theo danh mục
        item {
            ChartContainerCard(
                title = "Phân bổ chi phí theo danh mục",
                subtitle = "Chạm vào từng lát cắt hoặc nhãn để xem chi tiết"
            ) {
                InteractiveDonutChart(
                    slices = a.donutSlices,
                    totalExpenseVnd = a.periodExpenseVnd,
                    privacyMode = privacy
                )
            }
        }

        // 2. Grouped Bar Chart: So sánh Thu - Chi qua các tháng
        item {
            ChartContainerCard(
                title = "So sánh Thu - Chi qua các tháng",
                subtitle = "Chạm vào cột tháng để đối chiếu dòng tiền vào & ra"
            ) {
                GroupedIncomeExpenseBarChart(
                    points = a.barSeries,
                    privacyMode = privacy
                )
            }
        }

        // 3. Line Chart: Xu hướng Tài sản ròng
        item {
            ChartContainerCard(
                title = "Xu hướng Tài sản ròng",
                subtitle = "Biến động tổng tài sản (Ví + Cho vay - Nợ) qua 6 tháng"
            ) {
                AssetTrendLineChart(
                    points = a.assetTrendSeries,
                    privacyMode = privacy
                )
            }
        }

        // 4. Calendar Heatmap: Bản đồ nhiệt chi tiêu theo ngày
        item {
            ChartContainerCard(
                title = "Bản đồ nhiệt chi tiêu (${DateTimeHelper.monthLabelOf(data.selectedMonthKey)})",
                subtitle = "Chạm từng ngày để kiểm tra mức chi đậm/nhạt"
            ) {
                SpendingHeatmapCalendar(
                    days = a.heatmapDays,
                    privacyMode = privacy
                )
            }
        }

        // 5. Fixed vs Variable & Net Worth Breakdown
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Cố định: ${CurrencyFormatter.formatCompactVnd(a.fixedExpenseVnd, privacy)} (${(fixedRatio * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TransferBlue
                        )
                        Text(
                            text = "Biến đổi: ${CurrencyFormatter.formatCompactVnd(a.variableExpenseVnd, privacy)} (${((1f - fixedRatio) * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tổng hợp Tài sản ròng", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tổng Tài sản có: ${CurrencyFormatter.formatVnd(a.totalAssetsVnd, privacy)}", color = IncomeGreen, style = MaterialTheme.typography.bodySmall)
                        Text("Nợ phải trả: ${CurrencyFormatter.formatVnd(a.totalLiabilitiesVnd, privacy)}", color = ExpenseCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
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
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
