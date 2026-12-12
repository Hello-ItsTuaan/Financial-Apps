package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.CurrencyFormatter
import com.example.data.model.Category
import com.example.data.model.DefaultSeedData
import com.example.data.model.FinanceTransaction
import com.example.data.model.SplitItem
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.ui.state.AiCoachViewModel
import com.example.ui.state.ReceiptScanState
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    wallets: List<Wallet>,
    categories: List<Category>,
    exchangeRates: Map<String, Double>,
    defaultCurrency: String,
    initialTxType: TxType = TxType.EXPENSE,
    aiViewModel: AiCoachViewModel,
    onDismiss: () -> Unit,
    onSave: (FinanceTransaction) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val receiptState by aiViewModel.receiptState.collectAsStateWithLifecycle()

    var txType by remember(initialTxType) { mutableStateOf(initialTxType) }
    var expr by remember { mutableStateOf("") }
    var showCalculator by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }
    var selectedCurrency by remember { mutableStateOf(defaultCurrency) }
    var selectedWalletId by remember(wallets) { mutableStateOf(wallets.firstOrNull()?.id.orEmpty()) }
    var selectedToWalletId by remember(wallets) {
        mutableStateOf(wallets.getOrNull(1)?.id ?: wallets.firstOrNull()?.id.orEmpty())
    }

    val filteredCategories = remember(categories, txType) {
        when (txType) {
            TxType.INCOME -> categories.filter { it.txType == TxType.INCOME.name }
            else -> categories.filter { it.txType == TxType.EXPENSE.name }
        }
    }
    var selectedCategoryId by remember(filteredCategories) {
        mutableStateOf(filteredCategories.firstOrNull()?.id.orEmpty())
    }
    val activeCategory = filteredCategories.firstOrNull { it.id == selectedCategoryId }
    var selectedSubcategory by remember(selectedCategoryId) { mutableStateOf("") }

    var note by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    val tags = remember { mutableStateListOf<String>() }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var receiptBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var splitMode by remember { mutableStateOf(false) }
    var secondaryCategoryId by remember(filteredCategories) {
        mutableStateOf(filteredCategories.getOrNull(1)?.id ?: filteredCategories.firstOrNull()?.id.orEmpty())
    }
    var secondarySplitAmount by remember { mutableDoubleStateOf(0.0) }

    val evaluatedAmount = remember(expr) { evaluateExpression(expr) }
    val rateToVnd = exchangeRates[selectedCurrency] ?: 1.0
    val amountInVnd = evaluatedAmount * rateToVnd

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            receiptUri = uri
            receiptBitmap = decodeScaledBitmap(context, uri)
        }
    }

    LaunchedEffect(receiptState) {
        val suggested = (receiptState as? ReceiptScanState.Suggested)?.suggestion
        if (suggested != null) {
            val matchedCat = categories.firstOrNull {
                it.name.equals(suggested.categoryName, ignoreCase = true)
            }
            if (matchedCat != null) {
                txType = if (matchedCat.txType == TxType.INCOME.name) TxType.INCOME else TxType.EXPENSE
                selectedCategoryId = matchedCat.id
            }
            if (suggested.subcategory.isNotBlank()) selectedSubcategory = suggested.subcategory
            if (suggested.merchant.isNotBlank()) merchant = suggested.merchant
            if (suggested.note.isNotBlank()) note = suggested.note
            if (suggested.amountVnd != null && suggested.amountVnd > 0 && evaluatedAmount <= 0.0) {
                expr = suggested.amountVnd.toLong().toString()
                selectedCurrency = "VND"
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            aiViewModel.resetReceiptState()
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ghi giao dịch mới", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = {
                    aiViewModel.resetReceiptState()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng")
                }
            }

            // 1. Clean TxType chips (never clip or squeeze on narrow screens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxType.entries.forEach { type ->
                    val shortLabel = if (type == TxType.TRANSFER) "Chuyển ví" else type.label
                    FilterChip(
                        selected = txType == type,
                        onClick = { txType = type },
                        label = { Text(shortLabel, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("tx_type_${type.name.lowercase()}")
                    )
                }
            }

            // 2. Amount Input Card (Keyboard friendly + 1-tap quick chips + optional Calculator)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = expr,
                        onValueChange = { raw ->
                            expr = raw.filter { it.isDigit() || it in listOf('.', '+', '-', '*', '/', '×', '÷') }
                        },
                        label = { Text("Số tiền ($selectedCurrency)") },
                        placeholder = { Text("Nhập số tiền, vd: 50000") },
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        trailingIcon = {
                            if (expr.isNotEmpty()) {
                                IconButton(onClick = { expr = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa số tiền")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (evaluatedAmount > 0) {
                        Text(
                            text = if (selectedCurrency != "VND") {
                                "≈ ${CurrencyFormatter.formatVnd(amountInVnd)} (Tỷ giá ${rateToVnd.toLong()})"
                            } else {
                                "= ${CurrencyFormatter.formatVnd(amountInVnd)}"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Quick 1-tap chips + Calculator toggle
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "+50k" to 50_000L,
                            "+100k" to 100_000L,
                            "+200k" to 200_000L,
                            "+500k" to 500_000L,
                            "+1 triệu" to 1_000_000L
                        ).forEach { (label, addVal) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val current = evaluateExpression(expr).toLong().coerceAtLeast(0L)
                                    expr = (current + addVal).toString()
                                },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                        FilterChip(
                            selected = showCalculator,
                            onClick = { showCalculator = !showCalculator },
                            leadingIcon = { Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Máy tính", maxLines = 1, softWrap = false) }
                        )
                    }

                    AnimatedVisibility(visible = showCalculator) {
                        CalculatorKeypad(
                            onKey = { key ->
                                when (key) {
                                    "C" -> expr = ""
                                    "DEL" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
                                    "=" -> {
                                        val res = evaluateExpression(expr)
                                        if (res > 0) {
                                            expr = if (res % 1.0 == 0.0) res.toLong().toString() else "%.2f".format(res)
                                        }
                                    }
                                    else -> expr += key
                                }
                            }
                        )
                    }
                }
            }

            // 3. Wallet Selector
            Text(
                text = if (txType == TxType.TRANSFER) "Từ ví" else "Chọn ví / nguồn tiền",
                style = MaterialTheme.typography.titleSmall
            )
            val activeWallets = wallets.filter { !it.archived }
            if (activeWallets.isEmpty()) {
                Text(
                    text = "Bạn chưa có ví nào. Vui lòng vào Ví tiền hoặc Hướng dẫn để tạo nguồn tiền trước.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeWallets.forEach { w ->
                        FilterChip(
                            selected = selectedWalletId == w.id,
                            onClick = { selectedWalletId = w.id },
                            label = { Text(w.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            if (txType == TxType.TRANSFER) {
                Text("Đến ví", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    wallets.filter { !it.archived && it.id != selectedWalletId }.forEach { w ->
                        FilterChip(
                            selected = selectedToWalletId == w.id,
                            onClick = { selectedToWalletId = w.id },
                            label = { Text(w.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            } else {
                // 4. Category Selector
                Text("Danh mục", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            // 5. Simple Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Ghi chú (tùy chọn)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input")
            )

            // 6. Collapsible Advanced Options (Multi-currency, Subcategory, Split, Tags, Receipt AI)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showAdvancedOptions = !showAdvancedOptions }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tùy chọn nâng cao (Tiền tệ, #tag, Hóa đơn AI)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (showAdvancedOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            AnimatedVisibility(visible = showAdvancedOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Đơn vị tiền tệ", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultSeedData.supportedCurrencies.forEach { code ->
                            FilterChip(
                                selected = selectedCurrency == code,
                                onClick = { selectedCurrency = code },
                                label = { Text(code) }
                            )
                        }
                    }

                    if (txType != TxType.TRANSFER && activeCategory != null && activeCategory.subcategories.isNotEmpty()) {
                        Text("Chi tiết nhóm con", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeCategory.subcategories.forEach { sub ->
                                FilterChip(
                                    selected = selectedSubcategory == sub,
                                    onClick = {
                                        selectedSubcategory = if (selectedSubcategory == sub) "" else sub
                                    },
                                    label = { Text(sub) }
                                )
                            }
                        }
                    }

                    if (txType == TxType.EXPENSE && filteredCategories.size >= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.CallSplit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Chia tách hóa đơn (2 danh mục)", style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(checked = splitMode, onCheckedChange = { splitMode = it })
                        }
                        if (splitMode && amountInVnd > 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Danh mục phụ:", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    filteredCategories.filter { it.id != selectedCategoryId }.forEach { cat ->
                                        FilterChip(
                                            selected = secondaryCategoryId == cat.id,
                                            onClick = { secondaryCategoryId = cat.id },
                                            label = { Text(cat.name) }
                                        )
                                    }
                                }
                                var splitText by remember(amountInVnd) {
                                    mutableStateOf((amountInVnd * 0.3).toLong().toString())
                                }
                                secondarySplitAmount = splitText.toDoubleOrNull()?.coerceIn(0.0, amountInVnd) ?: 0.0
                                OutlinedTextField(
                                    value = splitText,
                                    onValueChange = { splitText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Số tiền cho danh mục phụ (VND)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Danh mục chính nhận: ${CurrencyFormatter.formatVnd((amountInVnd - secondarySplitAmount).coerceAtLeast(0.0))}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        label = { Text("Cửa hàng / Đối tác (tùy chọn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            label = { Text("Thêm thẻ #tag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val clean = tagInput.trim().removePrefix("#")
                            if (clean.isNotEmpty() && !tags.contains(clean) && tags.size < 10) {
                                tags.add(clean)
                                tagInput = ""
                            }
                        }) {
                            Text("+ Thẻ", maxLines = 1)
                        }
                    }
                    if (tags.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tags.forEach { t ->
                                FilterChip(
                                    selected = true,
                                    onClick = { tags.remove(t) },
                                    label = { Text("#$t ×") }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ảnh hóa đơn", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                aiViewModel.analyzeReceipt(
                                    noteOrDescription = listOf(merchant, note).filter { it.isNotBlank() }.joinToString(" - "),
                                    availableCategoryNames = categories.map { it.name },
                                    bitmap = receiptBitmap
                                )
                            },
                            enabled = receiptState !is ReceiptScanState.Analyzing && (note.isNotBlank() || merchant.isNotBlank() || receiptBitmap != null),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (receiptState is ReceiptScanState.Analyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI phân loại", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (receiptUri != null) {
                        AsyncImage(
                            model = receiptUri,
                            contentDescription = "Ảnh hóa đơn đã chọn",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    if (receiptState is ReceiptScanState.Error) {
                        Text(
                            text = (receiptState as ReceiptScanState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            HorizontalDivider()

            Button(
                onClick = {
                    val catId = if (txType == TxType.TRANSFER) {
                        categories.firstOrNull()?.id ?: "cat_transfer"
                    } else {
                        selectedCategoryId
                    }
                    val splits = if (splitMode && txType == TxType.EXPENSE && secondarySplitAmount > 0 && amountInVnd > secondarySplitAmount) {
                        val mainCatName = activeCategory?.name ?: "Chính"
                        val secCat = filteredCategories.firstOrNull { it.id == secondaryCategoryId }
                        listOf(
                            SplitItem(catId, mainCatName, amountInVnd - secondarySplitAmount),
                            SplitItem(secondaryCategoryId, secCat?.name ?: "Phụ", secondarySplitAmount)
                        )
                    } else {
                        emptyList()
                    }
                    onSave(
                        FinanceTransaction(
                            txType = txType.name,
                            originalAmount = evaluatedAmount,
                            currencyCode = selectedCurrency,
                            exchangeRateToVnd = rateToVnd,
                            amountInVnd = amountInVnd,
                            walletId = selectedWalletId,
                            toWalletId = if (txType == TxType.TRANSFER) selectedToWalletId else null,
                            categoryId = catId,
                            subcategory = selectedSubcategory.ifBlank { null },
                            tags = tags.toList(),
                            splitItems = splits,
                            note = note.ifBlank { null },
                            merchant = merchant.ifBlank { null },
                            receiptUri = receiptUri?.toString(),
                            occurredAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    aiViewModel.resetReceiptState()
                    onDismiss()
                },
                enabled = evaluatedAmount > 0 && selectedWalletId.isNotBlank() &&
                    (txType != TxType.TRANSFER || (selectedToWalletId.isNotBlank() && selectedToWalletId != selectedWalletId)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button")
            ) {
                Text("Lưu giao dịch", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CalculatorKeypad(onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("0", "000", "=", "+"),
        listOf("C", "DEL")
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+", "=", "C", "DEL")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (key == "=") MaterialTheme.colorScheme.primary
                        else if (isOp) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onKey(key) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "DEL") {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Xóa",
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (key == "=") MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun evaluateExpression(input: String): Double {
    if (input.isBlank()) return 0.0
    val normalized = input.replace("×", "*").replace("÷", "/")
    return try {
        val tokens = mutableListOf<String>()
        var current = StringBuilder()
        for (ch in normalized) {
            if (ch.isDigit() || ch == '.') {
                current.append(ch)
            } else if (ch in listOf('+', '-', '*', '/')) {
                if (current.isNotEmpty()) {
                    tokens.add(current.toString())
                    current = StringBuilder()
                }
                tokens.add(ch.toString())
            }
        }
        if (current.isNotEmpty()) tokens.add(current.toString())
        if (tokens.isEmpty()) return 0.0

        val pass1 = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if ((t == "*" || t == "/") && pass1.isNotEmpty() && i + 1 < tokens.size) {
                val left = pass1.removeAt(pass1.lastIndex).toDoubleOrNull() ?: 0.0
                val right = tokens[i + 1].toDoubleOrNull() ?: 1.0
                val res = if (t == "*") left * right else if (right != 0.0) left / right else left
                pass1.add(res.toString())
                i += 2
            } else {
                pass1.add(t)
                i++
            }
        }
        var total = pass1.firstOrNull()?.toDoubleOrNull() ?: 0.0
        var j = 1
        while (j < pass1.size - 1) {
            val op = pass1[j]
            val rhs = pass1[j + 1].toDoubleOrNull() ?: 0.0
            total = if (op == "+") total + rhs else if (op == "-") total - rhs else total
            j += 2
        }
        total.coerceAtLeast(0.0)
    } catch (_: Exception) {
        0.0
    }
}

private fun decodeScaledBitmap(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val maxDim = 1024
        if (raw.width > maxDim || raw.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
            Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt(), (raw.height * ratio).toInt(), true)
        } else {
            raw
        }
    } catch (_: Exception) {
        null
    }
}
