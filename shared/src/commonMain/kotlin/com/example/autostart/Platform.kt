package com.example.autostart

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
