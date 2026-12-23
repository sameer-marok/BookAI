package com.sameer.bookai.notifications

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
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

    suspend fun unregisterDevice() {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        val idToken = user.getIdToken(false).await().token ?: return
        val fcmToken = FirebaseMessaging.getInstance().token.await()

        RetrofitInstance.api.unregisterDevice(
            token = "Bearer $idToken",
            request = RegisterDeviceRequest(fcmToken)
        )
    }
}