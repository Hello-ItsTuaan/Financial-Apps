package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.Category
import com.example.data.model.FinanceTransaction
import com.example.data.model.Wallet
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportManager {

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportCsvAndShare(
        context: Context,
        transactions: List<FinanceTransaction>,
        wallets: Map<String, Wallet>,
        categories: Map<String, Category>
    ): Result<String> {
        return try {
            val dir = ensureExportDir(context)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val file = File(dir, "BaoCao_SoChiTieu_$stamp.csv")
            val sb = StringBuilder()
            // UTF-8 BOM so Microsoft Excel opens Vietnamese diacritics cleanly
            sb.append('\uFEFF')
            sb.append("Ngày,Giờ,Loại,Danh mục,Danh mục con,Ví,Số tiền gốc,Tiền tệ,Quy đổi VND,Thẻ tag,Đối tác,Ghi chú\n")
            transactions.sortedByDescending { it.occurredAtEpochMs }.forEach { tx ->
                val date = DateTimeHelper.formatShortDate(tx.occurredAtEpochMs)
                val time = DateTimeHelper.formatTime(tx.occurredAtEpochMs)
                val typeLabel = when (tx.txType) {
                    "INCOME" -> "Thu nhập"
                    "TRANSFER" -> "Chuyển khoản"
                    else -> "Chi tiêu"
                }
                val catName = categories[tx.categoryId]?.name ?: tx.categoryId
                val walletName = wallets[tx.walletId]?.name ?: tx.walletId
                val tags = tx.tags.joinToString(";")
                sb.append(
                    listOf(
                        date,
                        time,
                        typeLabel,
                        escapeCsv(catName),
                        escapeCsv(tx.subcategory.orEmpty()),
                        escapeCsv(walletName),
                        tx.originalAmount.toString(),
                        tx.currencyCode,
                        tx.amountInVnd.toLong().toString(),
                        escapeCsv(tags),
                        escapeCsv(tx.merchant.orEmpty()),
                        escapeCsv(tx.note.orEmpty())
                    ).joinToString(",")
                ).append("\n")
            }
            file.writeText(sb.toString(), Charsets.UTF_8)
            shareFile(context, file, "text/csv", "Xuất báo cáo Excel (CSV)")
            Result.success(file.name)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportPdfAndShare(
        context: Context,
        periodLabel: String,
        totalIncomeVnd: Double,
        totalExpenseVnd: Double,
        netWorthVnd: Double,
        transactions: List<FinanceTransaction>,
        categories: Map<String, Category>
    ): Result<String> {
        return try {
            val dir = ensureExportDir(context)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val file = File(dir, "BaoCao_TaiChinh_$stamp.pdf")

            val pdf = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            var page = pdf.startPage(pageInfo)
            var canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.rgb(6, 95, 70)
                textSize = 20f
                isFakeBoldText = true
            }
            val subPaint = Paint().apply {
                color = Color.rgb(71, 85, 105)
                textSize = 11f
            }
            val headerPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 13f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 10.5f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            var y = 48f
            canvas.drawText("BÁO CÁO TÀI CHÍNH CÁ NHÂN - SỔ CHI TIÊU", 36f, y, titlePaint)
            y += 20f
            canvas.drawText("Kỳ báo cáo: $periodLabel  •  Ngày xuất: ${DateTimeHelper.formatShortDate(System.currentTimeMillis())}", 36f, y, subPaint)
            y += 14f
            canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)

            y += 24f
            canvas.drawText("TỔNG QUAN DÒNG TIỀN", 36f, y, headerPaint)
            y += 18f
            canvas.drawText("• Tổng Thu nhập: ${CurrencyFormatter.formatVnd(totalIncomeVnd)}", 44f, y, bodyPaint)
            y += 16f
            canvas.drawText("• Tổng Chi tiêu: ${CurrencyFormatter.formatVnd(totalExpenseVnd)}", 44f, y, bodyPaint)
            y += 16f
            canvas.drawText("• Chênh lệch Thu - Chi: ${CurrencyFormatter.formatVnd(totalIncomeVnd - totalExpenseVnd, showSign = true)}", 44f, y, bodyPaint)
            y += 16f
            canvas.drawText("• Tổng Tài sản ròng hiện tại: ${CurrencyFormatter.formatVnd(netWorthVnd)}", 44f, y, bodyPaint)

            y += 28f
            canvas.drawText("CHI TIẾT GIAO DỊCH (${transactions.size} giao dịch)", 36f, y, headerPaint)
            y += 14f
            canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
            y += 16f

            var pageNumber = 1
            for (tx in transactions.sortedByDescending { it.occurredAtEpochMs }.take(120)) {
                if (y > pageHeight - 48f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                }
                val date = DateTimeHelper.formatShortDate(tx.occurredAtEpochMs)
                val catName = categories[tx.categoryId]?.name ?: tx.categoryId
                val sign = when (tx.txType) {
                    "INCOME" -> "+"
                    "EXPENSE" -> "-"
                    else -> "⇄"
                }
                val notePart = tx.note?.take(28)?.let { " ($it)" } ?: ""
                val line = "$date  |  $catName$notePart"
                val amountStr = "$sign${CurrencyFormatter.formatVnd(tx.amountInVnd)}"
                canvas.drawText(line.take(54), 36f, y, bodyPaint)
                canvas.drawText(amountStr, pageWidth - 150f, y, bodyPaint)
                y += 16f
            }

            pdf.finishPage(page)
            FileOutputStream(file).use { out -> pdf.writeTo(out) }
            pdf.close()

            shareFile(context, file, "application/pdf", "Xuất báo cáo PDF")
            Result.success(file.name)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"").replace("\n", " ")
        return "\"$cleaned\""
    }
}
