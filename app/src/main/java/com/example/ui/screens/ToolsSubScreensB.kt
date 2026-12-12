package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CurrencyFormatter
import com.example.core.ExportManager
import com.example.data.model.Category
import com.example.data.model.DarkThemeMode
import com.example.data.model.RuleGroup
import com.example.data.model.TxType
import com.example.data.model.safeEnumValueOf
import com.example.ui.state.AiCoachUiState
import com.example.ui.state.AiCoachViewModel
import com.example.ui.state.AnalyticsEngine
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun CalculatorsScreen(data: FinanceDashboardData) {
    // 1. Compound Interest
    var principal by remember { mutableStateOf("20000000") }
    var monthlyAdd by remember { mutableStateOf("3000000") }
    var rateAnnual by remember { mutableStateOf("8.5") }
    var yearsText by remember { mutableStateOf("10") }

    val (futureVal, interestEarned) = AnalyticsEngine.compoundInterestFutureValue(
        principalVnd = principal.toDoubleOrNull() ?: 0.0,
        monthlyContributionVnd = monthlyAdd.toDoubleOrNull() ?: 0.0,
        annualRatePercent = rateAnnual.toDoubleOrNull() ?: 0.0,
        years = (yearsText.toIntOrNull() ?: 1).coerceIn(1, 50)
    )

    // 2. Loan EMI
    var loanPrincipal by remember { mutableStateOf("300000000") }
    var loanRate by remember { mutableStateOf("9.5") }
    var loanMonths by remember { mutableStateOf("36") }
    val (emiMonthly, totalLoanInterest) = AnalyticsEngine.calculateMonthlyEmi(
        loanAmountVnd = loanPrincipal.toDoubleOrNull() ?: 0.0,
        annualRatePercent = loanRate.toDoubleOrNull() ?: 0.0,
        months = (loanMonths.toIntOrNull() ?: 12).coerceIn(1, 360)
    )

    // 3. Emergency Fund Runway
    val avgMonthlyExpense = data.analytics.periodExpenseVnd.takeIf { it > 0 } ?: 12_000_000.0
    val liquidAssets = data.analytics.totalAssetsVnd.coerceAtLeast(0.0)
    val runwayMonths = if (avgMonthlyExpense > 0) liquidAssets / avgMonthlyExpense else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Bộ Máy tính Tài chính", style = MaterialTheme.typography.titleLarge)
        }

        // Emergency Fund Runway Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Thời gian trụ vững Quỹ khẩn cấp", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${"%.1f".format(runwayMonths)} tháng",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Dựa trên tổng tài sản ${CurrencyFormatter.formatCompactVnd(liquidAssets, data.profile.privacyMode)} và mức chi ${CurrencyFormatter.formatCompactVnd(avgMonthlyExpense, data.profile.privacyMode)}/kỳ.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Compound Interest Calculator
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Máy tính Lãi kép & Tích lũy", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = principal, onValueChange = { principal = it.filter { c -> c.isDigit() } }, label = { Text("Vốn ban đầu (VND)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = monthlyAdd, onValueChange = { monthlyAdd = it.filter { c -> c.isDigit() } }, label = { Text("Góp thêm mỗi tháng (VND)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = rateAnnual, onValueChange = { rateAnnual = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Lãi %/năm") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = yearsText, onValueChange = { yearsText = it.filter { c -> c.isDigit() } }, label = { Text("Số năm") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = "Tổng nhận: ${CurrencyFormatter.formatVnd(futureVal)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Tiền lãi sinh ra: ${CurrencyFormatter.formatVnd(interestEarned)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Loan EMI Calculator
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. Máy tính Trả góp Khoản vay (EMI)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = loanPrincipal, onValueChange = { loanPrincipal = it.filter { c -> c.isDigit() } }, label = { Text("Số tiền vay (VND)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = loanRate, onValueChange = { loanRate = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Lãi suất %/năm") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = loanMonths, onValueChange = { loanMonths = it.filter { c -> c.isDigit() } }, label = { Text("Số tháng trả") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = "Trả góp mỗi tháng: ${CurrencyFormatter.formatVnd(emiMonthly)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Tổng tiền lãi suốt kỳ: ${CurrencyFormatter.formatVnd(totalLoanInterest)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryManagerScreen(
    data: FinanceDashboardData,
    onSaveCategory: (Category) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Phân loại Danh mục (${data.categories.size})", style = MaterialTheme.typography.titleLarge)
                FilledTonalButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm nhóm")
                }
            }
        }

        items(data.categories, key = { it.id }) { cat ->
            val ruleGroup = safeEnumValueOf(cat.ruleGroup, RuleGroup.NEEDS)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cat.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (cat.txType == TxType.INCOME.name) "Thu nhập" else "${ruleGroup.label} • ${if (cat.fixedCost) "Cố định" else "Biến đổi"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (cat.subcategories.isNotEmpty()) {
                        Text(
                            text = "Nhóm con: ${cat.subcategories.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var txType by remember { mutableStateOf(TxType.EXPENSE) }
        var ruleGroup by remember { mutableStateOf(RuleGroup.WANTS) }
        var fixedCost by remember { mutableStateOf(false) }
        var subsText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tạo danh mục tùy chỉnh") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên danh mục") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TxType.EXPENSE, TxType.INCOME).forEach { t ->
                            FilterChip(selected = txType == t, onClick = { txType = t }, label = { Text(t.label) })
                        }
                    }
                    if (txType == TxType.EXPENSE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(RuleGroup.NEEDS, RuleGroup.WANTS, RuleGroup.SAVINGS).forEach { g ->
                                FilterChip(selected = ruleGroup == g, onClick = { ruleGroup = g }, label = { Text(g.label.substringBefore(" ")) })
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chi phí cố định hàng tháng")
                            Switch(checked = fixedCost, onCheckedChange = { fixedCost = it })
                        }
                    }
                    OutlinedTextField(
                        value = subsText,
                        onValueChange = { subsText = it },
                        label = { Text("Danh mục con (phân tách dấu phẩy)") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val subs = subsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        onSaveCategory(
                            Category(
                                name = name,
                                txType = txType.name,
                                ruleGroup = if (txType == TxType.INCOME) RuleGroup.INCOME.name else ruleGroup.name,
                                fixedCost = fixedCost,
                                subcategories = subs
                            )
                        )
                        showAdd = false
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCoachScreen(
    data: FinanceDashboardData,
    aiViewModel: AiCoachViewModel
) {
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val coachState by aiViewModel.coachState.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }

    val quickPrompts = listOf(
        "Phân tích tình hình chi tiêu tháng này của tôi",
        "Đề xuất cách tiết kiệm thêm 20% từ dữ liệu hiện tại",
        "Đánh giá mức an toàn quỹ khẩn cấp và cảnh báo ngân sách"
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Trợ lý Tài chính AI", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(onClick = { aiViewModel.clearChat() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Làm mới hội thoại")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (messages.isEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { p ->
                    FilterChip(
                        selected = false,
                        onClick = { aiViewModel.askCoach(p, data) },
                        label = { Text(p) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (msg.fromUser) "Bạn" else "Trợ lý AI",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (coachState is AiCoachUiState.Streaming) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Trợ lý AI đang phân tích...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text((coachState as AiCoachUiState.Streaming).partialText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else if (coachState is AiCoachUiState.Loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đang tổng hợp dữ liệu...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (coachState is AiCoachUiState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = (coachState as AiCoachUiState.Error).message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Hỏi trợ lý về dòng tiền, tiết kiệm...") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Button(
                onClick = {
                    val q = input
                    input = ""
                    aiViewModel.askCoach(q, data)
                },
                enabled = input.isNotBlank() && coachState !is AiCoachUiState.Loading && coachState !is AiCoachUiState.Streaming,
                modifier = Modifier.height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gửi")
            }
        }
    }
}

@Composable
fun SettingsExportScreen(
    data: FinanceDashboardData,
    userEmail: String?,
    onTogglePrivacy: () -> Unit,
    onSelectTheme: (DarkThemeMode) -> Unit,
    onSignOut: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val currentTheme = safeEnumValueOf(data.profile.darkThemeMode, DarkThemeMode.SYSTEM)
    val catMap = data.categories.associateBy { it.id }
    val walletMap = data.wallets.associateBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Xuất báo cáo & Cài đặt", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Xuất dữ liệu báo cáo", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                ExportManager.exportPdfAndShare(
                                    context = context,
                                    periodLabel = data.timePreset.label,
                                    totalIncomeVnd = data.analytics.periodIncomeVnd,
                                    totalExpenseVnd = data.analytics.periodExpenseVnd,
                                    netWorthVnd = data.analytics.netWorthVnd,
                                    transactions = data.transactions,
                                    categories = catMap
                                ).onSuccess { onStatusMessage("Đã xuất PDF: $it") }
                                    .onFailure { onStatusMessage("Lỗi xuất PDF: ${it.localizedMessage}") }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Xuất PDF")
                        }
                        FilledTonalButton(
                            onClick = {
                                ExportManager.exportCsvAndShare(
                                    context = context,
                                    transactions = data.transactions,
                                    wallets = walletMap,
                                    categories = catMap
                                ).onSuccess { onStatusMessage("Đã xuất Excel CSV: $it") }
                                    .onFailure { onStatusMessage("Lỗi xuất Excel: ${it.localizedMessage}") }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Xuất Excel")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Chế độ Riêng tư", style = MaterialTheme.typography.titleMedium)
                            Text("Che toàn bộ số tiền trên màn hình", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = data.profile.privacyMode, onCheckedChange = { onTogglePrivacy() })
                    }

                    Text("Chế độ giao diện", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = currentTheme == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tài khoản đồng bộ", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = userEmail ?: "Đã đăng nhập với Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đăng xuất tài khoản")
                    }
                }
            }
        }
    }
}
