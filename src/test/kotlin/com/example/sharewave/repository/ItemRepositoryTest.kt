package com.example.sharewave.repository

import BaseDatabaseTest
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ItemRepositoryTest : BaseDatabaseTest() {
    @Test
    fun `search finds items by name`() = transaction {
        val owner = userService.register("Owner", "owner@example.com")

        itemService.add(owner.id, "Electric Drill", "Powerful tool", true)
        itemService.add(owner.id, "Hammer", "Construction tool", true)

        val results = items.searchAvailableByText("drill")

        assertEquals(1, results.size)
        assertEquals("Electric Drill", results[0].name)
    }

    @Test
    fun `search does not return unavailable items`() = transaction {
        val owner = userService.register("Owner", "owner@example.com")

        itemService.add(owner.id, "Drill", "Tool", false)
        itemService.add(owner.id, "Saw", "Tool", true)

        val results = items.searchAvailableByText("drill")

        assertEquals(0, results.size)
    }

    @Test
    fun `listByOwner returns correct items`() = transaction {
        val owner1 = userService.register("Owner1", "owner1@example.com")
        val owner2 = userService.register("Owner2", "owner2@example.com")

        itemService.add(owner1.id, "Item1", "Desc1", true)
        itemService.add(owner1.id, "Item2", "Desc2", true)
        itemService.add(owner2.id, "Item3", "Desc3", true)

        val owner1Items = items.listByOwner(owner1.id)
        assertEquals(2, owner1Items.size)

        val owner2Items = items.listByOwner(owner2.id)
        assertEquals(1, owner2Items.size)
    }
}