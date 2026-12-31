package `in`.org.creditbuddy.app.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object KfsPdfGenerator {
    fun generateAndOpenKfsPdf(
        context: Context,
        loanTitle: String,
        amount: Double,
        tenureDays: Int,
        interest: Double,
        processingFee: Double,
        apr: Double,
        nbfcPartner: String
    ): File? {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 page size
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val paint = Paint()
            paint.isAntiAlias = true

            // Header Background
            paint.color = Color.parseColor("#14100F")
            canvas.drawRect(0f, 0f, 595f, 90f, paint)

            // Header Title
            paint.color = Color.parseColor("#C8FF3D")
            paint.textSize = 22f
            paint.isFakeBoldText = true
            canvas.drawText("CREDITBUDDY - RBI KEY FACT STATEMENT (KFS)", 40f, 50f, paint)

            paint.color = Color.parseColor("#FBF7EF")
            paint.textSize = 11f
            paint.isFakeBoldText = false
            canvas.drawText("Regulatory Disclosure Document (Digital Lending Guidelines 2026)", 40f, 72f, paint)

            // Section 1: Summary Table
            var startY = 130f

            paint.color = Color.parseColor("#14100F")
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("1. Key Loan Terms", 40f, startY, paint)

            startY += 20f

            val labels = arrayOf(
                "Loan Product Name" to loanTitle,
                "Lending Partner (NBFC)" to nbfcPartner,
                "Sanctioned Loan Amount" to "₹${amount.toInt()}",
                "Tenure (Days)" to "$tenureDays Days",
                "Upfront Interest Deducted" to "₹${interest.toInt()}",
                "Processing & Documentation Fee" to "₹${processingFee.toInt()}",
                "Net Disbursal Amount" to "₹${(amount - interest - processingFee).toInt()}",
                "Total Amount Repayable" to "₹${amount.toInt()}",
                "Annual Percentage Rate (APR)" to "$apr %",
                "Cooling-Off Period" to "3 Days (Full Refund without Penalty)",
                "Penal Charge for Delay" to "2% per 7 days on outstanding"
            )

            paint.textSize = 11f
            val linePaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            for ((key, value) in labels) {
                paint.isFakeBoldText = true
                paint.color = Color.DKGRAY
                canvas.drawText(key, 40f, startY, paint)

                paint.isFakeBoldText = false
                paint.color = Color.BLACK
                canvas.drawText(value, 320f, startY, paint)

                canvas.drawLine(40f, startY + 6f, 555f, startY + 6f, linePaint)
                startY += 24f
            }

            startY += 20f
            paint.color = Color.parseColor("#14100F")
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("2. Borrower Declaration & Consent", 40f, startY, paint)

            startY += 20f
            paint.color = Color.DKGRAY
            paint.textSize = 10f
            paint.isFakeBoldText = false
            val declarationText = arrayOf(
                "• The borrower acknowledges receipt and review of this Key Fact Statement prior to disbursal.",
                "• All digital lending operations strictly adhere to RBI Fair Practices Code Guidelines.",
                "• Auto-debit / mandate execution occurs upon due date without hidden charges.",
                "• Grievance & Support: support@creditbuddy.in (verified NBFC GRO contact published prior to live disbursal)"
            )

            for (line in declarationText) {
                canvas.drawText(line, 40f, startY, paint)
                startY += 16f
            }

            pdfDocument.finishPage(page)

            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, "KFS_Statement_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()

            // Open Intent
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open Key Fact Statement"))

            return file
        } catch (_: Exception) {
            return null
        }
    }
}
