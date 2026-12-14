package com.sameer.bookai.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.sameer.bookai.data.remote.RetrofitInstance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class BookDetailsUiState(
    val indexingStatus: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class BookDetailsViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow(BookDetailsUiState())
    val uiState: StateFlow<BookDetailsUiState> = _uiState

    fun loadBookIndexingStatus(bookId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val user = auth.currentUser
                    ?: throw Exception("User is not authenticated")

                val token = user.getIdToken(false).await().token
                    ?: throw Exception("Failed to get Firebase ID token")

                val response = RetrofitInstance.api.getBookIndexingStatus(
                    token = "Bearer $token",
                    bookId = bookId
                )

                _uiState.value = _uiState.value.copy(
                    indexingStatus = response.indexingStatus,
                    isLoading = false
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load indexing status"
                )
            }
        }
    }

    fun retryIndexing(bookId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val user = auth.currentUser
                    ?: throw Exception("User is not authenticated")

                val token = user.getIdToken(false).await().token
                    ?: throw Exception("Failed to get Firebase ID token")

                val response = RetrofitInstance.api.requestBookIndexing(
                    token = "Bearer $token",
                    bookId = bookId
                )

                _uiState.value = _uiState.value.copy(
                    indexingStatus = response.indexingStatus,
                    isLoading = false
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to retry indexing"
                )
            }
        }
    }
}