package com.wafflestudio.snutt2.data.mapper

fun parseHexColor(hex: String): Int {
    val stripped = if (hex.startsWith("#")) hex.substring(1) else hex
    return when (stripped.length) {
        6 -> (0xFF000000.toInt() or stripped.toLong(16).toInt())
        8 -> stripped.toLong(16).toInt()
        else -> throw IllegalArgumentException("Invalid hex color: $hex")
    }
}
