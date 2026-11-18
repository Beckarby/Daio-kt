package com.beckarby.daio

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform