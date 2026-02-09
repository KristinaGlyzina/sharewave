package com.example.sharewave.service

import com.example.sharewave.db.DatabaseProvider
import com.example.sharewave.domain.*
import com.example.sharewave.errors.*
import com.example.sharewave.repo.*
import org.postgresql.util.PSQLException
import java.time.LocalDateTime

enum class BookingFilter { ALL, CURRENT, PAST, FUTURE, WAITING, REJECTED, APPROVED, CANCELED }

class UserService(
    private val databaseProvider: DatabaseProvider,
    private val userRepository: UserRepository
) {
    fun register(userName: String, userEmail: String): User = databaseProvider.transact {
        if (userName.isBlank()) throw ValidationException("Name must not be blank")
        if (userEmail.isBlank()) throw ValidationException("Email must not be blank")
        userRepository.create(
            userName.trim(),
            userEmail.trim()
        )
    }

    fun update(userId: Long, userName: String?, userEmail: String?): User = databaseProvider.transact {
        if (!userRepository.exists(userId)) throw NotFoundException("User $userId not found")
        val normalizedName = userName?.trim()?.takeIf { it.isNotBlank() }
        val normalizedEmail = userEmail?.trim()?.takeIf { it.isNotBlank() }
        userRepository.update(userId, normalizedName, normalizedEmail)
    }

    fun get(userId: Long): User = databaseProvider.transact {
        userRepository.get(userId) ?: throw NotFoundException("User $userId not found")
    }

    fun delete(userId: Long): Unit = databaseProvider.transact {
        if (!userRepository.exists(userId)) throw NotFoundException("User $userId not found")
        userRepository.delete(userId)
    }
}

class ItemService(
    private val db: DatabaseProvider,
    private val users: UserRepository,
    private val items: ItemRepository,
    private val requests: ItemRequestRepository?
) {
    fun add(ownerId: Long, name: String, description: String, available: Boolean, requestId: Long? = null): Item =
        db.transact {
            ensureUser(ownerId)
            if (name.isBlank()) throw ValidationException("Item name must not be blank")
            if (description.isBlank()) throw ValidationException("Item description must not be blank")
            if (requestId != null && requests != null) requests.get(requestId)
            items.create(ownerId, name.trim(), description.trim(), available, requestId)
        }

    fun update(ownerId: Long, itemId: Long, name: String?, description: String?, available: Boolean?): Item =
        db.transact {
            ensureUser(ownerId)
            val item = items.get(itemId) ?: throw NotFoundException("Item $itemId not found")
            if (item.ownerId != ownerId) throw ForbiddenException("Only owner can update item")

            val updatedName = name?.trim()?.takeIf { it.isNotBlank() }
            val updatedDescription = description?.trim()?.takeIf { it.isNotBlank() }

            try {
                items.update(itemId, ownerId, updatedName, updatedDescription, available)
            } catch (ex: NoSuchElementException) {
                throw NotFoundException(ex.message ?: "Not found")
            }
        }

    fun get(itemId: Long): Item = db.transact { items.get(itemId) ?: throw NotFoundException("Item $itemId not found") }

    fun listOwnerItems(ownerId: Long): List<Item> = db.transact {
        ensureUser(ownerId)
        items.listByOwner(ownerId)
    }

    fun search(text: String): List<Item> = db.transact { items.searchAvailableByText(text) }

    private fun ensureUser(userId: Long) {
        if (!users.exists(userId)) throw NotFoundException("User $userId not found")
    }
}

