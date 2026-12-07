package com.example.utils

import android.content.Context
import android.graphics.Color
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
import com.example.data.local.BillWithItems
import com.example.data.model.ShopSettingsEntity
import java.io.FileOutputStream
import java.io.OutputStream

object InvoicePrinter {

    fun buildInvoicePdfDocument(
        billWithItems: BillWithItems,
        settings: ShopSettingsEntity
    ): PdfDocument {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 110, 79)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 31, 26)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(45, 60, 55)
            textSize = 10.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 110)
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(200, 220, 212)
            strokeWidth = 1f
        }

        var y = 48f
        val left = 40f
        val right = 555f

        canvas.drawText(settings.shopName.uppercase(), left, y, titlePaint)
        y += 18f
        canvas.drawText(settings.address, left, y, bodyPaint)
        y += 15f
        canvas.drawText("Phone: ${settings.phone}  |  DL No: ${settings.drugLicenseNo}  |  GSTIN: ${settings.gstin}", left, y, mutedPaint)
        y += 14f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 22f

        val bill = billWithItems.bill
        canvas.drawText("TAX INVOICE / CASH MEMO", left, y, boldPaint)
        canvas.drawText("Invoice #: ${bill.billNumber}", 360f, y, boldPaint)
        y += 16f
        canvas.drawText("Customer: ${bill.customerName} ${if (bill.customerPhone.isNotBlank()) "(${bill.customerPhone})" else ""}", left, y, bodyPaint)
        canvas.drawText("Date: ${Formatters.formatDateTime(bill.billedAtMillis)}", 360f, y, bodyPaint)
        y += 15f
        canvas.drawText("Payment: ${bill.paymentMode}  |  Billed By: ${bill.staffName}", left, y, mutedPaint)
        y += 14f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 18f

        // Table Header
        canvas.drawText("Medicine", left, y, boldPaint)
        canvas.drawText("Batch", 250f, y, boldPaint)
        canvas.drawText("Qty", 340f, y, boldPaint)
        canvas.drawText("Rate", 400f, y, boldPaint)
        canvas.drawText("Amount", 480f, y, boldPaint)
        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f

        for (item in billWithItems.items) {
            if (y > 740f) break
            val name = if (item.medicineName.length > 30) item.medicineName.take(29) + "…" else item.medicineName
            canvas.drawText(name, left, y, bodyPaint)
            canvas.drawText(item.batchNumber, 250f, y, bodyPaint)
            canvas.drawText(item.quantity.toString(), 345f, y, bodyPaint)
            canvas.drawText(Formatters.formatInr(item.unitPrice), 400f, y, bodyPaint)
            canvas.drawText(Formatters.formatInr(item.lineTotal), 480f, y, bodyPaint)
            y += 18f
        }

        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 20f

        canvas.drawText("Subtotal:", 380f, y, bodyPaint)
        canvas.drawText(Formatters.formatInr(bill.subtotal), 480f, y, bodyPaint)
        y += 16f
        canvas.drawText("Discount (${bill.discountPercent}%):", 380f, y, bodyPaint)
        canvas.drawText("-${Formatters.formatInr(bill.discountAmount)}", 480f, y, bodyPaint)
        y += 18f
        canvas.drawText("NET PAYABLE:", 380f, y, boldPaint)
        canvas.drawText(Formatters.formatInr(bill.netTotal), 480f, y, titlePaint.apply { textSize = 14f })
        y += 32f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 18f
        canvas.drawText("Thank you for visiting ${settings.shopName}. Get well soon!", left, y, mutedPaint)
        y += 14f
        canvas.drawText("Note: Prescription medicines are dispensed strictly against valid medical prescriptions.", left, y, mutedPaint)

        pdf.finishPage(page)
        return pdf
    }

    fun writeInvoicePdfToStream(
        outputStream: OutputStream,
        billWithItems: BillWithItems,
        settings: ShopSettingsEntity
    ) {
        val pdf = buildInvoicePdfDocument(billWithItems, settings)
        try {
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    fun printInvoice(
        context: Context,
        billWithItems: BillWithItems,
        settings: ShopSettingsEntity
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Invoice_${billWithItems.bill.billNumber}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writeInvoicePdfToStream(out, billWithItems, settings)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
