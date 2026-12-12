package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CurrencyFormatter
import com.example.core.ExportManager
import com.example.data.model.AvatarPreset
import com.example.data.model.Category
import com.example.data.model.DarkThemeMode
import com.example.data.model.RuleGroup
import com.example.data.model.TxType
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.persistAvatarToInternalStorage
import com.example.ui.state.AiCoachUiState
import com.example.ui.state.AiCoachViewModel
import com.example.ui.state.AnalyticsEngine
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.IncomeGreen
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
                            fontWeight = FontWeight.SemiBold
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
                Text(
                    text = "Phân loại Danh mục (${data.categories.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                FilledTonalButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Thêm nhóm", maxLines = 1, softWrap = false)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsExportScreen(
    data: FinanceDashboardData,
    userEmail: String?,
    onTogglePrivacy: () -> Unit,
    onToggleLargeText: () -> Unit,
    onUpdateProfile: (
        displayName: String,
        avatarUri: String,
        incomeSources: List<String>,
        monthlyIncomeTarget: Double
    ) -> Unit,
    onOpenWallets: () -> Unit,
    onOpenGuide: () -> Unit,
    onStartLiveTour: () -> Unit,
    onResetToClean: () -> Unit,
    onSelectTheme: (DarkThemeMode) -> Unit,
    onSignOut: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val currentTheme = safeEnumValueOf(data.profile.darkThemeMode, DarkThemeMode.SYSTEM)
    val catMap = data.categories.associateBy { it.id }
    val walletMap = data.wallets.associateBy { it.id }

    var displayNameInput by remember(data.profile.displayName) {
        mutableStateOf(
            data.profile.displayName.ifBlank { userEmail?.substringBefore("@").orEmpty() }
        )
    }
    var avatarUriInput by remember(data.profile.avatarUri) {
        mutableStateOf(data.profile.avatarUri.ifBlank { AvatarPreset.ELDER_MAN.key })
    }
    var monthlyIncomeInput by remember(data.profile.monthlyIncomeTarget) {
        mutableStateOf(
            if (data.profile.monthlyIncomeTarget > 0) {
                data.profile.monthlyIncomeTarget.toLong().toString()
            } else {
                ""
            }
        )
    }
    val selectedIncomeSources = remember(data.profile.incomeSources) {
        mutableStateListOf<String>().apply { addAll(data.profile.incomeSources) }
    }
    var customIncomeSourceInput by remember { mutableStateOf("") }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val avatarPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = persistAvatarToInternalStorage(context, uri)
            if (savedPath != null) {
                avatarUriInput = savedPath
                showAvatarDialog = false
                onUpdateProfile(
                    displayNameInput,
                    savedPath,
                    selectedIncomeSources.toList(),
                    monthlyIncomeInput.toDoubleOrNull() ?: 0.0
                )
            } else {
                onStatusMessage("Không thể lưu ảnh đã chọn, vui lòng thử ảnh khác.")
            }
        }
    }

    val suggestedSources = remember {
        listOf(
            "Lương công ty",
            "Làm thêm / Kinh doanh",
            "Lương hưu",
            "Cho thuê tài sản",
            "Gia đình / Con cháu gửi",
            "Lãi tiết kiệm"
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Cài đặt & Hồ sơ cá nhân", style = MaterialTheme.typography.titleLarge)
        }

        // 1. Personal Profile Card (Avatar, Display Name, Income Sources)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Thông tin cá nhân & Nguồn thu", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProfileAvatarView(
                            avatarUri = avatarUriInput,
                            displayName = displayNameInput,
                            size = if (data.profile.largeTextMode) 80.dp else 68.dp,
                            modifier = Modifier.clickable { showAvatarDialog = true }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayNameInput.ifBlank { "Chưa đặt tên" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = userEmail ?: "Tài khoản Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = { showAvatarDialog = true },
                                modifier = Modifier.testTag("settings_change_avatar_button")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Đổi ảnh đại diện", maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = displayNameInput,
                        onValueChange = { displayNameInput = it },
                        label = { Text("Tên hiển thị của bạn") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_display_name_input")
                    )

                    HorizontalDivider()

                    Text("Nguồn thu nhập của bạn", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Chọn hoặc tự nhập các nguồn tiền vào (lương công ty, làm thêm, lương hưu...) để theo dõi rõ ràng.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (suggestedSources + selectedIncomeSources).distinct().forEach { src ->
                            val isSelected = selectedIncomeSources.contains(src)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedIncomeSources.remove(src)
                                    else selectedIncomeSources.add(src)
                                },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(src) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customIncomeSourceInput,
                            onValueChange = { customIncomeSourceInput = it },
                            label = { Text("Thêm nguồn thu khác") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = customIncomeSourceInput.trim()
                                if (clean.isNotEmpty() && !selectedIncomeSources.contains(clean)) {
                                    selectedIncomeSources.add(clean)
                                    customIncomeSourceInput = ""
                                }
                            },
                            enabled = customIncomeSourceInput.isNotBlank(),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Thêm", maxLines = 1, softWrap = false)
                        }
                    }

                    OutlinedTextField(
                        value = monthlyIncomeInput,
                        onValueChange = { raw -> monthlyIncomeInput = raw.filter { it.isDigit() } },
                        label = { Text("Thu nhập dự kiến mỗi tháng (VND)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onUpdateProfile(
                                    displayNameInput,
                                    avatarUriInput,
                                    selectedIncomeSources.toList(),
                                    monthlyIncomeInput.toDoubleOrNull() ?: 0.0
                                )
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("settings_save_profile_button")
                        ) {
                            Text("Lưu thông tin", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenWallets,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sửa ví", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 2. Elderly Mode ON/OFF Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLargeText() }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.TextFields,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Chế độ Người lớn tuổi", style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (data.profile.largeTextMode) IncomeGreen.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (data.profile.largeTextMode) "ĐANG BẬT (ON)" else "ĐANG TẮT (OFF)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (data.profile.largeTextMode) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = data.profile.largeTextMode,
                            onCheckedChange = { onToggleLargeText() },
                            modifier = Modifier.testTag("settings_elderly_mode_switch")
                        )
                    }
                    Text(
                        text = "Phóng to cỡ chữ toàn bộ ứng dụng, tăng khoảng cách dòng và phóng to các nút Tiền vào / Tiền ra giúp dễ đọc và bấm chính xác.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Appearance & Privacy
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
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Chế độ Riêng tư", style = MaterialTheme.typography.titleMedium)
                            Text("Che toàn bộ số tiền trên màn hình", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = data.profile.privacyMode, onCheckedChange = { onTogglePrivacy() })
                    }

                    Text("Chế độ giao diện", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DarkThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = currentTheme == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Export Reports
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
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Xuất PDF", maxLines = 1, softWrap = false)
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
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Xuất Excel", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 5. Guide & Clean Reset
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Hướng dẫn & Làm mới dữ liệu", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = onStartLiveTour,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xem Tour hướng dẫn trực tiếp (Hoạt ảnh)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onOpenGuide,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mở Thiết lập Ví & Khoản chi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Xóa hết dữ liệu về 0 ₫ sạch")
                    }
                }
            }
        }

        // 6. Account Sync & Sign Out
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
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đăng xuất tài khoản")
                    }
                }
            }
        }
    }

    if (showAvatarDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarDialog = false },
            title = { Text("Chọn ảnh đại diện") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            avatarPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Chọn ảnh từ thư viện máy")
                    }
                    Text("Hoặc chọn biểu tượng có sẵn:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarPreset.entries.forEach { preset ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        avatarUriInput = preset.key
                                        showAvatarDialog = false
                                        onUpdateProfile(
                                            displayNameInput,
                                            preset.key,
                                            selectedIncomeSources.toList(),
                                            monthlyIncomeInput.toDoubleOrNull() ?: 0.0
                                        )
                                    }
                                    .padding(4.dp)
                            ) {
                                ProfileAvatarView(
                                    avatarUri = preset.key,
                                    displayName = preset.label,
                                    size = 54.dp,
                                    borderColor = if (avatarUriInput == preset.key) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(preset.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAvatarDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Xóa hết dữ liệu về 0 ₫?") },
            text = {
                Text("Toàn bộ ví, giao dịch, ngân sách và hóa đơn sẽ được xóa sạch để bạn bắt đầu lại từ 0 ₫ cùng hướng dẫn thiết lập.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetToClean()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xóa về 0 ₫")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Hủy") }
            }
        )
    }
}
