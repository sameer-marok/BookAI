package com.sameer.bookai.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameer.bookai.auth.AuthViewModel

@Composable
fun SplashScreen(
    viewModel: AuthViewModel = viewModel(),
    onSessionChecked: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Check session when the SplashScreen is first composed
    LaunchedEffect(Unit) {
        viewModel.checkSession()
    }
    // Observe the isSessionChecked state and call onSessionChecked when it becomes true
    LaunchedEffect(uiState.isSessionChecked) {
        if (uiState.isSessionChecked) {
            onSessionChecked(uiState.isLoggedIn)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}
