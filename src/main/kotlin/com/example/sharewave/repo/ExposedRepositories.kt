package com.example.sharewave.repo

import com.example.sharewave.db.*
import com.example.sharewave.domain.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDateTime

private fun ResultRow.toUser() = User(
    id = this[UsersTable.id].value,
    name = this[UsersTable.name],
    email = this[UsersTable.email]
)

private fun ResultRow.toItem() = Item(
    id = this[ItemsTable.id].value,
    ownerId = this[ItemsTable.ownerId],
    name = this[ItemsTable.name],
    description = this[ItemsTable.description],
    available = this[ItemsTable.available],
    requestId = this[ItemsTable.requestId]
)

private fun ResultRow.toBooking() = Booking(
    id = this[BookingsTable.id].value,
    itemId = this[BookingsTable.itemId],
    bookerId = this[BookingsTable.bookerId],
    start = this[BookingsTable.start],
    end = this[BookingsTable.end],
    status = BookingStatus.valueOf(this[BookingsTable.status])
)

private fun ResultRow.toComment() = Comment(
    id = this[CommentsTable.id].value,
    itemId = this[CommentsTable.itemId],
    authorId = this[CommentsTable.authorId],
    text = this[CommentsTable.text],
    created = this[CommentsTable.created]
)

fun ResultRow.toRequest() = ItemRequest(
    id = this[ItemRequestsTable.id].value,
    requestorId = this[ItemRequestsTable.requestorId],
    description = this[ItemRequestsTable.description],
    created = this[ItemRequestsTable.created]
)

class ExposedUserRepository : UserRepository {
    override fun create(name: String, email: String): User {
        val id = UsersTable.insertAndGetId {
            it[UsersTable.name] = name
            it[UsersTable.email] = email
        }.value
        return UsersTable.selectAll().where { UsersTable.id eq id }.single().toUser()
    }

    override fun update(id: Long, name: String?, email: String?): User {
        UsersTable.update({ UsersTable.id eq id }) {
            if (name != null) it[UsersTable.name] = name
            if (email != null) it[UsersTable.email] = email
        }
        return get(id) ?: throw NoSuchElementException("User $id not found")
    }

    override fun get(id: Long): User? =
        UsersTable.selectAll().where { UsersTable.id eq id }.limit(1).singleOrNull()?.toUser()

    override fun delete(id: Long) {
        UsersTable.deleteWhere { UsersTable.id eq id }
    }

    override fun exists(id: Long): Boolean =
        UsersTable.selectAll().where { UsersTable.id eq id }.limit(1).any()
}

class ExposedItemRepository : ItemRepository {
    override fun create(ownerId: Long, name: String, description: String, available: Boolean, requestId: Long?): Item {
        val id = ItemsTable.insertAndGetId {
            it[ItemsTable.ownerId] = ownerId
            it[ItemsTable.name] = name
            it[ItemsTable.description] = description
            it[ItemsTable.available] = available
            it[ItemsTable.requestId] = requestId
        }.value
        return get(id) ?: throw NoSuchElementException("Item $id not found")
    }

    override fun update(id: Long, ownerId: Long, name: String?, description: String?, available: Boolean?): Item {
        val updated = ItemsTable.update({ (ItemsTable.id eq id) and (ItemsTable.ownerId eq ownerId) }) {
            if (name != null) it[ItemsTable.name] = name
            if (description != null) it[ItemsTable.description] = description
            if (available != null) it[ItemsTable.available] = available
        }
        if (updated == 0) throw NoSuchElementException("Item $id not found or not owner")
        return get(id) ?: throw NoSuchElementException("Item $id not found")
    }

    override fun get(id: Long): Item? =
        ItemsTable.selectAll().where { ItemsTable.id eq id }.limit(1).singleOrNull()?.toItem()

    override fun listByOwner(ownerId: Long): List<Item> =
        ItemsTable.selectAll().where { ItemsTable.ownerId eq ownerId }.orderBy(ItemsTable.id).map { it.toItem() }

    override fun searchAvailableByText(text: String): List<Item> {
        val q = text.trim()
        if (q.isEmpty()) return emptyList()
        val like = "%${q.lowercase()}%"
        return ItemsTable.selectAll().where {
            ItemsTable.available eq true and
                    ((ItemsTable.name.lowerCase() like like) or (ItemsTable.description.lowerCase() like like))
        }.orderBy(ItemsTable.id).map { it.toItem() }
    }

    override fun lockByIdForUpdate(id: Long): Item? {
        return ItemsTable
            .selectAll().where { ItemsTable.id eq id }
            .forUpdate()
            .limit(1)
            .singleOrNull()
            ?.toItem()
    }
}

