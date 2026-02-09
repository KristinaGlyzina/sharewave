package com.example.sharewave.db

import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.javatime.datetime

object UsersTable : LongIdTable("users") {
    val name = varchar("name", 255)
    val email = varchar("email", 255).uniqueIndex()
}

object ItemRequestsTable : LongIdTable("item_requests") {
    val requestorId = long("requestor_id").index()
    val description = text("description")
    val created = datetime("created")
}

object ItemsTable : LongIdTable("items") {
    val ownerId = long("owner_id").index()
    val name = varchar("name", 255)
    val description = text("description")
    val available = bool("available")
    val requestId = long("request_id").nullable().index()
}

object BookingsTable : LongIdTable("bookings") {
    val itemId = long("item_id").index()
    val bookerId = long("booker_id").index()
    val start = datetime("start_at")
    val end = datetime("end_at")
    val status = varchar("status", 32).index()
}

object CommentsTable : LongIdTable("comments") {
    val itemId = long("item_id").index()
    val authorId = long("author_id").index()
    val text = text("text")
    val created = datetime("created")
}
