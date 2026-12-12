package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormatter
import com.example.core.DateTimeHelper
import com.example.data.model.FinanceTransaction
import com.example.data.model.QuickTemplate
import com.example.data.model.RecurringBill
import com.example.data.model.TxType
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.IconCatalog
import com.example.ui.components.Rule503020Card
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.WarningAmber

@Composable
fun HomeScreen(
    data: FinanceDashboardData,
    onTogglePrivacy: () -> Unit,
    onQuickTemplateClick: (QuickTemplate) -> Unit,
    onPayBill: (RecurringBill) -> Unit,
    onOpenAddTransaction: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenTransactions: () -> Unit
) {
    val privacy = data.profile.privacyMode
    val analytics = data.analytics
    val catMap = data.categories.associateBy { it.id }
    val walletMap = data.wallets.associateBy { it.id }

    val now = System.currentTimeMillis()
    val upcomingBills = data.bills.filter { bill ->
        bill.active && (bill.nextDueEpochMs - now) <= bill.reminderDaysBefore.coerceAtLeast(3) * 86_400_000L
    }
    val budgetAlerts = analytics.budgetStatuses.filter { it.isOverThreshold }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Net Worth & Cashflow Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0D9488))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Tài sản ròng hiện tại",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyFormatter.formatVnd(analytics.netWorthVnd, privacy),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                        IconButton(
                            onClick = onTogglePrivacy,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .testTag("privacy_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (privacy) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Ẩn hoặc hiện số dư",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetricPill(
                            label = "Thu kỳ này",
                            value = CurrencyFormatter.formatCompactVnd(analytics.periodIncomeVnd, privacy),
                            accent = EmeraldMint,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricPill(
                            label = "Chi kỳ này",
                            value = CurrencyFormatter.formatCompactVnd(analytics.periodExpenseVnd, privacy),
                            accent = Color(0xFFFCA5A5),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricPill(
                            label = "An toàn/ngày",
                            value = CurrencyFormatter.formatCompactVnd(analytics.safeToSpendDailyVnd, privacy),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Quick Templates (1-Tap Logging)
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ghi nhanh 1 chạm", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onOpenAddTransaction) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nhập tùy chỉnh")
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    data.templates.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onQuickTemplateClick(tpl) }
                                .testTag("quick_template_${tpl.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(tpl.title, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = CurrencyFormatter.formatCompactVnd(tpl.amountInVnd, privacy),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (tpl.txType == TxType.INCOME.name) IncomeGreen else ExpenseCoral
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Upcoming Bill Reminders
        if (upcomingBills.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TransferBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nhắc nhở hóa đơn sắp đến hạn", style = MaterialTheme.typography.titleMedium)
                        }
                        upcomingBills.take(3).forEach { bill ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Hạn ${DateTimeHelper.formatShortDate(bill.nextDueEpochMs)} • ${CurrencyFormatter.formatCurrency(bill.amount, bill.currencyCode, privacy)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(onClick = { onPayBill(bill) }) {
                                    Text("Thanh toán")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Budget Threshold Alerts
        if (budgetAlerts.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = WarningAmber.copy(alpha = 0.14f)
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cảnh báo ngân sách", style = MaterialTheme.typography.titleMedium)
                        }
                        budgetAlerts.take(3).forEach { st ->
                            val pct = (st.progressRatio * 100).toInt()
                            Text(
                                text = "• ${st.category?.name ?: "Danh mục"} đã dùng $pct% (${CurrencyFormatter.formatCompactVnd(st.spentVnd, privacy)} / ${CurrencyFormatter.formatCompactVnd(st.effectiveLimitVnd, privacy)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (st.isExceeded) ExpenseCoral else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 5. 50/30/20 Snapshot + AI Coach Shortcut
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cân đối 50/30/20 tháng ${data.selectedMonthKey}", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onOpenAnalytics) {
                            Text("Xem biểu đồ")
                        }
                    }
                    Rule503020Card(summary = analytics.ruleSummary, privacyMode = privacy)
                    FilledTonalButton(
                        onClick = onOpenAiCoach,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nhờ Trợ lý AI phân tích thói quen chi tiêu")
                    }
                }
            }
        }

        // 6. Recent Transactions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Giao dịch gần đây", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenTransactions) {
                    Text("Xem tất cả (${data.transactions.size})")
                }
            }
        }

        if (data.transactions.isEmpty()) {
            item {
                EmptyFinanceState(
                    title = "Sổ chi tiêu của bạn đang trống",
                    subtitle = "Nhấn nút (+) hoặc chọn Mẫu ghi nhanh ở trên để ghi nhận giao dịch đầu tiên."
                )
            }
        } else {
            items(data.transactions.take(6), key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    categoryName = catMap[tx.categoryId]?.name ?: if (tx.txType == TxType.TRANSFER.name) "Chuyển khoản" else "Khác",
                    categoryColor = catMap[tx.categoryId]?.colorHex ?: "#0284C7",
                    categoryIcon = catMap[tx.categoryId]?.iconName ?: "category",
                    walletName = walletMap[tx.walletId]?.name ?: "Ví",
                    privacyMode = privacy,
                    onClick = onOpenTransactions
                )
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransactionRowCard(
    tx: FinanceTransaction,
    categoryName: String,
    categoryColor: String,
    categoryIcon: String,
    walletName: String,
    privacyMode: Boolean,
    onClick: () -> Unit
) {
    val dotColor = IconCatalog.parseColor(categoryColor)
    val amountColor = when (tx.txType) {
        TxType.INCOME.name -> IncomeGreen
        TxType.TRANSFER.name -> TransferBlue
        else -> ExpenseCoral
    }
    val prefix = when (tx.txType) {
        TxType.INCOME.name -> "+"
        TxType.EXPENSE.name -> "-"
        else -> "⇄ "
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(dotColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconCatalog.iconFor(categoryIcon),
                    contentDescription = categoryName,
                    tint = dotColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!tx.subcategory.isNullOrBlank()) "$categoryName • ${tx.subcategory}" else categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val desc = listOfNotNull(
                    walletName,
                    tx.merchant?.takeIf { it.isNotBlank() },
                    tx.note?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.tags.isNotEmpty() || tx.splitItems.isNotEmpty()) {
                    Text(
                        text = buildString {
                            if (tx.splitItems.isNotEmpty()) append("[Chia ${tx.splitItems.size} mục] ")
                            append(tx.tags.joinToString(" ") { "#$it" })
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$prefix${CurrencyFormatter.formatVnd(tx.amountInVnd, privacyMode)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = amountColor
                )
                if (tx.currencyCode != "VND") {
                    Text(
                        text = CurrencyFormatter.formatCurrency(tx.originalAmount, tx.currencyCode, privacyMode),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${DateTimeHelper.formatShortDate(tx.occurredAtEpochMs)} ${DateTimeHelper.formatTime(tx.occurredAtEpochMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
