package com.example.wearg7.ui
object PairingCode {
    fun isEditable(value: String): Boolean = value.length <= 4 && value.all { it in '0'..'9' }
    fun isValid(value: String): Boolean = value.length == 4 && isEditable(value)
}
