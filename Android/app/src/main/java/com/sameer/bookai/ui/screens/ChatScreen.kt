
package com.sameer.bookai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameer.bookai.books.ChatUiState
import com.sameer.bookai.books.ChatViewModel
import com.sameer.bookai.data.remote.model.ChatMessage
import com.sameer.bookai.ui.theme.BookAIBackground
import com.sameer.bookai.ui.theme.BookAITheme

@Composable
fun ChatScreen(
    bookId: String,
    bookTitle: String,
    onBackClicked: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ChatContent(
        bookTitle = bookTitle,
        uiState = uiState,
        onBackClicked = onBackClicked,
        onSendMessage = { question -> viewModel.sendMessage(bookId, question) }
    )
}

@Composable
fun ChatContent(
    bookTitle: String,
    uiState: ChatUiState,
    onBackClicked: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    var question by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Scroll to bottom when new messages are added or when loading state changes
    LaunchedEffect(uiState.messages.size, uiState.isLoading) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BookAIBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = bookTitle,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )

            TextButton(onClick = onBackClicked) {
                Text("Back")
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(uiState.messages) { _, message ->
                ChatMessageItem(message)
            }

            if (uiState.isLoading) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Error message
        uiState.errorMessage?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Message input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask about this book...") },
                enabled = !uiState.isLoading,
                maxLines = 4
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    onSendMessage(question)
                    question = ""
                },
                enabled = question.isNotBlank() && !uiState.isLoading
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
private fun ChatMessageItem(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Surface(
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.content,
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(12.dp)
            )
        }
    }

}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ChatScreenPreview() {
    BookAITheme {
        ChatContent(
            bookTitle = "The Art of Reading",
            uiState = ChatUiState(
                messages = listOf(
                    ChatMessage(content = "What is this book about?", isUser = true),
                    ChatMessage(content = "It explores the joys of reading.", isUser = false)
                )
            ),
            onBackClicked = {},
            onSendMessage = {}
        )
    }
}
