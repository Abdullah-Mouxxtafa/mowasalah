package com.mowasalah.app.data

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.mowasalah.app.domain.QrCodec

fun qrBitmap(contents: String, size: Int = 640): Bitmap {
    val matrix = QRCodeWriter().encode(contents, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
        }
    }
    return bitmap
}

fun seatQrBitmap(vehicleId: String, seatNumber: Int, size: Int = 640): Bitmap =
    qrBitmap(QrCodec.encode(vehicleId, seatNumber), size)
