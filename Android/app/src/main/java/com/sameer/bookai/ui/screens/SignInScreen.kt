package com.sameer.bookai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameer.bookai.auth.AuthUiState
import com.sameer.bookai.auth.AuthViewModel
import com.sameer.bookai.ui.theme.BookAIBackground
import com.sameer.bookai.ui.theme.BookAINavy
import com.sameer.bookai.ui.theme.BookAIPrimary
import com.sameer.bookai.ui.theme.BookAISecondary
import com.sameer.bookai.ui.theme.BookAITheme

@Composable
fun SignInScreen(
    viewModel: AuthViewModel = viewModel(),
    onSignUpClicked: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // we are using LaunchedEffect to observe changes in the isLoggedIn state.
    // When it becomes true, we call onLoginSuccess to navigate to the home screen.
    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) {
            onLoginSuccess()
        }
    }

    SignInContent(
        uiState = uiState,
        onSignIn = viewModel::signIn,
        onClearError = { viewModel.setValidationError("") },
        onSignUpClicked = onSignUpClicked
    )
}

@Composable
fun SignInContent(
    uiState: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onClearError: () -> Unit,
    onSignUpClicked: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BookAIBackground)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(120.dp))

        // Branding
        Text(
            text = "📖",
            fontSize = 48.sp
        )

        Text(
            text = "BookAI",
            fontSize = 39.sp,
            fontWeight = FontWeight.Bold,
            color = BookAINavy
        )

        Text(
            text = "Discover. Track. Grow.",
            fontSize = 16.sp,
            color = BookAISecondary
        )

        Spacer(modifier = Modifier.height(65.dp))

        // Title
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Sign In",
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                color = BookAINavy
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Welcome back! Sign in to continue your reading journey.",
                fontSize = 16.sp,
                color = BookAISecondary
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Email
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Email")
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Password
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                if (uiState.errorMessage != null) {
                    onClearError()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Password")
            },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(18.dp)
        )

        // Conditional text field that shows login errors
        uiState.errorMessage?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = error,
                color = Color.Red,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Forgot password
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "Forgot password?",
                color = BookAIPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Sign in button
        Button(
            onClick = {
                onSignIn(email, password)
            },
            enabled = !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(19.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BookAIPrimary
            )
        ) {
            Text(
                text = if (uiState.isLoading) "Signing In..." else "Sign In",
                fontSize = 17.sp
            )
        }

        Spacer(modifier = Modifier.height(25.dp))

        // Divider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f))

            Text(
                text = "OR",
                modifier = Modifier.padding(horizontal = 14.dp),
                color = BookAISecondary,
                fontSize = 13.sp
            )

            HorizontalDivider(modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Sign up
        Row {
            Text(
                text = "Don't have an account? ",
                color = BookAISecondary,
                fontSize = 15.sp
            )

            Text(
                text = "Sign Up",
                color = BookAIPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.clickable {
                    onSignUpClicked()
                }
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SignInPreview() {
    BookAITheme {
        SignInContent(
            uiState = AuthUiState(),
            onSignIn = { _, _ -> },
            onClearError = {},
            onSignUpClicked = {}
        )
    }
}
