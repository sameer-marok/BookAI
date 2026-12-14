package com.sameer.bookai.data.remote.model

data class ChatMessage(
    val content: String, // message text
    val isUser: Boolean // message came from the user or AI
)
