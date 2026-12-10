package com.sameer.bookai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sameer.bookai.auth.AuthNavigation
import com.sameer.bookai.ui.theme.BookAITheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BookAITheme {
                AuthNavigation()
            }
        }
    }
}