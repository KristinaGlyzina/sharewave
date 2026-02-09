package com.example.sharewave.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.transactions.transaction
import javax.sql.DataSource

class DatabaseProvider(
    jdbcUrl: String,
    username: String,
    password: String
) {
    val dataSource: DataSource = HikariDataSource(HikariConfig().apply {
        this.jdbcUrl = jdbcUrl
        this.username = username
        this.password = password
        maximumPoolSize = 10
        isAutoCommit = true
        transactionIsolation = "TRANSACTION_READ_COMMITTED"
    })

    val db: Database = Database.connect(dataSource)

    fun migrate() {
        Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .load()
            .migrate()
    }

    fun <T> transact(block: Transaction.() -> T): T = transaction(db) { block() }
}
