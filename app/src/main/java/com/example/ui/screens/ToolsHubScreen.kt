package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.DarkThemeMode
import com.example.data.model.DebtRecord
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.Wallet
import com.example.ui.state.AiCoachViewModel
import com.example.ui.state.FinanceDashboardData
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber

enum class ToolDestination(val title: String) {
    HUB("Công cụ & Trợ lý AI"),
    WALLETS("Đa ví & Tiền tệ"),
    BILLS("Hóa đơn định kỳ"),
    DEBTS("Sổ Nợ & Cho vay"),
    GOALS("Mục tiêu Tiết kiệm"),
    CALCULATORS("Máy tính Tài chính"),
    CATEGORIES("Danh mục Chi tiết"),
    AI_COACH("Trợ lý AI Gemini"),
    SETTINGS("Xuất Báo cáo & Cài đặt")
}

private data class ToolTile(
    val destination: ToolDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun ToolsHubScreen(
    data: FinanceDashboardData,
    activeSubScreen: ToolDestination,
    onNavigateSubScreen: (ToolDestination) -> Unit,
    aiViewModel: AiCoachViewModel,
    userEmail: String?,
    onSaveWallet: (Wallet) -> Unit,
    onDeleteWallet: (String) -> Unit,
    onUpdateRates: (Map<String, Double>) -> Unit,
    onSaveBill: (RecurringBill) -> Unit,
    onPayBill: (RecurringBill) -> Unit,
    onDeleteBill: (String) -> Unit,
    onAddDebt: (DebtRecord) -> Unit,
    onPayDebt: (DebtRecord, Double) -> Unit,
    onDeleteDebt: (String) -> Unit,
    onAddGoal: (SavingsGoal) -> Unit,
    onContributeGoal: (SavingsGoal, Double) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onTogglePrivacy: () -> Unit,
    onSelectTheme: (DarkThemeMode) -> Unit,
    onSignOut: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    if (activeSubScreen != ToolDestination.HUB) {
        BackHandler {
            onNavigateSubScreen(ToolDestination.HUB)
        }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onNavigateSubScreen(ToolDestination.HUB) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                }
                Text(activeSubScreen.title, style = MaterialTheme.typography.titleMedium)
            }
            Box(modifier = Modifier.weight(1f)) {
                when (activeSubScreen) {
                    ToolDestination.WALLETS -> WalletsAndFxScreen(
                        data = data,
                        onSaveWallet = onSaveWallet,
                        onDeleteWallet = onDeleteWallet,
                        onUpdateRates = onUpdateRates
                    )
                    ToolDestination.BILLS -> BillsAndRemindersScreen(
                        data = data,
                        onSaveBill = onSaveBill,
                        onPayBill = onPayBill,
                        onDeleteBill = onDeleteBill
                    )
                    ToolDestination.DEBTS -> DebtsLedgerScreen(
                        data = data,
                        onAddDebt = onAddDebt,
                        onPayDebt = onPayDebt,
                        onDeleteDebt = onDeleteDebt
                    )
                    ToolDestination.GOALS -> SavingsGoalsScreen(
                        data = data,
                        onAddGoal = onAddGoal,
                        onContributeGoal = onContributeGoal,
                        onDeleteGoal = onDeleteGoal
                    )
                    ToolDestination.CALCULATORS -> CalculatorsScreen(data = data)
                    ToolDestination.CATEGORIES -> CategoryManagerScreen(
                        data = data,
                        onSaveCategory = onSaveCategory
                    )
                    ToolDestination.AI_COACH -> AiCoachScreen(
                        data = data,
                        aiViewModel = aiViewModel
                    )
                    ToolDestination.SETTINGS -> SettingsExportScreen(
                        data = data,
                        userEmail = userEmail,
                        onTogglePrivacy = onTogglePrivacy,
                        onSelectTheme = onSelectTheme,
                        onSignOut = onSignOut,
                        onStatusMessage = onStatusMessage
                    )
                    ToolDestination.HUB -> Unit
                }
            }
        }
        return
    }

    val tiles = listOf(
        ToolTile(
            ToolDestination.AI_COACH,
            "Trợ lý AI Tài chính",
            "Phân tích thói quen & gợi ý tiết kiệm",
            Icons.Rounded.AutoAwesome,
            EmeraldPrimary
        ),
        ToolTile(
            ToolDestination.WALLETS,
            "Đa ví & Ngoại tệ",
            "${data.wallets.size} ví • Quy đổi 7 tiền tệ",
            Icons.Rounded.AccountBalanceWallet,
            TransferBlue
        ),
        ToolTile(
            ToolDestination.BILLS,
            "Hóa đơn định kỳ",
            "${data.bills.size} hóa đơn • Nhắc thanh toán",
            Icons.AutoMirrored.Rounded.ReceiptLong,
            WarningAmber
        ),
        ToolTile(
            ToolDestination.DEBTS,
            "Sổ Nợ & Cho vay",
            "${data.debts.size} khoản theo dõi",
            Icons.Rounded.Handshake,
            VioletAccent
        ),
        ToolTile(
            ToolDestination.GOALS,
            "Mục tiêu Tiết kiệm",
            "${data.goals.size} quỹ tích lũy",
            Icons.Rounded.Savings,
            IncomeGreen
        ),
        ToolTile(
            ToolDestination.CALCULATORS,
            "Máy tính Tài chính",
            "Lãi kép • Trả góp EMI • Dự phòng",
            Icons.Rounded.Calculate,
            TealAccent
        ),
        ToolTile(
            ToolDestination.CATEGORIES,
            "Phân loại Danh mục",
            "${data.categories.size} nhóm & nhóm con",
            Icons.Rounded.Category,
            EmeraldPrimary
        ),
        ToolTile(
            ToolDestination.SETTINGS,
            "PDF/Excel & Cài đặt",
            "Xuất báo cáo • Sáng/Tối • Bảo mật",
            Icons.Rounded.Tune,
            TransferBlue
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Trung tâm Công cụ & Trợ lý AI",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(tiles) { tile ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigateSubScreen(tile.destination) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tile.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(tile.icon, contentDescription = tile.title, tint = tile.accent)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(tile.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tile.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
