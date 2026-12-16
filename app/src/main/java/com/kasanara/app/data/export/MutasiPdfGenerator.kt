package com.kasanara.app.data.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.kasanara.app.data.db.CategoryEntity
import com.kasanara.app.data.db.TransactionEntity
import com.kasanara.app.data.db.WalletEntity
import java.io.OutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

object MutasiPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN = 36f

    private fun formatIdr(amount: Double): String {
        val nf = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        nf.maximumFractionDigits = 0
        return nf.format(amount)
    }

    private data class WalletMutasiRow(
        val date: String,
        val description: String,
        val categoryLabel: String,
        val signedAmountText: String,
        val amountColor: Int
    )

    fun buildPdfDocument(
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        categories: List<CategoryEntity>,
        walletFilterName: String,
        startDate: String,
        endDate: String
    ): PdfDocument {
        val walletMap = wallets.associateBy { it.id }
        val catMap = categories.associateBy { it.id }

        val sorted = transactions.sortedBy { it.date }
        val totalIncome = sorted.filter { it.transactionType == "income" }.sumOf { it.amount }
        val totalExpense = sorted.filter { it.transactionType == "expense" }.sumOf { it.amount }

        val sumiColor = Color.parseColor("#0D0D15")
        val prussianColor = Color.parseColor("#003153")
        val vermilionColor = Color.parseColor("#E85D35")
        val ochreColor = Color.parseColor("#CC7722")
        val indigoColor = Color.parseColor("#2A4056")

        val titlePaint = Paint().apply {
            color = sumiColor
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sectionPaint = Paint().apply {
            color = prussianColor
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = indigoColor
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#F0E3CE")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val rowPaint = Paint().apply {
            color = sumiColor
            textSize = 9f
            typeface = Typeface.SANS_SERIF
        }
        val monoPaint = Paint().apply {
            color = sumiColor
            textSize = 9f
            typeface = Typeface.MONOSPACE
        }
        val linePaint = Paint().apply {
            color = sumiColor
            strokeWidth = 1f
        }
        val sepPaint = Paint().apply {
            color = Color.parseColor("#D5C7AE")
            strokeWidth = 0.6f
        }
        val headerBgPaint = Paint().apply { color = prussianColor }
        val boxBgPaint = Paint().apply { color = Color.parseColor("#F7EFE1") }
        val sectionBgPaint = Paint().apply { color = Color.parseColor("#EFE4D2") }

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN + 14f

        fun nextPageIfNeeded(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN) {
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN + 14f
            }
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 20f, headerBgPaint)
            val textY = topY + 13.5f
            c.drawText("TANGGAL", MARGIN + 6f, textY, headerPaint)
            c.drawText("KETERANGAN", MARGIN + 82f, textY, headerPaint)
            c.drawText("KATEGORI", MARGIN + 305f, textY, headerPaint)
            val rightHeader = Paint(headerPaint).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("NOMINAL", PAGE_WIDTH - MARGIN - 6f, textY, rightHeader)
            return topY + 34f
        }

        // Document Header
        canvas.drawText("KASANARA — LAPORAN MUTASI KEUANGAN", MARGIN, y, titlePaint)
        y += 16f
        val periodTxt = "${startDate.ifBlank { "Awal" }} s/d ${endDate.ifBlank { "Sekarang" }}"
        canvas.drawText("Periode: $periodTxt  |  Filter: $walletFilterName", MARGIN, y, subPaint)
        y += 13f
        canvas.drawText("Dicetak: ${LocalDate.now()}  |  Total Transaksi: ${sorted.size}", MARGIN, y, subPaint)
        y += 10f

        // Overall Summary Box
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, boxBgPaint)
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        canvas.drawLine(MARGIN, y + 24f, PAGE_WIDTH - MARGIN, y + 24f, linePaint)
        canvas.drawText(
            "Total Masuk: ${formatIdr(totalIncome)}   |   Total Keluar: ${formatIdr(totalExpense)}   |   Bersih: ${formatIdr(totalIncome - totalExpense)}",
            MARGIN + 8f,
            y + 15.5f,
            monoPaint
        )
        y += 38f

        if (sorted.isEmpty()) {
            canvas.drawText("Tidak ada transaksi mutasi pada periode ini.", MARGIN + 4f, y, rowPaint)
            doc.finishPage(page)
            return doc
        }

        // Build per-wallet sections
        val walletIdsInTx = linkedSetOf<String>()
        for (tx in sorted) {
            if (tx.wallet.isNotBlank()) walletIdsInTx.add(tx.wallet)
            if (tx.transactionType == "transfer" && !tx.targetWallet.isNullOrBlank()) {
                walletIdsInTx.add(tx.targetWallet)
            }
        }
        val orderedWallets = wallets.filter { walletIdsInTx.contains(it.id) }
        val unknownIds = walletIdsInTx.filter { id -> wallets.none { it.id == id } }
        val sectionIds = orderedWallets.map { it.id } + unknownIds

        sectionIds.forEachIndexed { idx, wId ->
            val walletObj = walletMap[wId]
            val wTitle = walletObj?.name ?: "Dompet Lainnya"
            val wTxs = sorted.filter {
                it.wallet == wId || (it.transactionType == "transfer" && it.targetWallet == wId)
            }
            if (wTxs.isEmpty()) return@forEachIndexed

            var wIn = 0.0
            var wOut = 0.0
            val rows = wTxs.map { tx ->
                val defaultDesc = when (tx.transactionType) {
                    "income" -> "Pendapatan"
                    "expense" -> "Pengeluaran"
                    else -> "Transfer"
                }
                val desc = tx.description.ifBlank { defaultDesc }.take(34)
                when {
                    tx.transactionType == "income" -> {
                        wIn += tx.amount
                        WalletMutasiRow(
                            date = tx.date,
                            description = desc,
                            categoryLabel = (tx.category?.let { catMap[it]?.name } ?: "-").take(18),
                            signedAmountText = "+${formatIdr(tx.amount)}",
                            amountColor = prussianColor
                        )
                    }
                    tx.transactionType == "expense" -> {
                        wOut += tx.amount
                        WalletMutasiRow(
                            date = tx.date,
                            description = desc,
                            categoryLabel = (tx.category?.let { catMap[it]?.name } ?: "-").take(18),
                            signedAmountText = "-${formatIdr(tx.amount)}",
                            amountColor = vermilionColor
                        )
                    }
                    tx.wallet == wId -> {
                        wOut += tx.amount
                        val toName = walletMap[tx.targetWallet]?.name ?: "-"
                        WalletMutasiRow(
                            date = tx.date,
                            description = desc,
                            categoryLabel = "Transfer -> ${toName.take(10)}",
                            signedAmountText = "-${formatIdr(tx.amount)}",
                            amountColor = ochreColor
                        )
                    }
                    else -> {
                        wIn += tx.amount
                        val fromName = walletMap[tx.wallet]?.name ?: "-"
                        WalletMutasiRow(
                            date = tx.date,
                            description = desc,
                            categoryLabel = "Dari ${fromName.take(14)}",
                            signedAmountText = "+${formatIdr(tx.amount)}",
                            amountColor = prussianColor
                        )
                    }
                }
            }

            // Ensure section header + table header + at least 1 row fit on current page
            nextPageIfNeeded(90f)

            // Wallet Section Header Box
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 32f, sectionBgPaint)
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            canvas.drawText("${idx + 1}. $wTitle", MARGIN + 8f, y + 13f, sectionPaint)
            val saldoTxt = walletObj?.let { "Saldo Akhir: ${formatIdr(it.currentBalance)}" } ?: ""
            if (saldoTxt.isNotBlank()) {
                val rightSec = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText(saldoTxt, PAGE_WIDTH - MARGIN - 8f, y + 13f, rightSec)
            }
            canvas.drawText(
                "Masuk: ${formatIdr(wIn)}   |   Keluar: ${formatIdr(wOut)}   |   Mutasi: ${rows.size}",
                MARGIN + 8f,
                y + 26f,
                subPaint
            )
            y += 38f

            y = drawTableHeader(canvas, y)

            for (row in rows) {
                if (y > PAGE_HEIGHT - MARGIN - 18f) {
                    doc.finishPage(page)
                    pageNum += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = MARGIN + 14f
                    canvas.drawText("${idx + 1}. $wTitle (lanjutan)", MARGIN, y, sectionPaint)
                    y += 10f
                    y = drawTableHeader(canvas, y)
                }

                canvas.drawText(row.date, MARGIN + 6f, y, monoPaint)
                canvas.drawText(row.description, MARGIN + 82f, y, rowPaint)
                canvas.drawText(row.categoryLabel, MARGIN + 305f, y, rowPaint)

                val amtPaint = Paint(monoPaint).apply {
                    color = row.amountColor
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(row.signedAmountText, PAGE_WIDTH - MARGIN - 6f, y, amtPaint)

                y += 7f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, sepPaint)
                y += 15f
            }

            y += 14f
        }

        doc.finishPage(page)
        return doc
    }

    fun writePdfToStream(
        out: OutputStream,
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        categories: List<CategoryEntity>,
        walletFilterName: String,
        startDate: String,
        endDate: String
    ) {
        val doc = buildPdfDocument(transactions, wallets, categories, walletFilterName, startDate, endDate)
        try {
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }
}
