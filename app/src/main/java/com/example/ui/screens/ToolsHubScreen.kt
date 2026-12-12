package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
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
import androidx.compose.ui.text.style.TextOverflow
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
    HUB("Tiện ích & Cài đặt"),
    WALLETS("Đa ví & Tiền tệ"),
    BILLS("Hóa đơn định kỳ"),
    DEBTS("Sổ Nợ & Cho vay"),
    GOALS("Mục tiêu Tiết kiệm"),
    CALCULATORS("Máy tính Tài chính"),
    CATEGORIES("Danh mục Chi tiết"),
    AI_COACH("Trợ lý AI Gemini"),
    SETTINGS("Hồ sơ & Cài đặt")
}

private data class ToolRowSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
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
    onToggleLargeText: () -> Unit,
    onUpdateProfile: (String, String, List<String>, Double) -> Unit,
    onOpenGuide: () -> Unit,
    onStartLiveTour: () -> Unit,
    onResetToClean: () -> Unit,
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
                Text(
                    text = activeSubScreen.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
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
                        onToggleLargeText = onToggleLargeText,
                        onUpdateProfile = onUpdateProfile,
                        onOpenWallets = { onNavigateSubScreen(ToolDestination.WALLETS) },
                        onOpenGuide = onOpenGuide,
                        onStartLiveTour = onStartLiveTour,
                        onResetToClean = onResetToClean,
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

    val dailyTools = listOf(
        ToolRowSpec(
            "Đa ví & Quy đổi tiền tệ",
            "${data.wallets.size} ví • Tiền mặt, Ngân hàng, Ngoại tệ",
            Icons.Rounded.AccountBalanceWallet,
            TransferBlue
        ) { onNavigateSubScreen(ToolDestination.WALLETS) },
        ToolRowSpec(
            "Hóa đơn định kỳ & Nhắc lịch",
            "${data.bills.size} hóa đơn theo dõi",
            Icons.AutoMirrored.Rounded.ReceiptLong,
            WarningAmber
        ) { onNavigateSubScreen(ToolDestination.BILLS) },
        ToolRowSpec(
            "Phân loại Danh mục",
            "${data.categories.size} nhóm thu chi & nhóm con",
            Icons.Rounded.Category,
            EmeraldPrimary
        ) { onNavigateSubScreen(ToolDestination.CATEGORIES) }
    )

    val planningTools = listOf(
        ToolRowSpec(
            "Trợ lý AI Tài chính",
            "Phân tích thói quen & gợi ý tiết kiệm",
            Icons.Rounded.AutoAwesome,
            EmeraldPrimary
        ) { onNavigateSubScreen(ToolDestination.AI_COACH) },
        ToolRowSpec(
            "Mục tiêu Tiết kiệm",
            "${data.goals.size} quỹ tích lũy",
            Icons.Rounded.Savings,
            IncomeGreen
        ) { onNavigateSubScreen(ToolDestination.GOALS) },
        ToolRowSpec(
            "Sổ Nợ & Cho vay",
            "${data.debts.size} khoản công nợ",
            Icons.Rounded.Handshake,
            VioletAccent
        ) { onNavigateSubScreen(ToolDestination.DEBTS) },
        ToolRowSpec(
            "Máy tính Lãi kép & Trả góp",
            "Tính lãi tiết kiệm, EMI, quỹ dự phòng",
            Icons.Rounded.Calculate,
            TealAccent
        ) { onNavigateSubScreen(ToolDestination.CALCULATORS) }
    )

    val systemTools = listOf(
        ToolRowSpec(
            "Hồ sơ cá nhân & Cài đặt",
            "Avatar, Nguồn thu, Chế độ Người lớn tuổi ON/OFF",
            Icons.Rounded.Tune,
            TransferBlue
        ) { onNavigateSubScreen(ToolDestination.SETTINGS) },
        ToolRowSpec(
            "Tour hướng dẫn trực tiếp (Hoạt ảnh)",
            "Chỉ dẫn từng nút ngay trên màn hình thật",
            Icons.Rounded.PlayCircleOutline,
            IncomeGreen
        ) { onStartLiveTour() },
        ToolRowSpec(
            "Thiết lập Ví & Khoản chi từ đầu",
            "Hướng dẫn chọn nguồn tiền hoặc đưa về 0 ₫",
            Icons.Rounded.HelpOutline,
            EmeraldPrimary
        ) { onOpenGuide() }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Tiện ích & Cài đặt", style = MaterialTheme.typography.titleLarge)
        }
        item {
            ToolSectionHeader("Quản lý hàng ngày")
        }
        items(dailyTools.size) { idx -> ToolListCard(dailyTools[idx]) }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            ToolSectionHeader("Kế hoạch & Trợ lý thông minh")
        }
        items(planningTools.size) { idx -> ToolListCard(planningTools[idx]) }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            ToolSectionHeader("Cá nhân hóa & Hướng dẫn")
        }
        items(systemTools.size) { idx -> ToolListCard(systemTools[idx]) }
    }
}

@Composable
private fun ToolSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ToolListCard(spec: ToolRowSpec) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = spec.onClick)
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(spec.accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(spec.icon, contentDescription = spec.title, tint = spec.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
