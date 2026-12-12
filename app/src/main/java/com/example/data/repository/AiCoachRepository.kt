package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SmartReceiptSuggestion(
    val categoryName: String,
    val subcategory: String,
    val amountVnd: Double?,
    val merchant: String,
    val note: String
)

class AiCoachRepository {

    private val coachInstruction = content {
        text(
            "Bạn là chuyên gia tư vấn tài chính cá nhân thông minh trong ứng dụng Sổ Chi Tiêu. " +
                "Luôn trả lời bằng tiếng Việt tự nhiên, súc tích, rõ ràng, định dạng số tiền bằng VND. " +
                "Chỉ đưa ra nhận xét dựa trên dữ liệu tài chính thực tế được cung cấp."
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = coachInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = coachInstruction
        )
    }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "categoryName" to Schema.string(description = "Best matching category name from the provided list"),
            "subcategory" to Schema.string(description = "Specific subcategory or short item type"),
            "amountVnd" to Schema.double(description = "Total amount in VND if detected", nullable = true),
            "merchant" to Schema.string(description = "Merchant or store name if detected"),
            "note" to Schema.string(description = "Concise Vietnamese summary note")
        ),
        optionalProperties = listOf("amountVnd")
    )

    private fun receiptConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = receiptSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = receiptConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = receiptConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAdvice(
        history: List<Content>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun analyzeReceiptOrNote(
        noteOrDescription: String,
        availableCategoryNames: List<String>,
        bitmap: Bitmap? = null
    ): SmartReceiptSuggestion {
        val categoriesStr = availableCategoryNames.joinToString(", ")
        val promptContent = content {
            if (bitmap != null) {
                image(bitmap)
            }
            text(
                "Phân tích hóa đơn hoặc mô tả chi tiêu sau để gợi ý phân loại chính xác bằng tiếng Việt.\n" +
                    "Danh sách danh mục hợp lệ: [$categoriesStr]\n" +
                    "Mô tả người dùng: \"$noteOrDescription\"\n" +
                    "Hãy chọn categoryName khớp nhất trong danh sách trên."
            )
        }

        val jsonString = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonString)
        val rawAmount = if (obj.has("amountVnd") && !obj.isNull("amountVnd")) {
            obj.optDouble("amountVnd", Double.NaN).takeIf { !it.isNaN() && it > 0 }
        } else {
            null
        }
        return SmartReceiptSuggestion(
            categoryName = obj.optString("categoryName", availableCategoryNames.firstOrNull().orEmpty()),
            subcategory = obj.optString("subcategory", ""),
            amountVnd = rawAmount,
            merchant = obj.optString("merchant", ""),
            note = obj.optString("note", noteOrDescription)
        )
    }
}
