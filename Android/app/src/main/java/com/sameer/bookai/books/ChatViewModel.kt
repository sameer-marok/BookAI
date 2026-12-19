package com.sameer.bookai.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.sameer.bookai.data.remote.RetrofitInstance
import com.sameer.bookai.data.remote.model.AskBookRequest
import com.sameer.bookai.data.remote.model.ChatHistoryMessage
import com.sameer.bookai.data.remote.model.ChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false, // whether we are currently fetching response from api
    val errorMessage: String? = null
)

class ChatViewModel: ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState

    fun sendMessage(bookId: String, rawQuestion: String) {
        if (rawQuestion.isBlank() || _uiState.value.isLoading) return
        val question = rawQuestion.trim()

        viewModelScope.launch {

            val currentMessages = _uiState.value.messages

            // Convert previous messages into API conversation history
            val history = currentMessages
                .takeLast(10)
                .map { message ->
                ChatHistoryMessage(
                    role = if (message.isUser) "user" else "assistant",
                    content = message.content
                )
            }

            // Add the user's message immediately
            _uiState.value = _uiState.value.copy(
                messages = _uiState.value.messages + ChatMessage(
                    content = question,
                    isUser = true
                ),
                isLoading = true,
                errorMessage = null
            )

            try {
                val user = auth.currentUser
                    ?: throw Exception("User is not authenticated")

                val token = user.getIdToken(false).await().token
                    ?: throw Exception("Failed to get Firebase ID token")

                val response = RetrofitInstance.api.askBookQuestion(
                    token = "Bearer $token",
                    bookId = bookId,
                    request = AskBookRequest(question, history = history)
                )

                // Add the AI response
                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages + ChatMessage(
                        content = response.answer,
                        isUser = false
                    ),
                    isLoading = false
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to get answer"
                )
            }
        }
    }

}