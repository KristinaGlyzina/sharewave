package com.example.sharewave.service

import BaseDatabaseTest
import com.example.sharewave.errors.ValidationException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class UserServiceTest : BaseDatabaseTest() {

    @Test
    fun `register user successfully`() {
        val user = userService.register("Test User", "test@example.com")

        assertTrue(user.id > 0)
        assertEquals("Test User", user.name)
        assertEquals("test@example.com", user.email)
    }

    @Test
    fun `cannot register with empty name`() {
        assertThrows<ValidationException> {
            userService.register("", "email@example.com")
        }
    }

    @Test
    fun `cannot register with empty email`() {
        assertThrows<ValidationException> {
            userService.register("Name", "")
        }
    }
}
