package com.sameer.bookai.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatHistoryMessage(
    val role: String,
    val content: String
)
