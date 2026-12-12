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
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormatter
import com.example.core.DateTimeHelper
import com.example.data.model.BillCycle
import com.example.data.model.DebtRecord
import com.example.data.model.DebtStatus
import com.example.data.model.DebtType
import com.example.data.model.DefaultSeedData
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.data.model.WalletType
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.IconCatalog
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TransferBlue

@Composable
fun WalletsAndFxScreen(
    data: FinanceDashboardData,
    onSaveWallet: (Wallet) -> Unit,
    onDeleteWallet: (String) -> Unit,
    onUpdateRates: (Map<String, Double>) -> Unit
) {
    val privacy = data.profile.privacyMode
    var showAddWallet by remember { mutableStateOf(false) }
    var fxAmountText by remember { mutableStateOf("100") }
    var fromCurrency by remember { mutableStateOf("USD") }
    var toCurrency by remember { mutableStateOf("VND") }

    val rates = data.profile.exchangeRates
    val fxInput = fxAmountText.toDoubleOrNull() ?: 0.0
    val fxResult = (fxInput * (rates[fromCurrency] ?: 1.0)) / (rates[toCurrency] ?: 1.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Đa ví & Nguồn tiền",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                FilledTonalButton(onClick = { showAddWallet = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm ví", maxLines = 1, softWrap = false)
                }
            }
        }

        if (data.wallets.isEmpty()) {
            item {
                EmptyFinanceState(
                    title = "Chưa có nguồn tiền nào (0 ₫)",
                    subtitle = "Nhấn \"Thêm ví\" để tạo nguồn tiền từ lương công ty, làm thêm, tiền mặt hoặc sổ tiết kiệm."
                )
            }
        }

        items(data.wallets, key = { it.id }) { w ->
            val wType = safeEnumValueOf(w.walletType, WalletType.CASH)
            val rate = rates[w.currencyCode] ?: 1.0
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                IconCatalog.iconFor(w.iconName),
                                contentDescription = w.name,
                                tint = IconCatalog.parseColor(w.colorHex)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(w.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${wType.label} • ${w.currencyCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteWallet(w.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa ví")
                        }
                    }

                    Text(
                        text = CurrencyFormatter.formatCurrency(w.balance, w.currencyCode, privacy),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (w.balance >= 0) MaterialTheme.colorScheme.primary else ExpenseCoral
                    )
                    if (w.currencyCode != "VND") {
                        Text(
                            text = "≈ ${CurrencyFormatter.formatVnd(w.balance * rate, privacy)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (w.walletType == WalletType.CREDIT_CARD.name && w.creditLimit > 0) {
                        val used = (-w.balance).coerceAtLeast(0.0)
                        val ratio = (used / w.creditLimit).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (ratio > 0.8f) ExpenseCoral else TransferBlue
                        )
                        Text(
                            text = "Đã dùng ${CurrencyFormatter.formatCompactVnd(used, privacy)} / Hạn mức ${CurrencyFormatter.formatCompactVnd(w.creditLimit, privacy)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Multi-Currency Converter
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Quy đổi Đa tiền tệ nhanh", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = fxAmountText,
                        onValueChange = { fxAmountText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Số tiền cần quy đổi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultSeedData.supportedCurrencies.forEach { code ->
                            FilterChip(
                                selected = fromCurrency == code,
                                onClick = { fromCurrency = code },
                                label = { Text("Từ $code") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultSeedData.supportedCurrencies.forEach { code ->
                            FilterChip(
                                selected = toCurrency == code,
                                onClick = { toCurrency = code },
                                label = { Text("Sang $code") }
                            )
                        }
                    }
                    Text(
                        text = "= ${CurrencyFormatter.formatCurrency(fxResult, toCurrency)}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(onClick = { onUpdateRates(DefaultSeedData.defaultExchangeRates) }) {
                        Text("Khôi phục tỷ giá tham chiếu mặc định")
                    }
                }
            }
        }
    }

    if (showAddWallet) {
        var name by remember { mutableStateOf("") }
        var balanceText by remember { mutableStateOf("0") }
        var limitText by remember { mutableStateOf("0") }
        var type by remember { mutableStateOf(WalletType.BANK) }
        var currency by remember { mutableStateOf("VND") }

        AlertDialog(
            onDismissRequest = { showAddWallet = false },
            title = { Text("Thêm ví / tài khoản mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên ví") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WalletType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DefaultSeedData.supportedCurrencies.forEach { c ->
                            FilterChip(selected = currency == c, onClick = { currency = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = { balanceText = it.filter { ch -> ch.isDigit() || ch == '-' || ch == '.' } },
                        label = { Text("Số dư ban đầu") },
                        singleLine = true
                    )
                    if (type == WalletType.CREDIT_CARD) {
                        OutlinedTextField(
                            value = limitText,
                            onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Hạn mức tín dụng") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val icon = when (type) {
                            WalletType.CASH -> "payments"
                            WalletType.BANK -> "account_balance"
                            WalletType.EWALLET -> "smartphone"
                            WalletType.CREDIT_CARD -> "credit_card"
                            WalletType.SAVINGS -> "savings"
                        }
                        onSaveWallet(
                            Wallet(
                                name = name,
                                walletType = type.name,
                                currencyCode = currency,
                                balance = balanceText.toDoubleOrNull() ?: 0.0,
                                creditLimit = limitText.toDoubleOrNull() ?: 0.0,
                                iconName = icon
                            )
                        )
                        showAddWallet = false
                    }
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAddWallet = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
fun BillsAndRemindersScreen(
    data: FinanceDashboardData,
    onSaveBill: (RecurringBill) -> Unit,
    onPayBill: (RecurringBill) -> Unit,
    onDeleteBill: (String) -> Unit
) {
    val privacy = data.profile.privacyMode
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hóa đơn định kỳ",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                FilledTonalButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm hóa đơn", maxLines = 1, softWrap = false)
                }
            }
        }

        if (data.bills.isEmpty()) {
            item {
                EmptyFinanceState(
                    title = "Chưa có hóa đơn định kỳ",
                    subtitle = "Thêm tiền nhà, điện nước, internet hoặc gói thuê bao để được nhắc đúng hạn."
                )
            }
        } else {
            items(data.bills, key = { it.id }) { bill ->
                val cycle = safeEnumValueOf(bill.cycle, BillCycle.MONTHLY)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bill.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${cycle.label} • Hạn: ${DateTimeHelper.formatShortDate(bill.nextDueEpochMs)} (nhắc trước ${bill.reminderDaysBefore} ngày)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteBill(bill.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = CurrencyFormatter.formatCurrency(bill.amount, bill.currencyCode, privacy),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = ExpenseCoral
                            )
                            Button(onClick = { onPayBill(bill) }) {
                                Text("Thanh toán ngay")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var cycle by remember { mutableStateOf(BillCycle.MONTHLY) }
        var daysUntilDueText by remember { mutableStateOf("3") }
        var walletId by remember { mutableStateOf(data.wallets.firstOrNull()?.id.orEmpty()) }
        var categoryId by remember {
            mutableStateOf(data.categories.firstOrNull { it.txType == TxType.EXPENSE.name }?.id.orEmpty())
        }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Thêm hóa đơn định kỳ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên hóa đơn (vd: Internet, Thuê nhà)") }, singleLine = true)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Số tiền (VND)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = daysUntilDueText,
                        onValueChange = { daysUntilDueText = it.filter { c -> c.isDigit() } },
                        label = { Text("Số ngày nữa đến hạn") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BillCycle.entries.forEach { c ->
                            FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val days = daysUntilDueText.toLongOrNull() ?: 3L
                    if (title.isNotBlank() && amt > 0 && walletId.isNotBlank() && categoryId.isNotBlank()) {
                        onSaveBill(
                            RecurringBill(
                                title = title,
                                amount = amt,
                                currencyCode = "VND",
                                cycle = cycle.name,
                                nextDueEpochMs = System.currentTimeMillis() + days * 86_400_000L,
                                walletId = walletId,
                                categoryId = categoryId
                            )
                        )
                        showAdd = false
                    }
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
fun DebtsLedgerScreen(
    data: FinanceDashboardData,
    onAddDebt: (DebtRecord) -> Unit,
    onPayDebt: (DebtRecord, Double) -> Unit,
    onDeleteDebt: (String) -> Unit
) {
    val privacy = data.profile.privacyMode
    var showAdd by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<DebtRecord?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sổ Nợ & Cho vay",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                FilledTonalButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ghi nhận", maxLines = 1, softWrap = false)
                }
            }
        }

        if (data.debts.isEmpty()) {
            item {
                EmptyFinanceState(
                    title = "Sổ công nợ đang trống",
                    subtitle = "Theo dõi các khoản cho vay hoặc đi vay và tiến độ trả từng phần."
                )
            }
        } else {
            items(data.debts, key = { it.id }) { debt ->
                val dType = safeEnumValueOf(debt.debtType, DebtType.LEND)
                val status = safeEnumValueOf(debt.status, DebtStatus.ACTIVE)
                val remaining = (debt.totalAmountVnd - debt.paidAmountVnd).coerceAtLeast(0.0)
                val progress = if (debt.totalAmountVnd > 0) (debt.paidAmountVnd / debt.totalAmountVnd).toFloat().coerceIn(0f, 1f) else 0f

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${dType.label}: ${debt.personName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Còn lại: ${CurrencyFormatter.formatVnd(remaining, privacy)} / Tổng ${CurrencyFormatter.formatVnd(debt.totalAmountVnd, privacy)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (dType == DebtType.LEND) IncomeGreen else ExpenseCoral
                                )
                            }
                            IconButton(onClick = { onDeleteDebt(debt.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (status == DebtStatus.SETTLED) IncomeGreen else TransferBlue
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(status.label, style = MaterialTheme.typography.labelMedium)
                            if (status == DebtStatus.ACTIVE) {
                                FilledTonalButton(onClick = { payTarget = debt }) {
                                    Text("Ghi nhận trả nợ")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var debtType by remember { mutableStateOf(DebtType.LEND) }
        var person by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Ghi nhận khoản nợ / cho vay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DebtType.entries.forEach { t ->
                            FilterChip(selected = debtType == t, onClick = { debtType = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text("Tên người / đơn vị") }, singleLine = true)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Số tiền (VND)") },
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Ghi chú (tùy chọn)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (person.isNotBlank() && amt > 0) {
                        onAddDebt(
                            DebtRecord(
                                debtType = debtType.name,
                                personName = person,
                                totalAmountVnd = amt,
                                note = note.ifBlank { null }
                            )
                        )
                        showAdd = false
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } }
        )
    }

    if (payTarget != null) {
        val target = payTarget!!
        var payText by remember { mutableStateOf((target.totalAmountVnd - target.paidAmountVnd).toLong().toString()) }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            title = { Text("Thanh toán cho ${target.personName}") },
            text = {
                OutlinedTextField(
                    value = payText,
                    onValueChange = { payText = it.filter { c -> c.isDigit() } },
                    label = { Text("Số tiền thanh toán (VND)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = payText.toDoubleOrNull() ?: 0.0
                    if (v > 0) {
                        onPayDebt(target, v)
                        payTarget = null
                    }
                }) { Text("Xác nhận") }
            },
            dismissButton = { TextButton(onClick = { payTarget = null }) { Text("Hủy") } }
        )
    }
}

@Composable
fun SavingsGoalsScreen(
    data: FinanceDashboardData,
    onAddGoal: (SavingsGoal) -> Unit,
    onContributeGoal: (SavingsGoal, Double) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val privacy = data.profile.privacyMode
    var showAdd by remember { mutableStateOf(false) }
    var contributeTarget by remember { mutableStateOf<SavingsGoal?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mục tiêu Tiết kiệm & Quỹ dự phòng",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                FilledTonalButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tạo mục tiêu", maxLines = 1, softWrap = false)
                }
            }
        }

        if (data.goals.isEmpty()) {
            item {
                EmptyFinanceState(
                    title = "Chưa có mục tiêu tiết kiệm",
                    subtitle = "Thiết lập quỹ khẩn cấp, mua xe hoặc du lịch để theo dõi tiến độ tích lũy."
                )
            }
        } else {
            items(data.goals, key = { it.id }) { goal ->
                val pct = if (goal.targetAmountVnd > 0) (goal.savedAmountVnd / goal.targetAmountVnd).toFloat().coerceIn(0f, 1f) else 0f
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${CurrencyFormatter.formatVnd(goal.savedAmountVnd, privacy)} / ${CurrencyFormatter.formatVnd(goal.targetAmountVnd, privacy)} (${(pct * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        if (goal.status == "ACTIVE") {
                            FilledTonalButton(onClick = { contributeTarget = goal }) {
                                Text("+ Nạp thêm vào quỹ")
                            }
                        } else {
                            Text("Đã hoàn thành mục tiêu!", style = MaterialTheme.typography.labelLarge, color = IncomeGreen)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("") }
        var savedText by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tạo mục tiêu tiết kiệm mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên mục tiêu (vd: Quỹ khẩn cấp)") }, singleLine = true)
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { c -> c.isDigit() } },
                        label = { Text("Số tiền đích (VND)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = savedText,
                        onValueChange = { savedText = it.filter { c -> c.isDigit() } },
                        label = { Text("Đã có sẵn (VND)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = targetText.toDoubleOrNull() ?: 0.0
                    val s = savedText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && t > 0) {
                        onAddGoal(SavingsGoal(title = title, targetAmountVnd = t, savedAmountVnd = s))
                        showAdd = false
                    }
                }) { Text("Tạo") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } }
        )
    }

    if (contributeTarget != null) {
        val g = contributeTarget!!
        var addText by remember { mutableStateOf("1000000") }
        AlertDialog(
            onDismissRequest = { contributeTarget = null },
            title = { Text("Nạp vào: ${g.title}") },
            text = {
                OutlinedTextField(
                    value = addText,
                    onValueChange = { addText = it.filter { c -> c.isDigit() } },
                    label = { Text("Số tiền nạp (VND)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = addText.toDoubleOrNull() ?: 0.0
                    if (v > 0) {
                        onContributeGoal(g, v)
                        contributeTarget = null
                    }
                }) { Text("Nạp tiền") }
            },
            dismissButton = { TextButton(onClick = { contributeTarget = null }) { Text("Hủy") } }
        )
    }
}