class ExposedBookingRepository : BookingRepository {
    override fun create(itemId: Long, bookerId: Long, start: LocalDateTime, end: LocalDateTime): Booking {
        val id = BookingsTable.insertAndGetId {
            it[BookingsTable.itemId] = itemId
            it[BookingsTable.bookerId] = bookerId
            it[BookingsTable.start] = start
            it[BookingsTable.end] = end
            it[BookingsTable.status] = BookingStatus.WAITING.name
        }.value
        return get(id) ?: throw NoSuchElementException("Booking $id not found")
    }

    override fun updateStatus(bookingId: Long, status: BookingStatus): Booking {
        val updated = BookingsTable.update({ BookingsTable.id eq bookingId }) {
            it[BookingsTable.status] = status.name
        }
        if (updated == 0) throw NoSuchElementException("Booking $bookingId not found")
        return get(bookingId) ?: throw NoSuchElementException("Booking $bookingId not found")
    }

    override fun get(id: Long): Booking? =
        BookingsTable.selectAll().where { BookingsTable.id eq id }.limit(1).singleOrNull()?.toBooking()

    override fun listByBooker(bookerId: Long): List<Booking> =
        BookingsTable.selectAll().where { BookingsTable.bookerId eq bookerId }
            .orderBy(BookingsTable.start, SortOrder.DESC)
            .map { it.toBooking() }

    override fun listByOwnerItems(itemIds: Set<Long>): List<Booking> {
        if (itemIds.isEmpty()) return emptyList()
        return BookingsTable.selectAll().where { BookingsTable.itemId inList itemIds.toList() }
            .orderBy(BookingsTable.start, SortOrder.DESC)
            .map { it.toBooking() }
    }

    override fun listByItem(itemId: Long): List<Booking> =
        BookingsTable.selectAll().where { BookingsTable.itemId eq itemId }
            .orderBy(BookingsTable.start, SortOrder.ASC)
            .map { it.toBooking() }
}

class ExposedCommentRepository : CommentRepository {
    override fun create(itemId: Long, authorId: Long, text: String, created: LocalDateTime): Comment {
        val id = CommentsTable.insertAndGetId {
            it[CommentsTable.itemId] = itemId
            it[CommentsTable.authorId] = authorId
            it[CommentsTable.text] = text
            it[CommentsTable.created] = created
        }.value
        return CommentsTable.selectAll().where { CommentsTable.id eq id }.single().toComment()
    }

    override fun listByItem(itemId: Long): List<Comment> =
        CommentsTable.selectAll().where { CommentsTable.itemId eq itemId }
            .orderBy(CommentsTable.created, SortOrder.ASC)
            .map { it.toComment() }
}

class ExposedItemRequestRepository : ItemRequestRepository {
    override fun create(requestorId: Long, description: String, created: LocalDateTime): ItemRequest {
        val id = ItemRequestsTable.insertAndGetId {
            it[ItemRequestsTable.requestorId] = requestorId
            it[ItemRequestsTable.description] = description
            it[ItemRequestsTable.created] = created
        }.value
        return ItemRequestsTable.selectAll().where { ItemRequestsTable.id eq id }.single().toRequest()
    }

    override fun get(id: Long): ItemRequest? =
        ItemRequestsTable.selectAll().where { ItemRequestsTable.id eq id }.limit(1).singleOrNull()?.toRequest()

    override fun listOthers(requestorId: Long, from: Int, size: Int): List<ItemRequest> {
        if (from < 0 || size <= 0) return emptyList()
        return ItemRequestsTable.selectAll().where { ItemRequestsTable.requestorId neq requestorId }
            .orderBy(ItemRequestsTable.created, SortOrder.DESC)
            .limit(size, offset = from.toLong())
            .map { it.toRequest() }
    }

    override fun countOthers(requestorId: Long): Long {
        return ItemRequestsTable
            .selectAll()
            .where { ItemRequestsTable.requestorId neq requestorId }
            .count()
    }

    override fun listByRequestor(requestorId: Long, from: Int, size: Int): List<ItemRequest> {
        if (from < 0 || size <= 0) return emptyList()
        return ItemRequestsTable.selectAll()
            .where { ItemRequestsTable.requestorId eq requestorId }
            .orderBy(ItemRequestsTable.created, SortOrder.DESC)
            .limit(size, offset = from.toLong())
            .map { it.toRequest() }
    }

    override fun countByRequestor(requestorId: Long): Long {
        return ItemRequestsTable
            .selectAll()
            .where { ItemRequestsTable.requestorId eq requestorId }
            .count()
    }
}