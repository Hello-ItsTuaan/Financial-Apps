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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormatter
import com.example.data.model.Budget
import com.example.data.model.BudgetMode
import com.example.data.model.CoolingDecision
import com.example.data.model.TxType
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.Rule503020Card
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningAmber

@Composable
fun BudgetsScreen(
    data: FinanceDashboardData,
    onSetBudgetMode: (BudgetMode) -> Unit,
    onSaveBudget: (Budget) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onSetIncomeTarget: (Double) -> Unit,
    onIncrementNoSpend: () -> Unit,
    onResetNoSpend: () -> Unit,
    onAddCoolingItem: (String, Double, Int) -> Unit,
    onResolveCoolingItem: (String, CoolingDecision) -> Unit
) {
    val privacy = data.profile.privacyMode
    val activeMode = safeEnumValueOf(data.profile.budgetMode, BudgetMode.CATEGORY)
    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var showCoolingDialog by remember { mutableStateOf(false) }
    var showIncomeDialog by remember { mutableStateOf(false) }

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
                Text(
                    text = "Ngân sách tháng ${data.selectedMonthKey}",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                FilledTonalButton(
                    onClick = { showAddBudgetDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_budget_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Mode Switcher: Category / 50-30-20 / Zero-Based (Scrollable chips - zero clipping)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BudgetMode.entries.forEach { mode ->
                    FilterChip(
                        selected = activeMode == mode,
                        onClick = { onSetBudgetMode(mode) },
                        label = { Text(mode.label, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        // Mode-specific summary card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (activeMode) {
                        BudgetMode.CATEGORY -> {
                            val totalLimit = data.analytics.budgetStatuses.sumOf { it.effectiveLimitVnd }
                            val totalSpent = data.analytics.budgetStatuses.sumOf { it.spentVnd }
                            Text("Tổng quan hạn mức chi tiêu", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Đã chi: ${CurrencyFormatter.formatCompactVnd(totalSpent, privacy)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Hạn mức: ${CurrencyFormatter.formatCompactVnd(totalLimit, privacy)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = "Mức chi an toàn hôm nay: ${CurrencyFormatter.formatVnd(data.analytics.safeToSpendDailyVnd, privacy)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        BudgetMode.RULE_50_30_20 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Phân bổ 50/30/20",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { showIncomeDialog = true }) {
                                    Text("Sửa thu nhập", maxLines = 1, softWrap = false)
                                }
                            }
                            Rule503020Card(summary = data.analytics.ruleSummary, privacyMode = privacy)
                        }
                        BudgetMode.ZERO_BASED -> {
                            val totalAllocated = data.analytics.budgetStatuses.sumOf { it.effectiveLimitVnd }
                            val unallocated = data.profile.monthlyIncomeTarget - totalAllocated
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Phân bổ hết thu nhập",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { showIncomeDialog = true }) {
                                    Text("Thu: ${CurrencyFormatter.formatCompactVnd(data.profile.monthlyIncomeTarget, privacy)}", maxLines = 1, softWrap = false)
                                }
                            }
                            Text(
                                text = if (unallocated >= 0) {
                                    "Chưa phân bổ: ${CurrencyFormatter.formatVnd(unallocated, privacy)} (hãy chia về 0 ₫)"
                                } else {
                                    "Phân bổ vượt thu nhập: ${CurrencyFormatter.formatVnd(-unallocated, privacy)}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (unallocated == 0.0) IncomeGreen else if (unallocated > 0) WarningAmber else ExpenseCoral
                            )
                        }
                    }
                }
            }
        }

        // Category Budget Cards with Burn Rate & Rollover
        items(data.analytics.budgetStatuses, key = { it.budget.id }) { status ->
            val color = when {
                status.isExceeded -> ExpenseCoral
                status.isOverThreshold -> WarningAmber
                else -> IncomeGreen
            }
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = status.category?.name ?: status.budget.categoryId,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${CurrencyFormatter.formatVnd(status.spentVnd, privacy)} / ${CurrencyFormatter.formatVnd(status.effectiveLimitVnd, privacy)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = color
                            )
                        }
                        IconButton(onClick = { onDeleteBudget(status.budget.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa ngân sách")
                        }
                    }

                    LinearProgressIndicator(
                        progress = { status.progressRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = color,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dự kiến: ${CurrencyFormatter.formatCompactVnd(status.projectedMonthEndVnd, privacy)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status.projectedMonthEndVnd > status.effectiveLimitVnd) ExpenseCoral
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Chuyển dư", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = status.budget.rolloverEnabled,
                                onCheckedChange = { enabled ->
                                    onSaveBudget(status.budget.copy(rolloverEnabled = enabled))
                                }
                            )
                        }
                    }
                }
            }
        }

        // No-Spend Challenge Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Thử thách Ngày Không Chi Tiêu", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Chuỗi hiện tại: ${data.profile.noSpendStreak} ngày",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetNoSpend,
                            modifier = Modifier.weight(1f)
                        ) { Text("Làm lại", maxLines = 1, softWrap = false) }
                        Button(
                            onClick = onIncrementNoSpend,
                            modifier = Modifier.weight(1f)
                        ) { Text("+1 ngày", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }

        // Impulse Cooling-Off Wishlist (Chống mua sắm bốc đồng)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hộp chờ chống mua bốc đồng", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = { showCoolingDialog = true }) {
                    Text("+ Thêm món", maxLines = 1, softWrap = false)
                }
            }
        }

        items(data.wishlist, key = { it.id }) { item ->
            val elapsedHours = ((System.currentTimeMillis() - item.addedEpochMs) / 3_600_000L).toInt()
            val remainingHours = (item.coolingHours - elapsedHours).coerceAtLeast(0)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = CurrencyFormatter.formatVnd(item.priceVnd, privacy),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (item.decision == CoolingDecision.WAITING.name) {
                        Text(
                            text = if (remainingHours > 0) "Còn chờ $remainingHours giờ để suy nghĩ kỹ" else "Đã hết thời gian chờ!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onResolveCoolingItem(item.id, CoolingDecision.SKIPPED) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Bỏ qua", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onResolveCoolingItem(item.id, CoolingDecision.BOUGHT) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Vẫn mua", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        val dec = safeEnumValueOf(item.decision, CoolingDecision.SKIPPED)
                        Text(dec.label, style = MaterialTheme.typography.labelMedium, color = IncomeGreen)
                    }
                }
            }
        }
    }

    if (showAddBudgetDialog) {
        val expenseCats = data.categories.filter { it.txType == TxType.EXPENSE.name }
        var selectedCatId by remember { mutableStateOf(expenseCats.firstOrNull()?.id.orEmpty()) }
        var limitText by remember { mutableStateOf("3000000") }
        var rollover by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text("Thiết lập ngân sách danh mục") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Chọn danh mục:", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        expenseCats.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCatId == cat.id,
                                        onClick = { selectedCatId = cat.id },
                                        label = { Text(cat.name) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it.filter { c -> c.isDigit() } },
                        label = { Text("Hạn mức tháng (VND)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chuyển số dư sang tháng sau")
                        Switch(checked = rollover, onCheckedChange = { rollover = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limit = limitText.toDoubleOrNull() ?: 0.0
                        if (limit > 0 && selectedCatId.isNotBlank()) {
                            onSaveBudget(
                                Budget(
                                    categoryId = selectedCatId,
                                    monthKey = data.selectedMonthKey,
                                    limitVnd = limit,
                                    rolloverEnabled = rollover
                                )
                            )
                            showAddBudgetDialog = false
                        }
                    }
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBudgetDialog = false }) { Text("Hủy") }
            }
        )
    }

    if (showIncomeDialog) {
        var targetText by remember { mutableStateOf(data.profile.monthlyIncomeTarget.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { showIncomeDialog = false },
            title = { Text("Thu nhập mục tiêu hàng tháng") },
            text = {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { c -> c.isDigit() } },
                    label = { Text("Số tiền (VND)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = targetText.toDoubleOrNull() ?: 0.0
                    onSetIncomeTarget(v)
                    showIncomeDialog = false
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showIncomeDialog = false }) { Text("Hủy") }
            }
        )
    }

    if (showCoolingDialog) {
        var title by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("") }
        var hoursText by remember { mutableStateOf("48") }
        AlertDialog(
            onDismissRequest = { showCoolingDialog = false },
            title = { Text("Thêm món muốn mua vào hộp chờ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên món đồ") }, singleLine = true)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                        label = { Text("Giá dự kiến (VND)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it.filter { c -> c.isDigit() } },
                        label = { Text("Số giờ suy nghĩ (vd: 24, 48)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    val hrs = hoursText.toIntOrNull()?.coerceIn(1, 720) ?: 48
                    if (title.isNotBlank() && price > 0) {
                        onAddCoolingItem(title, price, hrs)
                        showCoolingDialog = false
                    }
                }) { Text("Thêm") }
            },
            dismissButton = {
                TextButton(onClick = { showCoolingDialog = false }) { Text("Hủy") }
            }
        )
    }
}
