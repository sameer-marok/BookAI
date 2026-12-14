package com.sameer.bookai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.sameer.bookai.books.BookDetailsUiState
import com.sameer.bookai.books.BookDetailsViewModel
import com.sameer.bookai.ui.theme.BookAITheme

@Composable
fun BookDetailsScreen(
    bookId: String,
    navController: NavController,
    onBackClicked: () -> Unit,
    onStartChatting: () -> Unit,
    viewModel: BookDetailsViewModel = viewModel()
) {
    val bookTitle = navController.previousBackStackEntry
        ?.savedStateHandle
        ?.get<String>("bookTitle") ?: "Book Details"

    val uiState by viewModel.uiState.collectAsState()

    // Fetch indexing status when the selected book changes
    LaunchedEffect(bookId) {
        viewModel.loadBookIndexingStatus(bookId)
    }

    BookDetailsContent(
        bookTitle = bookTitle,
        bookId = bookId,
        uiState = uiState,
        onBackClicked = onBackClicked,
        onStartChatting = onStartChatting,
        retryIndexing = viewModel::retryIndexing
    )
}

@Composable
fun BookDetailsContent(
    bookTitle: String,
    bookId: String,
    uiState: BookDetailsUiState,
    onBackClicked: () -> Unit,
    onStartChatting: () -> Unit,
    retryIndexing: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TextButton(onClick = onBackClicked) {
            Text("Back")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = bookTitle,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.isLoading) {
            CircularProgressIndicator()
        }

        uiState.errorMessage?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error
            )
        }

        uiState.indexingStatus?.let { status ->
            Text(
                text = "Indexing status: $status",
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (status) {
                "failed" -> {
                    Button(
                        onClick = {
                            retryIndexing(bookId)
                        },
                        enabled = !uiState.isLoading
                    ) {
                        Text("Retry Indexing")
                    }
                }

                "completed" -> {
                    Button(onClick = onStartChatting) {
                        Text("Start Chatting")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BookDetailsScreenPreview() {
    BookAITheme {
        BookDetailsContent(
            bookTitle = "The Art of Reading",
            bookId = "1",
            uiState = BookDetailsUiState(indexingStatus = "completed"),
            onBackClicked = {},
            onStartChatting = {},
            retryIndexing = {}
        )
    }
}