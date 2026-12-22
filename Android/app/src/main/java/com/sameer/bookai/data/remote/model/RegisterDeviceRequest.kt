package com.sameer.bookai.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class RegisterDeviceRequest(
    val fcmToken: String
)