class BookingService(
    private val db: DatabaseProvider,
    private val users: UserRepository,
    private val items: ItemRepository,
    private val bookings: BookingRepository,
    private val clockProvider: ClockProvider
) {
    private fun now(): LocalDateTime = LocalDateTime.now(clockProvider.clock())

    fun create(bookerId: Long, itemId: Long, start: LocalDateTime, end: LocalDateTime): Booking = db.transact {
        ensureUser(bookerId)
        val lockedItem = items.lockByIdForUpdate(itemId) ?: throw NotFoundException("Item $itemId not found")
        if (!lockedItem.available) throw ValidationException("Item $itemId is not available")
        if (lockedItem.ownerId == bookerId) throw ForbiddenException("You cannot book your own item")
        if (!start.isBefore(end)) throw ValidationException("Start must be before end")
        if (end.isBefore(now())) throw ValidationException("Booking end is in the past")
        bookings.create(itemId, bookerId, start, end)
    }

    fun approveOrReject(ownerId: Long, bookingId: Long, approved: Boolean): Booking = db.transact {
        ensureUser(ownerId)
        val booking = bookings.get(bookingId) ?: throw NotFoundException("Booking $bookingId not found")
        val item = items.get(booking.itemId) ?: throw NotFoundException("Item ${booking.itemId} not found")
        if (item.ownerId != ownerId) throw ForbiddenException("Only owner can approve/reject booking")
        if (booking.status != BookingStatus.WAITING) throw ValidationException("Only WAITING booking can be changed")

        val newStatus = if (approved) BookingStatus.APPROVED else BookingStatus.REJECTED
        try {
            bookings.updateStatus(bookingId, newStatus)
        } catch (ex: Exception) {
            val cause = ex.cause
            if (cause is PSQLException) throw ConflictException("Booking cannot be approved due to overlap with another approved booking")
            throw ex
        }
    }

    fun cancel(bookerId: Long, bookingId: Long): Booking = db.transact {
        ensureUser(bookerId)
        val booking = bookings.get(bookingId) ?: throw NotFoundException("Booking $bookingId not found")
        if (booking.bookerId != bookerId) throw ForbiddenException("Only booker can cancel booking")
        if (booking.status == BookingStatus.CANCELED) return@transact booking
        bookings.updateStatus(bookingId, BookingStatus.CANCELED)
    }

    fun listByBooker(bookerId: Long, filter: BookingFilter = BookingFilter.ALL): List<Booking> = db.transact {
        ensureUser(bookerId)
        applyFilter(bookings.listByBooker(bookerId), filter)
    }

    fun listByOwner(ownerId: Long, filter: BookingFilter = BookingFilter.ALL): List<Booking> = db.transact {
        ensureUser(ownerId)
        val itemIds = items.listByOwner(ownerId).map { it.id }.toSet()
        applyFilter(bookings.listByOwnerItems(itemIds), filter)
    }

    private fun applyFilter(all: List<Booking>, filter: BookingFilter): List<Booking> {
        val now = now()
        return when (filter) {
            BookingFilter.ALL -> all
            BookingFilter.CURRENT -> all.filter { it.start.isBefore(now) && it.end.isAfter(now) }
            BookingFilter.PAST -> all.filter { it.end.isBefore(now) }
            BookingFilter.FUTURE -> all.filter { it.start.isAfter(now) }
            BookingFilter.WAITING -> all.filter { it.status == BookingStatus.WAITING }
            BookingFilter.REJECTED -> all.filter { it.status == BookingStatus.REJECTED }
            BookingFilter.APPROVED -> all.filter { it.status == BookingStatus.APPROVED }
            BookingFilter.CANCELED -> all.filter { it.status == BookingStatus.CANCELED }
        }
    }

    private fun ensureUser(userId: Long) {
        if (!users.exists(userId)) throw NotFoundException("User $userId not found")
    }
}

class CommentService(
    private val db: DatabaseProvider,
    private val users: UserRepository,
    private val items: ItemRepository,
    private val bookings: BookingRepository,
    private val comments: CommentRepository,
    private val clockProvider: ClockProvider
) {
    private fun now(): LocalDateTime = LocalDateTime.now(clockProvider.clock())

    fun addComment(authorId: Long, itemId: Long, text: String): Comment = db.transact {
        ensureUser(authorId)
        items.get(itemId) ?: throw NotFoundException("Item $itemId not found")
        if (text.isBlank()) throw ValidationException("Comment text must not be blank")
        val pastApproved = bookings.listByItem(itemId).any { booking ->
            booking.bookerId == authorId &&
                    booking.status == BookingStatus.APPROVED &&
                    booking.end.isBefore(now())
        }
        if (!pastApproved) throw ValidationException("Comment allowed only after completed approved booking")
        comments.create(itemId, authorId, text.trim(), now())
    }

    fun listByItem(itemId: Long): List<Comment> = db.transact { comments.listByItem(itemId) }

    private fun ensureUser(userId: Long) {
        if (!users.exists(userId)) throw NotFoundException("User $userId not found")
    }
}

class ItemRequestService(
    private val db: DatabaseProvider,
    private val users: UserRepository,
    private val requests: ItemRequestRepository,
    private val clockProvider: ClockProvider
) {
    private fun now(): LocalDateTime = LocalDateTime.now(clockProvider.clock())

    fun create(requestorId: Long, description: String): ItemRequest = db.transact {
        ensureUser(requestorId)
        if (description.isBlank()) throw ValidationException("Request description must not be blank")
        requests.create(requestorId, description.trim(), now())
    }

    fun listOwn(requestorId: Long, from: Int = 0, size: Int = 10): List<ItemRequest> = db.transact {
        ensureUser(requestorId)
        requests.listByRequestor(requestorId, from, size)
    }

    fun listOthers(requestorId: Long, from: Int, size: Int): List<ItemRequest> = db.transact {
        ensureUser(requestorId)
        requests.listOthers(requestorId, from, size)
    }

    fun listByRequestor(requestorId: Long): List<ItemRequest> = db.transact {
        ensureUser(requestorId)
        requests.listByRequestor(requestorId, 0, Int.MAX_VALUE)
    }

    private fun ensureUser(userId: Long) {
        if (!users.exists(userId)) throw NotFoundException("User $userId not found")
    }
}
