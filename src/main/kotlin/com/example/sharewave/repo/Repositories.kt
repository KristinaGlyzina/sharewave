package com.example.sharewave.repo

import com.example.sharewave.domain.*
import java.time.LocalDateTime

interface UserRepository {
    fun create(name: String, email: String): User
    fun update(id: Long, name: String?, email: String?): User
    fun get(id: Long): User?
    fun delete(id: Long)
    fun exists(id: Long): Boolean
}

interface ItemRepository {
    fun create(ownerId: Long, name: String, description: String, available: Boolean, requestId: Long? = null): Item
    fun update(id: Long, ownerId: Long, name: String?, description: String?, available: Boolean?): Item
    fun get(id: Long): Item?
    fun listByOwner(ownerId: Long): List<Item>
    fun searchAvailableByText(text: String): List<Item>
    fun lockByIdForUpdate(id: Long): Item?
}

interface BookingRepository {
    fun create(itemId: Long, bookerId: Long, start: LocalDateTime, end: LocalDateTime): Booking
    fun updateStatus(bookingId: Long, status: BookingStatus): Booking
    fun get(id: Long): Booking?
    fun listByBooker(bookerId: Long): List<Booking>
    fun listByOwnerItems(itemIds: Set<Long>): List<Booking>
    fun listByItem(itemId: Long): List<Booking>
}

interface CommentRepository {
    fun create(itemId: Long, authorId: Long, text: String, created: LocalDateTime): Comment
    fun listByItem(itemId: Long): List<Comment>
}

interface ItemRequestRepository {
    fun create(requestorId: Long, description: String, created: LocalDateTime): ItemRequest
    fun get(id: Long): ItemRequest?
    fun listOthers(requestorId: Long, from: Int, size: Int): List<ItemRequest>
    fun countOthers(requestorId: Long): Long
    fun listByRequestor(requestorId: Long, from: Int, size: Int): List<ItemRequest>
    fun countByRequestor(requestorId: Long): Long
}
