package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormatter
import com.example.data.model.DefaultSeedData
import com.example.data.model.TxType
import com.example.data.model.WalletType
import com.example.data.repository.FinanceRepository.OnboardingSourceInput
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun WelcomeGuideScreen(
    data: FinanceDashboardData,
    isReopenedGuide: Boolean,
    onToggleLargeText: (Boolean) -> Unit,
    onCompleteOnboarding: (
        largeTextMode: Boolean,
        sources: List<OnboardingSourceInput>,
        customExpenseNames: List<String>,
        budgetLimits: Map<String, Double>
    ) -> Unit,
    onResetToClean: () -> Unit,
    onStartLiveTour: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var largeText by remember(data.profile.largeTextMode) { mutableStateOf(data.profile.largeTextMode) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Step 2 state: Money sources ("Tiền từ đâu?")
    val selectedPresetIds = remember { mutableStateMapOf<String, Boolean>() }
    val presetAmountTexts = remember { mutableStateMapOf<String, String>() }
    val customSources = remember { mutableStateListOf<OnboardingSourceInput>() }

    var customSourceName by remember { mutableStateOf("") }
    var customSourceType by remember { mutableStateOf(WalletType.BANK) }
    var customSourceIsIncome by remember { mutableStateOf(true) }
    var customSourceAmountText by remember { mutableStateOf("") }

    // Step 3 state: Expense categories & optional monthly budgets
    val expenseCategories = remember(data.categories) {
        val cats = data.categories.ifEmpty { DefaultSeedData.defaultCategories }
        cats.filter { it.txType == TxType.EXPENSE.name }
    }
    val selectedExpenseCatIds = remember {
        mutableStateMapOf(
            "cat_food" to true,
            "cat_housing" to true,
            "cat_health" to true
        )
    }
    val budgetTexts = remember { mutableStateMapOf<String, String>() }
    var customExpenseInput by remember { mutableStateOf("") }
    val customExpenseNames = remember { mutableStateListOf<String>() }

    BackHandler(enabled = step > 0 || isReopenedGuide) {
        if (step > 0) {
            step -= 1
        } else if (isReopenedGuide) {
            onDismiss()
        }
    }

    fun buildSourcesToSave(): List<OnboardingSourceInput> {
        val list = mutableListOf<OnboardingSourceInput>()
        DefaultSeedData.onboardingSourcePresets.forEach { preset ->
            if (selectedPresetIds[preset.id] == true) {
                val amt = presetAmountTexts[preset.id]?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                list.add(
                    OnboardingSourceInput(
                        name = preset.label,
                        walletType = preset.walletType,
                        initialAmountVnd = amt,
                        isIncomeSource = preset.isIncomeSource,
                        categoryId = preset.categoryId
                    )
                )
            }
        }
        list.addAll(customSources)
        return list
    }

    fun buildBudgetsToSave(): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        budgetTexts.forEach { (catId, raw) ->
            if (selectedExpenseCatIds[catId] == true) {
                val amt = raw.toDoubleOrNull() ?: 0.0
                if (amt > 0.0) result[catId] = amt
            }
        }
        return result
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with step indicator & close/skip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Hướng dẫn sử dụng (1/3)"
                            1 -> "Tiền của bạn từ đâu? (2/3)"
                            else -> "Khoản chi tiêu hàng ngày (3/3)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (isReopenedGuide) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Đóng hướng dẫn")
                        }
                    } else {
                        TextButton(
                            onClick = {
                                onCompleteOnboarding(largeText, emptyList(), emptyList(), emptyMap())
                                onStartLiveTour()
                            },
                            modifier = Modifier.testTag("welcome_skip_button")
                        ) {
                            Text("Bỏ qua (0 ₫)", maxLines = 1)
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (step) {
                    0 -> {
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
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Chào mừng đến với Sổ Chi Tiêu",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Ứng dụng bắt đầu sạch hoàn toàn từ 0 ₫ (không có tiền ảo có sẵn). Chỉ 3 bước đơn giản để quản lý tiền bạc mỗi ngày.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }

                        // Elderly-friendly Mode ON/OFF Card
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            largeText = !largeText
                                            onToggleLargeText(data.profile.largeTextMode)
                                        }
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "Chế độ Người lớn tuổi",
                                                    style = MaterialTheme.typography.titleLarge
                                                )
                                                Text(
                                                    text = if (largeText) "ĐANG BẬT • Cỡ chữ to, nút bấm rõ" else "ĐANG TẮT • Cỡ chữ tiêu chuẩn",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (largeText) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = largeText,
                                            onCheckedChange = {
                                                largeText = it
                                                onToggleLargeText(data.profile.largeTextMode)
                                            },
                                            modifier = Modifier.testTag("welcome_large_text_switch")
                                        )
                                    }
                                    Text(
                                        text = "Bật để phóng to toàn bộ chữ, tăng khoảng cách dòng và phóng to các nút Tiền vào / Tiền ra (có thể bật tắt bất kỳ lúc nào trong Cài đặt).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Hướng dẫn chi tiết 4 thao tác chính",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        item {
                            GuideStepCard(
                                number = "1",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                title = "Bước 1: Thêm Ví & Nguồn tiền (Từ đâu?)",
                                description = "Ở trang tiếp theo (hoặc vào Công cụ → Đa ví & Nguồn tiền), chọn nguồn tiền của bạn như Lương công ty, Làm thêm, Tiền mặt, Sổ tiết kiệm. Để trống là 0 ₫ sạch."
                            )
                        }
                        item {
                            GuideStepCard(
                                number = "2",
                                icon = Icons.Rounded.EditNote,
                                title = "Bước 2: Ghi chép Chi tiêu & Tiền vào rất nhanh",
                                description = "Tại Trang chủ, nhấn nút màu xanh \"Tiền vào (+)\" khi nhận tiền hoặc nút màu đỏ \"Tiền ra (-)\" khi chi tiêu. Bấm các nút +50k, +100k, +500k, +1 triệu để không cần gõ nhiều số."
                            )
                        }
                        item {
                            GuideStepCard(
                                number = "3",
                                icon = Icons.Rounded.Insights,
                                title = "Bước 3: Xem lại Tổng tiền & Đặt hạn mức",
                                description = "Trang chủ hiển thị Tổng tiền hiện có và mức Nên tiêu/ngày. Vào tab Ngân sách để đặt giới hạn chi tiêu mỗi tháng và nhận cảnh báo khi sắp vượt mức."
                            )
                        }
                        item {
                            GuideStepCard(
                                number = "4",
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Bước 4: Sửa Hồ sơ, Avatar & Trợ lý AI",
                                description = "Nhấn vào biểu tượng Cài đặt trên Trang chủ (hoặc Tiện ích → Cài đặt) để đổi ảnh đại diện, cập nhật tên & nguồn thu, bật/tắt Chế độ Người lớn tuổi hoặc nhờ Trợ lý AI tư vấn."
                            )
                        }

                        item {
                            Button(
                                onClick = {
                                    if (!isReopenedGuide) {
                                        onCompleteOnboarding(largeText, emptyList(), emptyList(), emptyMap())
                                    }
                                    onStartLiveTour()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("welcome_start_live_tour_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Xem Tour hướng dẫn trực tiếp",
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (data.wallets.isNotEmpty() || data.transactions.isNotEmpty()) {
                            item {
                                OutlinedButton(
                                    onClick = { showResetConfirm = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Xóa hết dữ liệu cũ về 0 ₫ sạch")
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            Text(
                                text = "Chọn các nguồn tiền bạn đang có",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tick chọn nơi tiền vào (lương công ty, làm thêm, tiền mặt...). Để trống hoặc giữ 0 ₫ nếu bạn muốn bắt đầu sạch hoàn toàn rồi ghi nhận sau.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DefaultSeedData.onboardingSourcePresets.forEach { preset ->
                            item(key = preset.id) {
                                val checked = selectedPresetIds[preset.id] == true
                                val amtText = presetAmountTexts[preset.id].orEmpty()
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (checked) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPresetIds[preset.id] = !checked }
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { selectedPresetIds[preset.id] = it }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(preset.label, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${preset.walletType.label} • ${if (preset.isIncomeSource) "Tính vào nguồn thu" else "Số dư hiện có"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (checked) {
                                            OutlinedTextField(
                                                value = amtText,
                                                onValueChange = { raw ->
                                                    presetAmountTexts[preset.id] = raw.filter { it.isDigit() }
                                                },
                                                label = { Text("Số tiền hiện có (VND, để trống = 0 ₫)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            val parsed = amtText.toDoubleOrNull() ?: 0.0
                                            if (parsed > 0) {
                                                Text(
                                                    text = "Sẽ khởi tạo: ${CurrencyFormatter.formatVnd(parsed)}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    "0 ₫" to "",
                                                    "1 triệu" to "1000000",
                                                    "5 triệu" to "5000000",
                                                    "10 triệu" to "10000000",
                                                    "20 triệu" to "20000000"
                                                ).forEach { (lbl, valStr) ->
                                                    FilterChip(
                                                        selected = amtText == valStr,
                                                        onClick = { presetAmountTexts[preset.id] = valStr },
                                                        label = { Text(lbl) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (customSources.isNotEmpty()) {
                            item {
                                Text("Nguồn tiền bạn vừa tự thêm:", style = MaterialTheme.typography.titleSmall)
                            }
                            items(customSources.size) { idx ->
                                val src = customSources[idx]
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(src.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${src.walletType.label} • ${CurrencyFormatter.formatVnd(src.initialAmountVnd)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        TextButton(onClick = { customSources.removeAt(idx) }) {
                                            Text("Xóa", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        // Custom money source builder
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Thêm nguồn tiền khác (tự nhập tên)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    OutlinedTextField(
                                        value = customSourceName,
                                        onValueChange = { customSourceName = it },
                                        label = { Text("Ví dụ: Bán hàng, Cho thuê phòng, Con gửi...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(WalletType.CASH, WalletType.BANK, WalletType.EWALLET, WalletType.SAVINGS).forEach { wt ->
                                            FilterChip(
                                                selected = customSourceType == wt,
                                                onClick = { customSourceType = wt },
                                                label = { Text(wt.label) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customSourceAmountText,
                                        onValueChange = { raw -> customSourceAmountText = raw.filter { it.isDigit() } },
                                        label = { Text("Số tiền ban đầu (VND, để trống = 0 ₫)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Ghi nhận là khoản thu nhập mới", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Switch(checked = customSourceIsIncome, onCheckedChange = { customSourceIsIncome = it })
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val clean = customSourceName.trim()
                                            if (clean.isNotEmpty()) {
                                                customSources.add(
                                                    OnboardingSourceInput(
                                                        name = clean,
                                                        walletType = customSourceType,
                                                        initialAmountVnd = customSourceAmountText.toDoubleOrNull() ?: 0.0,
                                                        isIncomeSource = customSourceIsIncome,
                                                        categoryId = if (customSourceType == WalletType.BANK) "cat_salary" else "cat_side_income"
                                                    )
                                                )
                                                customSourceName = ""
                                                customSourceAmountText = ""
                                            }
                                        },
                                        enabled = customSourceName.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Thêm nguồn tiền này")
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            Text(
                                text = "Chọn các khoản chi tiêu chính",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Bạn có thể đặt hạn mức tối đa mỗi tháng cho từng khoản để app nhắc nhở khi tiêu gần hết, hoặc để trống nếu chưa cần.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        expenseCategories.take(8).forEach { cat ->
                            item(key = cat.id) {
                                val checked = selectedExpenseCatIds[cat.id] == true
                                val budgetRaw = budgetTexts[cat.id].orEmpty()
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (checked) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedExpenseCatIds[cat.id] = !checked }
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { selectedExpenseCatIds[cat.id] = it }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                                if (cat.subcategories.isNotEmpty()) {
                                                    Text(
                                                        text = cat.subcategories.take(3).joinToString(" • "),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        if (checked) {
                                            OutlinedTextField(
                                                value = budgetRaw,
                                                onValueChange = { raw -> budgetTexts[cat.id] = raw.filter { it.isDigit() } },
                                                label = { Text("Hạn mức tháng (VND, không bắt buộc)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    "Không đặt" to "",
                                                    "2 triệu" to "2000000",
                                                    "3 triệu" to "3000000",
                                                    "5 triệu" to "5000000"
                                                ).forEach { (lbl, valStr) ->
                                                    FilterChip(
                                                        selected = budgetRaw == valStr,
                                                        onClick = { budgetTexts[cat.id] = valStr },
                                                        label = { Text(lbl) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Custom expense category input
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Thêm khoản chi tiêu riêng", style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = customExpenseInput,
                                            onValueChange = { customExpenseInput = it },
                                            label = { Text("Vd: Tiền thuốc, Chăm cây, Tiền học cháu") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                val clean = customExpenseInput.trim()
                                                if (clean.isNotEmpty() && !customExpenseNames.contains(clean)) {
                                                    customExpenseNames.add(clean)
                                                    customExpenseInput = ""
                                                }
                                            },
                                            enabled = customExpenseInput.isNotBlank(),
                                            modifier = Modifier.height(52.dp)
                                        ) {
                                            Text("Thêm")
                                        }
                                    }
                                    if (customExpenseNames.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            customExpenseNames.forEach { name ->
                                                FilterChip(
                                                    selected = true,
                                                    onClick = { customExpenseNames.remove(name) },
                                                    label = { Text("$name ×") }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Large Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quay lại", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            onCompleteOnboarding(
                                largeText,
                                buildSourcesToSave(),
                                customExpenseNames.toList(),
                                buildBudgetsToSave()
                            )
                            if (!isReopenedGuide) onStartLiveTour() else onDismiss()
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(if (step > 0) 1.45f else 1f)
                        .height(52.dp)
                        .testTag("welcome_next_or_finish_button")
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Thiết lập ví & chi tiêu"
                            1 -> "Tiếp: Khoản chi"
                            else -> if (!isReopenedGuide) "Xong & Xem Tour" else "Hoàn tất"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (step < 2) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Xóa hết dữ liệu cũ về 0 ₫?") },
            text = {
                Text("Thao tác này sẽ xóa toàn bộ ví, giao dịch, ngân sách và hóa đơn hiện có để đưa sổ về trạng thái trắng 0 ₫ ban đầu.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetToClean()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Xác nhận xóa về 0 ₫")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Giữ nguyên")
                }
            }
        )
    }
}

@Composable
private fun GuideStepCard(
    number: String,
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
