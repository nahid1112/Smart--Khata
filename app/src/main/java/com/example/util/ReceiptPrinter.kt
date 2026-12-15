package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.Shop
import com.example.model.Voucher
import com.example.model.VoucherLineItem
import java.io.FileOutputStream
import java.io.IOException

object ReceiptPrinter {

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun printVoucherReceipt(context: Context, shop: Shop, voucher: Voucher) {
        val activity = context.findActivity()
        if (activity == null) {
            Toast.makeText(context, "প্রিন্ট সেবা চালু করা যায়নি", Toast.LENGTH_SHORT).show()
            return
        }

        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "এই ডিভাইসে প্রিন্টার সাপোর্ট নেই", Toast.LENGTH_SHORT).show()
            return
        }

        val jobName = "${shop.shopName} - মেমো ${BanglaFormat.toBanglaDigits(voucher.voucherNo)}"
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .build()

        runCatching {
            printManager.print(
                jobName,
                VoucherPrintDocumentAdapter(activity, shop, voucher),
                attributes
            )
        }.onFailure {
            Toast.makeText(
                context,
                "প্রিন্ট ডায়ালগ খোলা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private class VoucherPrintDocumentAdapter(
        private val context: Context,
        private val shop: Shop,
        private val voucher: Voucher
    ) : PrintDocumentAdapter() {

        private var pdfDocument: PrintedPdfDocument? = null
        private var currentAttributes: PrintAttributes? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            pdfDocument?.close()
            pdfDocument = PrintedPdfDocument(context, newAttributes)
            currentAttributes = newAttributes

            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }

            val pageCount = computePageCount(newAttributes)
            val info = PrintDocumentInfo.Builder("memo_${voucher.voucherNo}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()

            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val doc = pdfDocument
            val attrs = currentAttributes
            if (doc == null || attrs == null) {
                callback.onWriteFailed("PDF ডকুমেন্ট তৈরি করা যায়নি")
                return
            }

            val result = runCatching {
                renderDocument(doc, attrs, pages, cancellationSignal)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    doc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }

            result.onFailure { e ->
                if (e is IOException) {
                    callback.onWriteFailed(e.message ?: "ফাইলে লেখা যায়নি")
                } else {
                    callback.onWriteFailed(e.message ?: "রসিদ প্রিন্টে ত্রুটি হয়েছে")
                }
            }
        }

        override fun onFinish() {
            pdfDocument?.close()
            pdfDocument = null
        }

        private fun computePageCount(attributes: PrintAttributes): Int {
            val pageHeight = ((attributes.mediaSize?.heightMils ?: 11690) * 72f / 1000f)
            val usableHeight = (pageHeight - 72f).coerceAtLeast(300f)
            val itemsCount = voucher.items.size.coerceAtLeast(1)
            val estimatedHeight = 320f + itemsCount * 28f
            return ((estimatedHeight / usableHeight).toInt() + 1).coerceAtLeast(1)
        }

        private fun renderDocument(
            doc: PrintedPdfDocument,
            attributes: PrintAttributes,
            requestedPages: Array<out PageRange>,
            cancellationSignal: CancellationSignal?
        ) {
            val regularTypeface = runCatching {
                ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
            }.getOrNull() ?: Typeface.DEFAULT

            val boldTypeface = runCatching {
                ResourcesCompat.getFont(context, R.font.hind_siliguri)
            }.getOrNull() ?: Typeface.DEFAULT_BOLD

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(boldTypeface, Typeface.BOLD)
                textSize = 18f
                color = Color.BLACK
            }
            val subTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                textSize = 10f
                color = Color.DKGRAY
            }
            val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(boldTypeface, Typeface.BOLD)
                textSize = 11f
                color = Color.BLACK
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                textSize = 10f
                color = Color.BLACK
            }
            val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(boldTypeface, Typeface.BOLD)
                textSize = 10.5f
                color = Color.BLACK
            }
            val totalBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(boldTypeface, Typeface.BOLD)
                textSize = 12.5f
                color = Color.BLACK
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                strokeWidth = 0.8f
            }
            val dashedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                strokeWidth = 0.7f
                pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }
            val tableHeaderBgPaint = Paint().apply {
                color = Color.rgb(236, 244, 240)
                style = Paint.Style.FILL
            }
            val summaryBgPaint = Paint().apply {
                color = Color.rgb(245, 247, 246)
                style = Paint.Style.FILL
            }

            val pageWidth = ((attributes.mediaSize?.widthMils ?: 8268) * 72f / 1000f).toInt().coerceAtLeast(360)
            val pageHeight = ((attributes.mediaSize?.heightMils ?: 11690) * 72f / 1000f).toInt().coerceAtLeast(480)
            val margin = 36f
            val contentWidth = pageWidth - margin * 2f

            var pageNumber = 1
            var page = doc.startPage(pageNumber - 1)
            var canvas = page.canvas
            var y = margin

            fun newPageIfNeeded(requiredHeight: Float) {
                if (y + requiredHeight > pageHeight - margin) {
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(pageNumber - 1)
                    canvas = page.canvas
                    y = margin
                }
            }

            // Shop Header
            y += drawStaticText(canvas, shop.shopName, titlePaint, margin, y, contentWidth, Layout.Alignment.ALIGN_CENTER) + 2f
            val shopSub = buildString {
                append(shop.businessTypeEnum().labelBn)
                if (shop.ownerPhone.isNotBlank()) {
                    append("  •  মোবাইল: ${BanglaFormat.toBanglaDigits(shop.ownerPhone)}")
                }
            }
            y += drawStaticText(canvas, shopSub, subTitlePaint, margin, y, contentWidth, Layout.Alignment.ALIGN_CENTER) + 4f
            y += drawStaticText(
                canvas,
                "ডিজিটাল ক্যাশ মেমো ও বাকি রসিদ",
                headerPaint,
                margin,
                y,
                contentWidth,
                Layout.Alignment.ALIGN_CENTER
            ) + 8f

            canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
            y += 10f

            // Memo & Customer Details (2 columns)
            val colLeftW = contentWidth * 0.55f
            val colRightW = contentWidth * 0.45f
            val h1 = drawStaticText(
                canvas,
                "কাস্টমার: ${voucher.customerName} (#${BanglaFormat.toBanglaDigits(voucher.customerCode)})",
                bodyBoldPaint,
                margin,
                y,
                colLeftW,
                Layout.Alignment.ALIGN_NORMAL
            )
            val h2 = drawStaticText(
                canvas,
                "মেমো নং: ${BanglaFormat.toBanglaDigits(voucher.voucherNo)}",
                bodyBoldPaint,
                margin + colLeftW,
                y,
                colRightW,
                Layout.Alignment.ALIGN_OPPOSITE
            )
            y += maxOf(h1, h2) + 3f

            val phoneLine = if (voucher.customerPhone.isNotBlank()) {
                "মোবাইল: ${BanglaFormat.toBanglaDigits(voucher.customerPhone)}"
            } else {
                "ধরন: ${voucher.voucherTypeEnum().labelBn}"
            }
            val h3 = drawStaticText(canvas, phoneLine, bodyPaint, margin, y, colLeftW, Layout.Alignment.ALIGN_NORMAL)
            val h4 = drawStaticText(
                canvas,
                "তারিখ: ${BanglaFormat.formatDateTimeReadable(voucher.dateEpochMs)}",
                bodyPaint,
                margin + colLeftW,
                y,
                colRightW,
                Layout.Alignment.ALIGN_OPPOSITE
            )
            y += maxOf(h3, h4) + 10f

            // Product List Table Columns
            val colSlW = contentWidth * 0.08f
            val colNameW = contentWidth * 0.40f
            val colQtyW = contentWidth * 0.18f
            val colRateW = contentWidth * 0.16f
            val colTotalW = contentWidth * 0.18f

            val xSl = margin
            val xName = xSl + colSlW
            val xQty = xName + colNameW
            val xRate = xQty + colQtyW
            val xTotal = xRate + colRateW

            if (voucher.items.isNotEmpty() || voucher.itemsSummary.isNotBlank()) {
                newPageIfNeeded(30f)
                val headerRowHeight = 22f
                canvas.drawRect(margin, y, margin + contentWidth, y + headerRowHeight, tableHeaderBgPaint)
                canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
                val headerTextY = y + 5f
                drawStaticText(canvas, "ক্র.", headerPaint, xSl + 2f, headerTextY, colSlW - 4f, Layout.Alignment.ALIGN_NORMAL)
                drawStaticText(canvas, "পণ্যের বিবরণ", headerPaint, xName + 2f, headerTextY, colNameW - 4f, Layout.Alignment.ALIGN_NORMAL)
                drawStaticText(canvas, "পরিমাণ", headerPaint, xQty + 2f, headerTextY, colQtyW - 4f, Layout.Alignment.ALIGN_CENTER)
                drawStaticText(canvas, "দর", headerPaint, xRate + 2f, headerTextY, colRateW - 4f, Layout.Alignment.ALIGN_OPPOSITE)
                drawStaticText(canvas, "মোট", headerPaint, xTotal + 2f, headerTextY, colTotalW - 4f, Layout.Alignment.ALIGN_OPPOSITE)
                y += headerRowHeight
                canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
                y += 4f

                if (voucher.items.isNotEmpty()) {
                    voucher.items.forEachIndexed { index, item: VoucherLineItem ->
                        if (cancellationSignal?.isCanceled == true) return
                        val slText = "${BanglaFormat.toBanglaDigits(index + 1)}."
                        val qtyText = "${BanglaFormat.toBanglaDigits(item.qty)} ${item.unit}"
                        val rateText = BanglaFormat.formatTaka(item.unitPrice)
                        val totalText = BanglaFormat.formatTaka(item.lineTotal)

                        val nameLayout = buildStaticLayout(item.productName, bodyPaint, (colNameW - 6f).toInt().coerceAtLeast(40), Layout.Alignment.ALIGN_NORMAL)
                        val rowHeight = maxOf(nameLayout.height.toFloat(), 16f) + 6f
                        newPageIfNeeded(rowHeight + 6f)

                        drawStaticText(canvas, slText, bodyPaint, xSl + 2f, y + 2f, colSlW - 4f, Layout.Alignment.ALIGN_NORMAL)
                        canvas.save()
                        canvas.translate(xName + 2f, y + 2f)
                        nameLayout.draw(canvas)
                        canvas.restore()
                        drawStaticText(canvas, qtyText, bodyPaint, xQty + 2f, y + 2f, colQtyW - 4f, Layout.Alignment.ALIGN_CENTER)
                        drawStaticText(canvas, rateText, bodyPaint, xRate + 2f, y + 2f, colRateW - 4f, Layout.Alignment.ALIGN_OPPOSITE)
                        drawStaticText(canvas, totalText, bodyBoldPaint, xTotal + 2f, y + 2f, colTotalW - 4f, Layout.Alignment.ALIGN_OPPOSITE)

                        y += rowHeight
                        canvas.drawLine(margin, y, margin + contentWidth, y, dashedLinePaint)
                        y += 3f
                    }
                } else {
                    val sumH = drawStaticText(canvas, voucher.itemsSummary, bodyPaint, xName + 2f, y + 2f, contentWidth - colSlW - 4f, Layout.Alignment.ALIGN_NORMAL)
                    y += sumH + 6f
                    canvas.drawLine(margin, y, margin + contentWidth, y, dashedLinePaint)
                    y += 4f
                }
                y += 8f
            }

            // Summary Section
            newPageIfNeeded(135f)
            val summaryBoxTop = y
            val labelW = contentWidth * 0.62f
            val valW = contentWidth * 0.38f

            var sy = y + 8f
            if (voucher.purchaseTotal > 0L) {
                sy += drawSummaryLine(canvas, "আজকের কেনাকাটা", BanglaFormat.formatTaka(voucher.purchaseTotal), bodyPaint, bodyBoldPaint, margin + 8f, sy, labelW - 8f, valW - 8f) + 4f
            }
            if (voucher.previousDue > 0L) {
                sy += drawSummaryLine(canvas, "পূর্বের বকেয়া", BanglaFormat.formatTaka(voucher.previousDue), bodyPaint, bodyBoldPaint, margin + 8f, sy, labelW - 8f, valW - 8f) + 4f
            }
            sy += drawSummaryLine(canvas, "সর্বমোট পাওনা", BanglaFormat.formatTaka(voucher.grandTotal), bodyBoldPaint, bodyBoldPaint, margin + 8f, sy, labelW - 8f, valW - 8f) + 4f
            sy += drawSummaryLine(canvas, "জমা / পরিশোধ", BanglaFormat.formatTaka(voucher.paidAmount), bodyPaint, bodyBoldPaint, margin + 8f, sy, labelW - 8f, valW - 8f) + 6f

            canvas.drawLine(margin + 8f, sy, margin + contentWidth - 8f, sy, linePaint)
            sy += 6f
            sy += drawSummaryLine(canvas, "বর্তমান মোট বকেয়া", BanglaFormat.formatTaka(voucher.newDue), totalBoldPaint, totalBoldPaint, margin + 8f, sy, labelW - 8f, valW - 8f) + 8f

            // Background behind summary (draw border cleanly around box)
            val boxRectBottom = sy
            val borderPaint = Paint(linePaint).apply { style = Paint.Style.STROKE }
            canvas.drawRect(margin, summaryBoxTop, margin + contentWidth, boxRectBottom, borderPaint)
            y = boxRectBottom + 10f

            if (voucher.note.isNotBlank()) {
                newPageIfNeeded(24f)
                y += drawStaticText(canvas, "নোট: ${voucher.note}", subTitlePaint, margin, y, contentWidth, Layout.Alignment.ALIGN_NORMAL) + 6f
            }

            newPageIfNeeded(36f)
            y += 6f
            canvas.drawLine(margin, y, margin + contentWidth, y, dashedLinePaint)
            y += 8f
            y += drawStaticText(
                canvas,
                "প্রস্তুতকারক: ${voucher.createdByName}  •  ধন্যবাদ, আবার আসবেন!",
                subTitlePaint,
                margin,
                y,
                contentWidth,
                Layout.Alignment.ALIGN_CENTER
            )

            doc.finishPage(page)
        }

        private fun drawSummaryLine(
            canvas: android.graphics.Canvas,
            label: String,
            value: String,
            labelPaint: TextPaint,
            valuePaint: TextPaint,
            x: Float,
            y: Float,
            labelW: Float,
            valW: Float
        ): Float {
            val h1 = drawStaticText(canvas, label, labelPaint, x, y, labelW, Layout.Alignment.ALIGN_NORMAL)
            val h2 = drawStaticText(canvas, value, valuePaint, x + labelW, y, valW, Layout.Alignment.ALIGN_OPPOSITE)
            return maxOf(h1, h2)
        }

        private fun buildStaticLayout(
            text: String,
            paint: TextPaint,
            widthPx: Int,
            alignment: Layout.Alignment
        ): StaticLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()

        private fun drawStaticText(
            canvas: android.graphics.Canvas,
            text: String,
            paint: TextPaint,
            x: Float,
            y: Float,
            width: Float,
            alignment: Layout.Alignment
        ): Float {
            val layout = buildStaticLayout(text, paint, width.toInt(), alignment)
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }
    }
}
