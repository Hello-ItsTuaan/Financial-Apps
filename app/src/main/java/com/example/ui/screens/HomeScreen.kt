package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CurrencyFormatter
import com.example.core.DateTimeHelper
import com.example.data.model.FinanceTransaction
import com.example.data.model.QuickTemplate
import com.example.data.model.RecurringBill
import com.example.data.model.TxType
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.IconCatalog
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.Rule503020Card
import com.example.ui.components.TourAnchorRegistry
import com.example.ui.components.TourTargetId
import com.example.ui.components.tourTarget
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
    tourRegistry: TourAnchorRegistry? = null,
    onTogglePrivacy: () -> Unit,
    onQuickTemplateClick: (QuickTemplate) -> Unit,
    onPayBill: (RecurringBill) -> Unit,
    onOpenAddTransaction: (TxType) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenTransactions: () -> Unit
) {
    val privacy = data.profile.privacyMode
    val largeText = data.profile.largeTextMode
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Personal Greeting & Direct Shortcuts
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .tourTarget(TourTargetId.TOP_PROFILE_SETTINGS, tourRegistry)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenSettings)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatarView(
                        avatarUri = data.profile.avatarUri,
                        displayName = data.profile.displayName,
                        size = if (largeText) 48.dp else 42.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        val greetingName = data.profile.displayName.ifBlank { "Bạn" }
                        Text(
                            text = "Chào $greetingName",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sourceLine = if (data.profile.incomeSources.isNotEmpty()) {
                            data.profile.incomeSources.take(2).joinToString(" • ")
                        } else {
                            "Chạm để sửa hồ sơ & cỡ chữ"
                        }
                        Text(
                            text = sourceLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenGuide)
                            .testTag("home_open_guide_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.HelpOutline,
                                contentDescription = "Xem hướng dẫn",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Hướng dẫn",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_top_settings_button")
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Mở Cài đặt cá nhân",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1. Hero Net Worth & Cashflow Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .tourTarget(TourTargetId.HERO_BALANCE, tourRegistry)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0D9488))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "Tổng tiền hiện có",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyFormatter.formatVnd(analytics.netWorthVnd, privacy),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (largeText) 28.sp else 25.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                contentDescription = "Ẩn hoặc hiện số tiền",
                                tint = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetricPill(
                            label = "Tiền vào",
                            value = CurrencyFormatter.formatCompactVnd(analytics.periodIncomeVnd, privacy),
                            accent = EmeraldMint,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricPill(
                            label = "Tiền ra",
                            value = CurrencyFormatter.formatCompactVnd(analytics.periodExpenseVnd, privacy),
                            accent = Color(0xFFFCA5A5),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Nên tiêu an toàn/ngày",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CurrencyFormatter.formatCompactVnd(analytics.safeToSpendDailyVnd, privacy),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color(0xFFFDE68A),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 1b. Primary Quick-Action Buttons ("Tiền vào" / "Tiền ra")
        item {
            val actionBtnHeight = if (largeText) 60.dp else 54.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tourTarget(TourTargetId.QUICK_ACTIONS, tourRegistry),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onOpenAddTransaction(TxType.INCOME) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IncomeGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(actionBtnHeight)
                        .testTag("home_add_income_button")
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tiền vào (+)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Button(
                    onClick = { onOpenAddTransaction(TxType.EXPENSE) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseCoral,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(actionBtnHeight)
                        .testTag("home_add_expense_button")
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tiền ra (-)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }

        // 1c. 4-Pill Quick Shortcuts (Easy 1-tap navigation)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tourTarget(TourTargetId.SHORTCUT_STRIP, tourRegistry),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeShortcutTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "Ví tiền",
                    tint = TransferBlue,
                    onClick = onOpenWallets,
                    modifier = Modifier.weight(1f)
                )
                HomeShortcutTile(
                    icon = Icons.Rounded.PieChartOutline,
                    label = "Hạn mức",
                    tint = EmeraldPrimary,
                    onClick = onOpenBudgets,
                    modifier = Modifier.weight(1f)
                )
                HomeShortcutTile(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    label = "Hóa đơn",
                    tint = WarningAmber,
                    onClick = onOpenBills,
                    modifier = Modifier.weight(1f)
                )
                HomeShortcutTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Trợ lý AI",
                    tint = IncomeGreen,
                    onClick = onOpenAiCoach,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Friendly prompt when no wallets yet
        if (data.wallets.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sổ của bạn đang sạch 0 ₫", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Hãy thêm nguồn tiền (Lương công ty, Làm thêm, Tiền mặt...) để bắt đầu ghi thu chi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenWallets,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Thêm nguồn tiền", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onOpenGuide,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Xem hướng dẫn", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // 2. Quick Templates (1-Tap Logging)
        if (data.templates.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ghi nhanh 1 chạm", style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(onClick = { onOpenAddTransaction(TxType.EXPENSE) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ghi mới", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        data.templates.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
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
        }

        // 3. Upcoming Bill Reminders
        if (upcomingBills.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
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
                            Text("Hóa đơn sắp đến hạn", style = MaterialTheme.typography.titleMedium)
                        }
                        upcomingBills.take(3).forEach { bill ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(bill.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "Hạn ${DateTimeHelper.formatShortDate(bill.nextDueEpochMs)} • ${CurrencyFormatter.formatCurrency(bill.amount, bill.currencyCode, privacy)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(onClick = { onPayBill(bill) }) {
                                    Text("Thanh toán", maxLines = 1)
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
                        containerColor = WarningAmber.copy(alpha = 0.12f)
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cân đối tháng ${data.selectedMonthKey}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = onOpenAnalytics) {
                            Text("Biểu đồ", maxLines = 1)
                        }
                    }
                    Rule503020Card(summary = analytics.ruleSummary, privacyMode = privacy)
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
                Text(
                    text = "Giao dịch gần đây",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenTransactions) {
                    Text("Tất cả (${data.transactions.size})", maxLines = 1)
                }
            }
        }

        if (data.transactions.isEmpty()) {
            item {
                EmptyFinanceState(
                    title = "Sổ của bạn chưa có giao dịch nào",
                    subtitle = "Nhấn nút \"Tiền vào (+)\" hoặc \"Tiền ra (-)\" ở trên để ghi chép khoản đầu tiên."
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
private fun HomeShortcutTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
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
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(dotColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconCatalog.iconFor(categoryIcon),
                    contentDescription = categoryName,
                    tint = dotColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Top row: Category title + Amount (ample width, zero crushing)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (!tx.subcategory.isNullOrBlank()) "$categoryName • ${tx.subcategory}" else categoryName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = "$prefix${CurrencyFormatter.formatVnd(tx.amountInVnd, privacyMode)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = amountColor,
                        maxLines = 1
                    )
                }

                // Bottom row: Wallet/Note + Timestamp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = DateTimeHelper.formatShortDate(tx.occurredAtEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                if (tx.tags.isNotEmpty() || tx.splitItems.isNotEmpty() || tx.currencyCode != "VND") {
                    val extra = buildString {
                        if (tx.currencyCode != "VND") {
                            append(CurrencyFormatter.formatCurrency(tx.originalAmount, tx.currencyCode, privacyMode))
                            if (tx.tags.isNotEmpty() || tx.splitItems.isNotEmpty()) append(" • ")
                        }
                        if (tx.splitItems.isNotEmpty()) append("[Chia ${tx.splitItems.size} mục] ")
                        append(tx.tags.joinToString(" ") { "#$it" })
                    }
                    Text(
                        text = extra,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
