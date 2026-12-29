package `in`.co.dnk.hindacc.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import `in`.co.dnk.hindacc.model.AccountRow
import `in`.co.dnk.hindacc.model.LedgerEntry
import `in`.co.dnk.hindacc.model.SummaryBalanceRow
import `in`.co.dnk.hindacc.model.VoucherType
import java.io.File
import java.io.FileOutputStream

/**
 * Generates crisp A4 (595 x 842 pt) PDF statements using Android's built-in PdfDocument API
 * and opens the native Android share / view sheet via FileProvider.
 */
object PdfExporter {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36f

    private val bluePrimary = Color.rgb(29, 78, 216)
    private val blueText = Color.rgb(30, 64, 175)
    private val blueBg = Color.rgb(219, 234, 254)
    private val rosePrimary = Color.rgb(190, 18, 60)
    private val roseBg = Color.rgb(255, 228, 230)
    private val slateDark = Color.rgb(15, 23, 42)
    private val slateMuted = Color.rgb(71, 85, 105)
    private val slateLight = Color.rgb(241, 245, 249)
    private val borderGray = Color.rgb(226, 232, 240)

    fun exportAndShareLedger(
        context: Context,
        cmpname: String,
        yearname: String,
        fystart: String,
        account: AccountRow,
        entries: List<LedgerEntry>,
        closingBalance: Double,
        showRunning: Boolean
    ) {
        val doc = PdfDocument()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            strokeWidth = 0.7f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
        var canvas = page.canvas

        fun drawHeader(isFirst: Boolean): Float {
            fillPaint.color = bluePrimary
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 66f, fillPaint)
            textPaint.color = Color.WHITE
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 15f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(cmpname, MARGIN, 29f, textPaint)

            textPaint.typeface = Typeface.DEFAULT
            textPaint.textSize = 9.5f
            canvas.drawText(
                "Account Ledger Statement  |  $yearname  |  FY Starts ${FormatUtils.formatDateDisplay(fystart)}",
                MARGIN,
                48f,
                textPaint
            )

            var y = 88f
            if (isFirst) {
                textPaint.color = slateDark
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = 12f
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(account.accname, MARGIN, y, textPaint)

                textPaint.typeface = Typeface.DEFAULT
                textPaint.textSize = 9f
                textPaint.color = slateMuted
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Printed: ${FormatUtils.formatDateDisplay(FormatUtils.todayIso())}", PAGE_W - MARGIN, y, textPaint)

                val meta = listOf(account.cityname, account.description).filter { it.isNotBlank() }.joinToString(" · ")
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(meta.ifBlank { "General Ledger Account" }, MARGIN, y + 15f, textPaint)
                y += 30f
            }

            // Table Header
            fillPaint.color = slateLight
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 22f, fillPaint)
            canvas.drawLine(MARGIN, y + 22f, PAGE_W - MARGIN, y + 22f, linePaint)

            textPaint.color = slateDark
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Date", MARGIN + 6f, y + 14.5f, textPaint)
            canvas.drawText("Type", MARGIN + 68f, y + 14.5f, textPaint)
            canvas.drawText("Description", MARGIN + 132f, y + 14.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            if (showRunning) {
                canvas.drawText("Amount", PAGE_W - MARGIN - 110f, y + 14.5f, textPaint)
                canvas.drawText("Running", PAGE_W - MARGIN - 6f, y + 14.5f, textPaint)
            } else {
                canvas.drawText("Amount (Dr/Cr)", PAGE_W - MARGIN - 6f, y + 14.5f, textPaint)
            }
            return y + 22f
        }

        fun drawFooter() {
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textSize = 8f
            textPaint.color = slateMuted
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Generated by Hind Acc 10.0  ·  Page $pageNumber", PAGE_W / 2f, PAGE_H - 18f, textPaint)
        }

        var y = drawHeader(true)
        var running = 0.0
        val rowHeight = 21f

        entries.forEach { e ->
            if (y + rowHeight > PAGE_H - 72f) {
                drawFooter()
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                y = drawHeader(false)
            }
            running += e.amount

            if (e.isopening == 1) {
                fillPaint.color = Color.rgb(248, 250, 252)
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowHeight, fillPaint)
            }

            textPaint.typeface = Typeface.DEFAULT
            textPaint.textSize = 8.2f
            textPaint.color = slateDark
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(FormatUtils.formatDateDisplay(e.transdate), MARGIN + 6f, y + 13.5f, textPaint)
            val typeStr = if (e.isopening == 1) "Opening" else VoucherType.fromId(e.vouchtype).displayName
            canvas.drawText(typeStr.take(10), MARGIN + 68f, y + 13.5f, textPaint)

