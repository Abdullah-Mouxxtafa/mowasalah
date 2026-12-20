package com.mowasalah.app

import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.QrCodec
import com.mowasalah.app.domain.SeatState
import com.mowasalah.app.domain.SeatStatus
import com.mowasalah.app.domain.statsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RideRulesTest {
    @Test
    fun qrRoundTripUsesSeatNotPassenger() {
        val raw = QrCodec.encode("bus-1", 5)
        assertEquals("bus-1" to 5, QrCodec.decode(raw))
    }

    @Test
    fun qrRejectsForeignAndOutOfRangeCodes() {
        assertNull(QrCodec.decode("hello"))
        assertNull(QrCodec.decode("mowasalah:v1:bus-1:0"))
        assertNull(QrCodec.decode("mowasalah:v1:bus-1:15"))
        assertNull(QrCodec.decode("mowasalah:v1::5"))
    }

    @Test
    fun fourteenSeatsCanBeReusedAfterTheyReturnToAvailable() {
        val riding = Microbus.seatNumbers.map { number ->
            SeatState(
                number = number,
                status = if (number == 5) SeatStatus.OCCUPIED else SeatStatus.AVAILABLE,
                sessionId = if (number == 5) "a" else null,
                passengerId = if (number == 5) "passenger-a" else null,
                passengerName = if (number == 5) "أ" else null,
                updatedAt = 1L,
            )
        }
        val afterExit = riding.map { seat ->
            if (seat.number == 5) {
                seat.copy(status = SeatStatus.AVAILABLE, sessionId = null, passengerId = null, passengerName = null)
            } else {
                seat
            }
        }
        val nextRider = afterExit.map { seat ->
            if (seat.number == 5) {
                seat.copy(status = SeatStatus.PENDING_PAYMENT, sessionId = "b", passengerId = "passenger-b")
            } else {
                seat
            }
        }
        assertEquals(14, Microbus.SEAT_COUNT)
        assertEquals(listOf(1, 2), Microbus.frontSeats)
        assertEquals(4, Microbus.rearRows.size)
        assertEquals(listOf(3), Microbus.rearRows.map { it.size }.distinct())
        assertEquals((3..14).toList(), Microbus.rearRows.flatten())
        assertEquals(SeatStatus.AVAILABLE, afterExit.first { it.number == 5 }.status)
        assertEquals(1, statsOf(nextRider).unpaid)
        assertEquals(13, statsOf(nextRider).available)
        assertEquals(0, statsOf(nextRider).paid)
        assertEquals(14, statsOf(nextRider).total)
    }
}
