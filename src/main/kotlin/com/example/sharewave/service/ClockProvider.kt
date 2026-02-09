package com.example.sharewave.service

import java.time.Clock

fun interface ClockProvider {
    fun clock(): Clock
}
