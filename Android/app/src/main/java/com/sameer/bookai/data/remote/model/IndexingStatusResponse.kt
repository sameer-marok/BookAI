package com.sameer.bookai.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class IndexingStatusResponse(
    val bookId: String,
    val indexingStatus: String
)
