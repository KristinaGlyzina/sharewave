package com.example.sharewave

import com.example.sharewave.db.DatabaseProvider
import com.example.sharewave.repo.*
import com.example.sharewave.service.UserService

fun main() {
    val jdbc = System.getenv("SHAREWAVE_JDBC_URL") ?: "jdbc:postgresql://localhost:5432/sharewave"
    val user = System.getenv("SHAREWARE_USER") ?: "sharewave"
    val pass = System.getenv("SHAREWARE_PASS") ?: "sharewave"

    val db = DatabaseProvider(jdbc, user, pass)
    db.migrate()

    val users = ExposedUserRepository()
    val userService = UserService(db, users)

    val created = userService.register("Demo", "demo@example.com")
    println("Created user: $created")
}
