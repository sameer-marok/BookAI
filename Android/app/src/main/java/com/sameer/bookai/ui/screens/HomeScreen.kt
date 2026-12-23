package com.sameer.bookai.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameer.bookai.auth.AuthViewModel
import com.sameer.bookai.books.BookUiState
import com.sameer.bookai.books.BookViewModel
import com.sameer.bookai.data.remote.model.Book
import com.sameer.bookai.ui.theme.BookAITheme
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import com.sameer.bookai.notifications.NotificationViewModel
import com.sameer.bookai.ui.components.BookListItem
import com.sameer.bookai.ui.modifiers.verticalFadingEdge


@Composable
fun HomeScreen(
    bookViewModel: BookViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    notificationViewModel: NotificationViewModel = viewModel(),
    onSignOutClicked: () -> Unit,
    onBookClicked: (Book) -> Unit
) {
    val uiState by bookViewModel.uiState.collectAsStateWithLifecycle()

    // Register device for push notifications
    LaunchedEffect(Unit) {
        notificationViewModel.registerDevice()
    }

    HomeContent(
        uiState,
        bookViewModel::uploadBook,
        bookViewModel::clearError,
        bookViewModel::loadBooks,
        authViewModel::signOut,
        onSignOutClicked,
        onBookClicked
    )
}

@Composable
fun HomeContent(
    uiState: BookUiState,
    uploadBook: (
        context: Context,
        uri: Uri,
        title: String
    ) -> Unit,
    clearError: () -> Unit,
    loadBooks: () -> Unit,
    signOut: () -> Unit,
    onSignOutClicked: () -> Unit,
    onBookClicked: (Book) -> Unit
) {
    val context = LocalContext.current
    // State for the new book title
    var bookTitle by rememberSaveable { mutableStateOf("") }
    var showTitleDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // State for the selected PDF URI
    var selectedPdfUri by rememberSaveable {
        mutableStateOf<Uri?>(null)
    }
    // Launcher for the PDF picker
    val pdfPicker = rememberLauncherForActivityResult(
        // Use OpenDocument to allow the user to pick a PDF file
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfUri = uri

            val fileName = getFileName(context, uri)
                ?: "Untitled Book"

            bookTitle = fileName.substringBeforeLast(
                ".",
                fileName
            )

            showTitleDialog = true
        }
    }

    val listState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top
    ) {
        // Reset the dialog and selected PDF URI when upload is successful
        LaunchedEffect(uiState.uploadSuccess) {
            if (uiState.uploadSuccess) {
                showTitleDialog = false
                selectedPdfUri = null
                bookTitle = ""
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.padding(10.dp).size(28.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = "BookAI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Your personal reading space",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                TextButton(
                    onClick = {
                        signOut()
                        onSignOutClicked()
                    }
                ) {
                    Text(
                        text = "Sign out",
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        if (uiState.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your library",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${uiState.books.size} ${if (uiState.books.size == 1) "book" else "books"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = { loadBooks() },
                enabled = !uiState.isLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh books",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        uiState.errorMessage?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (showTitleDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!uiState.isLoading) {
                        showTitleDialog = false
                        selectedPdfUri = null
                        bookTitle = ""
                    }
                },
                title = {
                    Text("Choose a title for your book")
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = bookTitle,
                            onValueChange = { bookTitle = it },
                            label = { Text("Book title") },
                            singleLine = true
                        )

                        uiState.errorMessage?.let { message ->
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val uri = selectedPdfUri

                            if (uri != null && bookTitle.isNotBlank() && !uiState.isLoading) {
                                uploadBook(context, uri, bookTitle.trim())
                            }
                        },
                        enabled = bookTitle.isNotBlank() &&
                            selectedPdfUri != null &&
                            !uiState.isLoading
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uploading...")
                        } else {
                            Text("Upload")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            if (!uiState.isLoading) {
                                showTitleDialog = false
                                selectedPdfUri = null
                                bookTitle = ""
                            }
                        },
                        enabled = !uiState.isLoading
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalFadingEdge(
                    fadeTop = listState.canScrollBackward,
                    fadeBottom = listState.canScrollForward
                ),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.books.isEmpty() && !uiState.isLoading) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Your library is empty",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Upload your first book to start chatting with it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.books,
                    key = { it.id }
                ) { book ->
                    BookListItem(
                        book = book,
                        onClick = { onBookClicked(book) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                clearError()
                pdfPicker.launch(arrayOf("application/pdf"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            enabled = !uiState.isLoading
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text("Upload a book")
        }

    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    BookAITheme {
        HomeContent(
            BookUiState(
                books = listOf(
                    Book(id = "1", title = "The Art of Reading"),
                    Book(id = "2", title = "A Journey Through Ideas"),
                    Book(id = "3", title = "Notes on Discovery")
                )
            ),
            uploadBook = { _, _, _ -> },
            clearError = {},
            loadBooks = {},
            signOut = {},
            onSignOutClicked = {},
            onBookClicked = {}
        )
    }
}

private fun getFileName(
    context: Context,
    uri: Uri
): String? {
    val cursor = context.contentResolver.query(
        uri,
        null,
        null,
        null,
        null
    )

    return cursor?.use {
        if (it.moveToFirst()) {
            val nameIndex = it.getColumnIndex(
                OpenableColumns.DISPLAY_NAME
            )

            if (nameIndex != -1) {
                it.getString(nameIndex)
            } else {
                null
            }
        } else {
            null
        }
    }
}
