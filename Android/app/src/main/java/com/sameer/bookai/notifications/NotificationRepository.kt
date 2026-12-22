package com.sameer.bookai.notifications

import com.google.firebase.auth.FirebaseAuth
import com.sameer.bookai.data.remote.RetrofitInstance
import com.sameer.bookai.data.remote.model.RegisterDeviceRequest
import kotlinx.coroutines.tasks.await

class NotificationRepository {

    suspend fun registerDevice(fcmToken: String) {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        val idToken = user.getIdToken(false).await().token ?: return

        RetrofitInstance.api.registerDevice(
            token = "Bearer $idToken",
            request = RegisterDeviceRequest(fcmToken)
        )
    }
}