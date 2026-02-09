package com.example.sharewave.service

import BaseDatabaseTest
import com.example.sharewave.errors.ValidationException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDateTime

class CommentServiceTest : BaseDatabaseTest() {
    @Test
    fun `cannot add comment without booking`() {
        val owner = userService.register("Owner", "owner@example.com")
        val booker = userService.register("Booker", "booker@example.com")
        val item = itemService.add(owner.id, "Drill", "Powerful drill", true)

        assertThrows<ValidationException> {
            commentService.addComment(booker.id, item.id, "Looks good")
        }
    }

    @Test
    fun `cannot add comment for future booking`() {
        val owner = userService.register("Owner", "owner@example.com")
        val booker = userService.register("Booker", "booker@example.com")
        val item = itemService.add(owner.id, "Drill", "Powerful drill", true)
        val booking = bookingService.create(
            bookerId = booker.id,
            itemId = item.id,
            start = LocalDateTime.of(2026, 2, 9, 10, 0),
            end = LocalDateTime.of(2026, 2, 9, 12, 0)
        )

        bookingService.approveOrReject(owner.id, booking.id, true)
        assertThrows<ValidationException> {
            commentService.addComment(booker.id, item.id, "Looking forward")
        }
    }

    @Test
    fun `cannot add comment for unapproved booking`() {
        val owner = userService.register("Owner", "owner@example.com")
        val booker = userService.register("Booker", "booker@example.com")
        val item = itemService.add(owner.id, "Drill", "Powerful drill", true)

        bookingService.create(
            bookerId = booker.id,
            itemId = item.id,
            start = LocalDateTime.of(2026, 2, 9, 10, 0),
            end = LocalDateTime.of(2026, 2, 9, 12, 0)
        )

        assertThrows<ValidationException> {
            commentService.addComment(booker.id, item.id, "Waiting for approval")
        }
    }
}
