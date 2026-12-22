package com.sameer.bookai.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class NotificationViewModel : ViewModel() {

    private val repository = NotificationRepository()

    fun registerDevice() {
        viewModelScope.launch {
            try {
                val fcmToken = FirebaseMessaging.getInstance().token.await()
                repository.registerDevice(fcmToken)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}