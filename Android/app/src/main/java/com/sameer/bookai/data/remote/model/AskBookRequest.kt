package com.sameer.bookai.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class AskBookRequest(
    val question: String,
    val history: List<ChatHistoryMessage> = emptyList()
)