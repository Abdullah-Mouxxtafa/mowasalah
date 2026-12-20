package com.mowasalah.app.domain

object QrCodec {
    private const val PREFIX = "mowasalah:v1:"

    fun encode(vehicleId: String, seatNumber: Int): String = "$PREFIX$vehicleId:$seatNumber"

    fun decode(raw: String): Pair<String, Int>? {
        val text = raw.trim()
        if (!text.startsWith(PREFIX)) return null
        val body = text.removePrefix(PREFIX)
        val split = body.lastIndexOf(':')
        if (split <= 0 || split == body.lastIndex) return null
        val vehicleId = body.substring(0, split)
        val seat = body.substring(split + 1).toIntOrNull() ?: return null
        if (vehicleId.isBlank() || seat !in 1..Microbus.SEAT_COUNT) return null
        return vehicleId to seat
    }
}