            val maxDescChars = if (showRunning) 32 else 46
            val rawDesc = e.description.ifBlank { if (e.isopening == 1) "Opening Balance" else "—" }
            val desc = if (rawDesc.length > maxDescChars) rawDesc.take(maxDescChars - 1) + "…" else rawDesc
            canvas.drawText(desc, MARGIN + 132f, y + 13.5f, textPaint)

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = if (e.amount < 0) rosePrimary else blueText
            if (showRunning) {
                canvas.drawText(FormatUtils.formatINR(e.amount, true), PAGE_W - MARGIN - 110f, y + 13.5f, textPaint)
                textPaint.color = if (running < 0) rosePrimary else blueText
                canvas.drawText(FormatUtils.formatINR(running, true), PAGE_W - MARGIN - 6f, y + 13.5f, textPaint)
            } else {
                canvas.drawText(FormatUtils.formatINR(e.amount, true), PAGE_W - MARGIN - 6f, y + 13.5f, textPaint)
            }

            canvas.drawLine(MARGIN, y + rowHeight, PAGE_W - MARGIN, y + rowHeight, linePaint)
            y += rowHeight
        }

        if (entries.isEmpty()) {
            textPaint.color = slateMuted
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 9.5f
            canvas.drawText("No entries recorded for this account.", PAGE_W / 2f, y + 20f, textPaint)
            y += 32f
        }

        // Closing balance box
        y += 14f
        if (y + 34f > PAGE_H - 40f) {
            drawFooter()
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            canvas = page.canvas
            y = 48f
        }

        val isCr = closingBalance < -0.004
        fillPaint.color = if (isCr) roseBg else blueBg
        val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 30f)
        canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
        textPaint.color = if (isCr) rosePrimary else blueText
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 11f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Closing Balance", MARGIN + 12f, y + 19f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(FormatUtils.formatINR(closingBalance, true), PAGE_W - MARGIN - 12f, y + 19f, textPaint)

        drawFooter()
        doc.finishPage(page)

        val safeAcc = account.accname.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Account" }
        saveAndSharePdf(context, doc, "Ledger_${safeAcc}.pdf")
    }

    fun exportAndShareSummary(
        context: Context,
        cmpname: String,
        yearname: String,
        isReceivable: Boolean,
        rows: List<SummaryBalanceRow>
    ) {
        val doc = PdfDocument()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderGray
            strokeWidth = 0.7f
        }
        val title = if (isReceivable) "Receivable Summary (Dr)" else "Payables Summary (Cr)"
        val side = if (isReceivable) "Dr" else "Cr"
        val headerColor = if (isReceivable) bluePrimary else rosePrimary

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
        var canvas = page.canvas

        fun drawHeader(): Float {
            fillPaint.color = headerColor
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 66f, fillPaint)
            textPaint.color = Color.WHITE
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 15f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(cmpname, MARGIN, 29f, textPaint)
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textSize = 9.5f
            canvas.drawText("$title  |  $yearname  |  Printed: ${FormatUtils.formatDateDisplay(FormatUtils.todayIso())}", MARGIN, 48f, textPaint)

            val y = 84f
            fillPaint.color = slateLight
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 22f, fillPaint)
            textPaint.color = slateDark
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 8.5f
            canvas.drawText("#", MARGIN + 8f, y + 14.5f, textPaint)
            canvas.drawText("Account Name", MARGIN + 34f, y + 14.5f, textPaint)
            canvas.drawText("City", MARGIN + 290f, y + 14.5f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Balance ($side)", PAGE_W - MARGIN - 8f, y + 14.5f, textPaint)
            return y + 22f
        }

        var y = drawHeader()
        var total = 0.0
        rows.forEachIndexed { i, r ->
            if (y + 22f > PAGE_H - 68f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
                canvas = page.canvas
                y = drawHeader()
            }
            total += r.balance
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textSize = 9f
            textPaint.color = slateDark
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("${i + 1}", MARGIN + 8f, y + 14f, textPaint)
            canvas.drawText(r.accname.take(36), MARGIN + 34f, y + 14f, textPaint)
            textPaint.color = slateMuted
            canvas.drawText(r.cityname.ifBlank { "—" }.take(18), MARGIN + 290f, y + 14f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = headerColor
            canvas.drawText("${FormatUtils.formatINR(r.balance)} $side", PAGE_W - MARGIN - 8f, y + 14f, textPaint)
            canvas.drawLine(MARGIN, y + 21f, PAGE_W - MARGIN, y + 21f, linePaint)
            y += 21f
        }

        y += 14f
        fillPaint.color = if (isReceivable) blueBg else roseBg
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 30f), 6f, 6f, fillPaint)
        textPaint.color = headerColor
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 11f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Total ${if (isReceivable) "Receivable" else "Payables"}", MARGIN + 12f, y + 19f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("${FormatUtils.formatINR(total)} $side", PAGE_W - MARGIN - 12f, y + 19f, textPaint)

        doc.finishPage(page)
        saveAndSharePdf(context, doc, "${if (isReceivable) "Receivable" else "Payables"}.pdf")
    }

    private fun saveAndSharePdf(context: Context, doc: PdfDocument, fileName: String) {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share or Save A4 PDF"))
    }
}
