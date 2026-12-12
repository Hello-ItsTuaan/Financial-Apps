package com.example.ui.state

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CurrencyFormatter
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.SmartReceiptSuggestion
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

sealed interface AiCoachUiState {
    data object Idle : AiCoachUiState
    data object Loading : AiCoachUiState
    data class Streaming(val partialText: String) : AiCoachUiState
    data object Ready : AiCoachUiState
    data class Error(val message: String) : AiCoachUiState
}

sealed interface ReceiptScanState {
    data object Idle : ReceiptScanState
    data object Analyzing : ReceiptScanState
    data class Suggested(val suggestion: SmartReceiptSuggestion) : ReceiptScanState
    data class Error(val message: String) : ReceiptScanState
}

class AiCoachViewModel(
    private val aiRepository: AiCoachRepository = AiCoachRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _coachState = MutableStateFlow<AiCoachUiState>(AiCoachUiState.Idle)
    val coachState: StateFlow<AiCoachUiState> = _coachState.asStateFlow()

    private val _receiptState = MutableStateFlow<ReceiptScanState>(ReceiptScanState.Idle)
    val receiptState: StateFlow<ReceiptScanState> = _receiptState.asStateFlow()

    private val history = mutableListOf<Content>()

    fun askCoach(question: String, dashboard: FinanceDashboardData?) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        val contextBlock = buildFinanceContextSummary(dashboard)
        val fullPrompt = if (history.isEmpty() && contextBlock.isNotBlank()) {
            "$contextBlock\n\nCâu hỏi của người dùng: $trimmed"
        } else {
            trimmed
        }

        _messages.value = _messages.value + ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = trimmed
        )
        _coachState.value = AiCoachUiState.Loading

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamAdvice(history.toList(), fullPrompt) { partial ->
                    _coachState.value = AiCoachUiState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    history.add(content("user") { text(fullPrompt) })
                    history.add(content("model") { text(reply) })
                    _messages.value = _messages.value + ChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = reply
                    )
                    _coachState.value = AiCoachUiState.Ready
                } else {
                    _coachState.value = AiCoachUiState.Error("Trợ lý AI không trả về nội dung.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach timed out", e)
                _coachState.value = AiCoachUiState.Error("Yêu cầu AI quá thời gian. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach failed", e)
                _coachState.value = AiCoachUiState.Error(
                    e.localizedMessage ?: "Không thể kết nối trợ lý AI."
                )
            }
        }
    }

    fun analyzeReceipt(
        noteOrDescription: String,
        availableCategoryNames: List<String>,
        bitmap: Bitmap? = null
    ) {
        if (noteOrDescription.isBlank() && bitmap == null) return
        _receiptState.value = ReceiptScanState.Analyzing
        viewModelScope.launch {
            try {
                val suggestion = aiRepository.analyzeReceiptOrNote(
                    noteOrDescription = noteOrDescription.ifBlank { "Hóa đơn đính kèm" },
                    availableCategoryNames = availableCategoryNames,
                    bitmap = bitmap
                )
                _receiptState.value = ReceiptScanState.Suggested(suggestion)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Receipt analysis timed out", e)
                _receiptState.value = ReceiptScanState.Error("Phân tích hóa đơn quá thời gian.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt analysis failed", e)
                _receiptState.value = ReceiptScanState.Error(
                    e.localizedMessage ?: "Không thể phân tích hóa đơn."
                )
            }
        }
    }

    fun resetReceiptState() {
        _receiptState.value = ReceiptScanState.Idle
    }

    fun clearChat() {
        history.clear()
        _messages.value = emptyList()
        _coachState.value = AiCoachUiState.Idle
    }

    private fun buildFinanceContextSummary(data: FinanceDashboardData?): String {
        if (data == null) return ""
        val a = data.analytics
        val topCategories = a.donutSlices.take(5).joinToString("; ") {
            "${it.label}: ${CurrencyFormatter.formatVnd(it.amountVnd)} (${(it.percentage * 100).toInt()}%)"
        }
        val alerts = a.budgetStatuses.filter { it.isOverThreshold }.joinToString("; ") {
            "${it.category?.name ?: "Danh mục"} đã dùng ${(it.progressRatio * 100).toInt()}%"
        }
        return """
            Dữ liệu tài chính hiện tại của người dùng (${data.selectedMonthKey}):
            - Thu nhập kỳ này: ${CurrencyFormatter.formatVnd(a.periodIncomeVnd)}
            - Chi tiêu kỳ này: ${CurrencyFormatter.formatVnd(a.periodExpenseVnd)}
            - Tài sản ròng: ${CurrencyFormatter.formatVnd(a.netWorthVnd)}
            - Safe-to-Spend còn lại/ngày: ${CurrencyFormatter.formatVnd(a.safeToSpendDailyVnd)}
            - Top danh mục chi tiêu: ${topCategories.ifBlank { "Chưa có" }}
            - Cảnh báo ngân sách: ${alerts.ifBlank { "Chưa có cảnh báo vượt ngưỡng" }}
        """.trimIndent()
    }

    private companion object {
        const val TAG = "AiCoachVM"
    }
}
