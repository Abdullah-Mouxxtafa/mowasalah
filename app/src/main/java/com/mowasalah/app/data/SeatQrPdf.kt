package com.mowasalah.app.data

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.mowasalah.app.R
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.Vehicle
import com.mowasalah.app.ui.driver.QrSeat
import java.io.File
import java.io.FileOutputStream

fun seatQrFile(activity: Activity, vehicle: Vehicle): File {
    val dir = File(activity.filesDir, "seat-qr").apply { mkdirs() }
    return File(dir, "${vehicle.id}.pdf")
}

fun writeSeatQrPdf(activity: Activity, vehicle: Vehicle, codes: List<QrSeat>): File {
    val bySeat = codes.associateBy { it.number }
    val file = seatQrFile(activity, vehicle)
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
    val canvas = page.canvas
    val typeface = ResourcesCompat.getFont(activity, R.font.cairo_bold) ?: Typeface.DEFAULT_BOLD
    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 18f
        textAlign = Paint.Align.CENTER
        this.typeface = typeface
    }
    val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        textSize = 12f
        textAlign = Paint.Align.CENTER
        this.typeface = typeface
    }
    val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 13f
        textAlign = Paint.Align.CENTER
        this.typeface = typeface
    }
    canvas.drawColor(Color.WHITE)
    canvas.drawText("مواصلة — رموز مقاعد الميكروباص ${vehicle.code}", pageWidth / 2f, 36f, title)
    canvas.drawText("${vehicle.plate} — ${vehicle.routeLabel}", pageWidth / 2f, 56f, body)
    canvas.drawText("كل رمز ثابت على مقعده ولا يتغير بين الرحلات", pageWidth / 2f, 74f, body)

    val margin = 28f
    val gap = 10f
    val columns = 3
    val cell = (pageWidth - margin * 2 - gap * (columns - 1)) / columns
    val qr = 108f
    var top = 92f
    drawPdfRow(canvas, margin, top, cell, gap, qr, label, listOf(null, bySeat[1], bySeat[2]), driverFirst = true)
    top += qr + 28f
    Microbus.rearRows.forEach { row ->
        drawPdfRow(canvas, margin, top, cell, gap, qr, label, row.map { bySeat[it] }, driverFirst = false)
        top += qr + 28f
    }
    document.finishPage(page)
    FileOutputStream(file).use { document.writeTo(it) }
    document.close()
    return file
}

private fun drawPdfRow(
    canvas: Canvas,
    margin: Float,
    top: Float,
    cell: Float,
    gap: Float,
    qr: Float,
    label: Paint,
    cells: List<QrSeat?>,
    driverFirst: Boolean,
) {
    cells.forEachIndexed { index, seat ->
        val left = margin + index * (cell + gap)
        val cx = left + cell / 2f
        if (driverFirst && index == 0) {
            val box = RectF(cx - qr / 2f, top, cx + qr / 2f, top + qr)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 63, 189)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(box, 12f, 12f, stroke)
            canvas.drawText("السائق", cx, top + qr / 2f + 4f, label)
            return@forEachIndexed
        }
        val bitmap = seat?.bitmap
        if (bitmap != null) {
            val dst = RectF(cx - qr / 2f, top, cx + qr / 2f, top + qr)
            canvas.drawBitmap(bitmap, null, dst, null)
            canvas.drawText(seat.number.toString(), cx, top + qr + 16f, label)
        }
    }
}

fun printSeatQrPdf(activity: Activity, file: File) {
    val manager = activity.getSystemService(PrintManager::class.java) ?: return
    manager.print(
        "mowasalah-${file.nameWithoutExtension}",
        object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback,
                extras: android.os.Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                callback.onLayoutFinished(
                    PrintDocumentInfo.Builder(file.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build(),
                    true,
                )
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: android.os.ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    file.inputStream().use { input ->
                        android.os.ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                } catch (error: Exception) {
                    callback.onWriteFailed(error.message)
                }
            }
        },
        null,
    )
}

fun shareSeatQrPdf(activity: Activity, file: File) {
    val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.files", file)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    activity.startActivity(Intent.createChooser(share, "رموز المقاعد"))
}
