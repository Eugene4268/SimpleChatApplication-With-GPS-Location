package com.example.chatapplication

data class ChatMessage(
    val id: String = "",
    val message: String = "",
    val senderId: String = "",
    val timestamp: Long = 0
)