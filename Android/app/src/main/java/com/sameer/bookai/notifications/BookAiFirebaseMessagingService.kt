package com.sameer.bookai.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BookAiFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        // register new token with backend whenever it changes
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationRepository().registerDevice(token)
            } catch (e: Exception) {
                Log.e("FCM", "Failed to register refreshed token", e)
            }
        }
    }
}