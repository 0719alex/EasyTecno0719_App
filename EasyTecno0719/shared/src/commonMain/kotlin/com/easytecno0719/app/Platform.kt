package com.easytecno0719.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform