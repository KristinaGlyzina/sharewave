package com.example.sharewave.domain

import java.time.LocalDateTime

data class User(val id: Long, val name: String, val email: String)

data class Item(
    val id: Long,
    val ownerId: Long,
    val name: String,
    val description: String,
    val available: Boolean,
    val requestId: Long? = null
)

enum class BookingStatus { WAITING, APPROVED, REJECTED, CANCELED }

data class Booking(
    val id: Long,
    val itemId: Long,
    val bookerId: Long,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val status: BookingStatus
)

data class Comment(
    val id: Long,
    val itemId: Long,
    val authorId: Long,
    val text: String,
    val created: LocalDateTime
)

data class ItemRequest(
    val id: Long,
    val requestorId: Long,
    val description: String,
    val created: LocalDateTime
)

data class Page<T>(
    val items: List<T>,
    val total: Long,
    val page: Int,
    val size: Int,
    val totalPages: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean
) {
    companion object {
        fun <T> of(
            items: List<T>,
            total: Long,
            page: Int,
            size: Int
        ): Page<T> {
            val totalPages = if (size > 0) Math.ceil(total.toDouble() / size).toInt() else 0
            return Page(
                items = items,
                total = total,
                page = page,
                size = size,
                totalPages = totalPages,
                hasNext = page < totalPages - 1,
                hasPrevious = page > 0
            )
        }
    }
}

data class PageRequest(
    val page: Int = 0,
    val size: Int = 10,
    val sortBy: String? = null,
    val sortDirection: SortDirection = SortDirection.DESC
) {
    @Suppress("UNUSED")
    val offset: Int get() = page * size

    @Suppress("UNUSED")
    fun validate(): PageRequest {
        require(page >= 0) { "Page number must be non-negative" }
        require(size > 0 && size <= 100) { "Page size must be between 1 and 100" }
        return this
    }
}

enum class SortDirection {
    ASC, DESC
}
