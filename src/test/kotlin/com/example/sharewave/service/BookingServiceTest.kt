package com.example.sharewave.service

import BaseDatabaseTest
import com.example.sharewave.domain.BookingStatus
import com.example.sharewave.errors.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDateTime

class BookingServiceTest : BaseDatabaseTest() {

    @Test
    fun `create booking successfully`() {
        val owner = userService.register("Owner", "owner@example.com")
        val booker = userService.register("Booker", "booker@example.com")
        val item = itemService.add(owner.id, "Drill", "Powerful drill", true)

        val booking = bookingService.create(
            bookerId = booker.id,
            itemId = item.id,
            start = LocalDateTime.of(2026, 2, 10, 10, 0),
            end = LocalDateTime.of(2026, 2, 10, 12, 0)
        )

        assertEquals(item.id, booking.itemId)
        assertEquals(booker.id, booking.bookerId)
        assertEquals(BookingStatus.WAITING, booking.status)
    }

    @Test
    fun `cannot book past dates`() {
        val owner = userService.register("Owner", "owner@example.com")
        val booker = userService.register("Booker", "booker@example.com")
        val item = itemService.add(owner.id, "Drill", "Powerful drill", true)

        assertThrows<ValidationException> {
            bookingService.create(
                bookerId = booker.id,
                itemId = item.id,
                start = LocalDateTime.of(2020, 1, 1, 10, 0),
                end = LocalDateTime.of(2020, 1, 1, 12, 0)
            )
        }
    }

    @Test
    fun `cannot book invalid time range`() {
        val owner = userService.register("Owner", "owner@example.com")
        val booker = userService.register("Booker", "booker@example.com")
        val item = itemService.add(owner.id, "Drill", "Powerful drill", true)

        assertThrows<ValidationException> {
            bookingService.create(
                bookerId = booker.id,
                itemId = item.id,
                start = LocalDateTime.of(2026, 2, 10, 12, 0),
                end = LocalDateTime.of(2026, 2, 10, 10, 0)
            )
        }
    }
}