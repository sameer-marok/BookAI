package com.sameer.bookai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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

@Composable
fun HomeScreen(
    bookViewModel: BookViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel(),
    onSignOutClicked: () -> Unit
) {
    val uiState by bookViewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        uiState,
        bookViewModel::uploadBook,
        bookViewModel::clearError,
        bookViewModel::loadBooks,
        authViewModel::signOut,
        onSignOutClicked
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
    onSignOutClicked: () -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BookAIBackground)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (uiState.isLoading) CircularProgressIndicator()

        uiState.errorMessage?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }
        // Reset the dialog and selected PDF URI when upload is successful
        LaunchedEffect(uiState.uploadSuccess) {
            if (uiState.uploadSuccess) {
                showTitleDialog = false
                selectedPdfUri = null
                bookTitle = ""
            }
        }
        // Show the dialog to enter the book title when a PDF is selected
        if (showTitleDialog) {
            AlertDialog(
                onDismissRequest = {
                    // Dismiss the dialog only if not loading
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
                                uploadBook(
                                    context,
                                    uri,
                                    bookTitle.trim()
                                )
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
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f), // Fill remaining space after other UI elements
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            items(uiState.books) { book ->
                Text(
                    text = book.title,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        Button(
            onClick = {
                // Clear any previous error messages before launching the PDF picker
                clearError()
                // Launch the PDF picker when the button is clicked
                pdfPicker.launch(arrayOf("application/pdf"))
            },
            enabled = !uiState.isLoading
        ) {
            Text("Select PDF")
        }

        Button(
            onClick = {
                loadBooks()
            },
            enabled = !uiState.isLoading
        ) {
            Text("Refresh")
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                signOut()
                onSignOutClicked()
            }
        ) {
            Text("Sign Out")
        }

        Spacer(modifier = Modifier.height(30.dp))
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
        ) { }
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
