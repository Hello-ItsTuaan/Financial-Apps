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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CurrencyFormatter
import com.example.core.DateTimeHelper
import com.example.core.ExportManager
import com.example.data.model.FinanceTransaction
import com.example.data.model.TxType
import com.example.ui.components.EmptyFinanceState
import com.example.ui.state.FinanceDashboardData
import com.example.ui.state.TransactionFilter
import com.example.ui.state.TxSortOrder

@Composable
fun TransactionsScreen(
    data: FinanceDashboardData,
    onUpdateFilter: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onClearFilter: () -> Unit,
    onDeleteTransaction: (FinanceTransaction) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val catMap = data.categories.associateBy { it.id }
    val walletMap = data.wallets.associateBy { it.id }
    val allTags = remember(data.transactions) {
        data.transactions.flatMap { it.tags }.distinct().sorted()
    }
    var inspectedTx by remember { mutableStateOf<FinanceTransaction?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sổ giao dịch (${data.filteredTransactions.size})",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            ExportManager.exportPdfAndShare(
                                context = context,
                                periodLabel = data.timePreset.label,
                                totalIncomeVnd = data.analytics.periodIncomeVnd,
                                totalExpenseVnd = data.analytics.periodExpenseVnd,
                                netWorthVnd = data.analytics.netWorthVnd,
                                transactions = data.filteredTransactions,
                                categories = catMap
                            ).onSuccess { onStatusMessage("Đã tạo báo cáo PDF: $it") }
                                .onFailure { onStatusMessage("Lỗi xuất PDF: ${it.localizedMessage}") }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Xuất PDF", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            ExportManager.exportCsvAndShare(
                                context = context,
                                transactions = data.filteredTransactions,
                                wallets = walletMap,
                                categories = catMap
                            ).onSuccess { onStatusMessage("Đã tạo file Excel CSV: $it") }
                                .onFailure { onStatusMessage("Lỗi xuất Excel: ${it.localizedMessage}") }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Xuất Excel CSV", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Excel", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                }
            }

            OutlinedTextField(
                value = data.filter.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    val f = data.filter
                    if (f.query.isNotEmpty() || f.txType != null || f.walletId != null ||
                        f.tag != null || f.categoryId != null || f.startEpochMs != null
                    ) {
                        IconButton(onClick = onClearFilter) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Xóa bộ lọc")
                        }
                    }
                },
                placeholder = { Text("Tìm theo ghi chú, cửa hàng, danh mục, #tag...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_search_input")
            )

            // Type & Sort Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxType.entries.forEach { t ->
                    FilterChip(
                        selected = data.filter.txType == t.name,
                        onClick = {
                            onUpdateFilter {
                                it.copy(txType = if (it.txType == t.name) null else t.name)
                            }
                        },
                        label = { Text(t.label) }
                    )
                }
                TxSortOrder.entries.forEach { s ->
                    FilterChip(
                        selected = data.filter.sortOrder == s,
                        onClick = { onUpdateFilter { it.copy(sortOrder = s) } },
                        label = { Text(s.label) }
                    )
                }
            }

            // Wallet, Category, Date Range & Tag filter row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (data.filter.categoryId != null) {
                    val catLabel = catMap[data.filter.categoryId]?.name ?: data.filter.categoryId
                    FilterChip(
                        selected = true,
                        onClick = { onUpdateFilter { it.copy(categoryId = null) } },
                        label = { Text("Nhóm: $catLabel ×") }
                    )
                }
                if (data.filter.startEpochMs != null && data.filter.endEpochMs != null) {
                    val rangeLabel = "${DateTimeHelper.formatShortDate(data.filter.startEpochMs)}–${DateTimeHelper.formatShortDate(data.filter.endEpochMs)}"
                    FilterChip(
                        selected = true,
                        onClick = { onUpdateFilter { it.copy(startEpochMs = null, endEpochMs = null) } },
                        label = { Text("Kỳ: $rangeLabel ×") }
                    )
                }
                data.wallets.filter { !it.archived }.forEach { w ->
                    FilterChip(
                        selected = data.filter.walletId == w.id,
                        onClick = {
                            onUpdateFilter {
                                it.copy(walletId = if (it.walletId == w.id) null else w.id)
                            }
                        },
                        label = { Text(w.name) }
                    )
                }
                allTags.forEach { tag ->
                    FilterChip(
                        selected = data.filter.tag == tag,
                        onClick = {
                            onUpdateFilter {
                                it.copy(tag = if (it.tag == tag) null else tag)
                            }
                        },
                        label = { Text("#$tag") }
                    )
                }
            }
        }

        if (data.filteredTransactions.isEmpty()) {
            EmptyFinanceState(
                title = "Không tìm thấy giao dịch phù hợp",
                subtitle = "Thử thay đổi bộ lọc hoặc nhấn nút (+) để thêm giao dịch mới."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(data.filteredTransactions, key = { it.id }) { tx ->
                    val cat = catMap[tx.categoryId]
                    TransactionRowCard(
                        tx = tx,
                        categoryName = cat?.name ?: if (tx.txType == TxType.TRANSFER.name) "Chuyển khoản" else "Khác",
                        categoryColor = cat?.colorHex ?: "#0284C7",
                        categoryIcon = cat?.iconName ?: "category",
                        walletName = walletMap[tx.walletId]?.name ?: "Ví",
                        privacyMode = data.profile.privacyMode,
                        onClick = { inspectedTx = tx }
                    )
                }
            }
        }
    }

    if (inspectedTx != null) {
        val tx = inspectedTx!!
        AlertDialog(
            onDismissRequest = { inspectedTx = null },
            title = {
                Text(catMap[tx.categoryId]?.name ?: "Chi tiết giao dịch")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Số tiền: ${CurrencyFormatter.formatVnd(tx.amountInVnd, data.profile.privacyMode)}")
                    if (tx.currencyCode != "VND") {
                        Text("Nguyên tệ: ${CurrencyFormatter.formatCurrency(tx.originalAmount, tx.currencyCode, data.profile.privacyMode)}")
                    }
                    Text("Ví: ${walletMap[tx.walletId]?.name ?: tx.walletId}")
                    if (!tx.toWalletId.isNullOrBlank()) {
                        Text("Đến ví: ${walletMap[tx.toWalletId]?.name ?: tx.toWalletId}")
                    }
                    if (!tx.subcategory.isNullOrBlank()) Text("Nhóm con: ${tx.subcategory}")
                    if (!tx.merchant.isNullOrBlank()) Text("Đối tác: ${tx.merchant}")
                    if (!tx.note.isNullOrBlank()) Text("Ghi chú: ${tx.note}")
                    if (tx.tags.isNotEmpty()) Text("Thẻ: ${tx.tags.joinToString(" ") { "#$it" }}")
                    if (tx.splitItems.isNotEmpty()) {
                        Text("Chia tách:")
                        tx.splitItems.forEach { s ->
                            Text("  • ${s.categoryName}: ${CurrencyFormatter.formatVnd(s.amountInVnd, data.profile.privacyMode)}")
                        }
                    }
                    Text("Thời gian: ${DateTimeHelper.formatShortDate(tx.occurredAtEpochMs)} ${DateTimeHelper.formatTime(tx.occurredAtEpochMs)}")
                    if (!tx.receiptUri.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AsyncImage(
                            model = tx.receiptUri,
                            contentDescription = "Ảnh hóa đơn",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedTx = null }) {
                    Text("Đóng")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx)
                        inspectedTx = null
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Xóa & hoàn số dư", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}
