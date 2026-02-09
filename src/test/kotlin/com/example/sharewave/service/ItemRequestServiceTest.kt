package com.example.sharewave.service

import BaseDatabaseTest
import com.example.sharewave.errors.ValidationException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ItemRequestServiceTest : BaseDatabaseTest() {
    @Test
    fun `create item request successfully`() {
        val requestor = userService.register("Requestor", "requestor@example.com")
        val request = itemRequestService.create(
            requestorId = requestor.id,
            description = "Need a drill"
        )

        assertEquals(requestor.id, request.requestorId)
        assertEquals("Need a drill", request.description)
        assertTrue(request.id > 0)
    }

    @Test
    fun `cannot create request with empty description`() {
        val requestor = userService.register("Requestor", "requestor@example.com")

        assertThrows<ValidationException> {
            itemRequestService.create(requestor.id, "")
        }
    }

    @Test
    fun `list own returns user requests`() {
        val user = userService.register("User", "user@example.com")

        itemRequestService.create(user.id, "Need a drill")
        itemRequestService.create(user.id, "Need a hammer")

        val requests = itemRequestService.listOwn(user.id)

        assertEquals(2, requests.size)

        val descriptions = requests.map { it.description }.toSet()
        assertTrue(descriptions.contains("Need a drill"))
        assertTrue(descriptions.contains("Need a hammer"))
    }
}