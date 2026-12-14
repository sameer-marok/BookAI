package com.sameer.bookai.auth

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.sameer.bookai.ui.screens.BookDetailsScreen
import com.sameer.bookai.ui.screens.ChatScreen
import com.sameer.bookai.ui.screens.HomeScreen
import com.sameer.bookai.ui.screens.SignInScreen
import com.sameer.bookai.ui.screens.SignUpScreen
import com.sameer.bookai.ui.screens.SplashScreen

@Composable
fun AuthNavigation() {

    val navController = rememberNavController()
    val auth = FirebaseAuth.getInstance()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        //Splash screen
        composable("splash") {
            SplashScreen(
                onSessionChecked = { isLoggedIn ->
                    if (isLoggedIn) {
                        navController.navigate("home") {
                            popUpTo("splash") {
                                inclusive = true
                            }
                        }
                    } else {
                        navController.navigate("sign_in") {
                            popUpTo("splash") {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }

        // Sign in screen
        composable("sign_in") {
            SignInScreen(
                onSignUpClicked = {
                    navController.navigate("sign_up")
                },
                onLoginSuccess = {
                    navController.navigate("home") {
                        // removing login screen from backstack
                        popUpTo("sign_in") {
                            inclusive = true
                        }
                    }
                }
            )
        }
        // Sign Up screen
        composable("sign_up") {
            SignUpScreen(
                onSignInClick = {
                    navController.popBackStack()
                },
                onSignUpSuccess = {
                    navController.navigate("home") {
                        // removing everything up to login screen from backstack
                        // so both login and sign up screens are removed from backstack
                        popUpTo("sign_in") {
                            inclusive = true
                        }
                    }
                }
            )
        }
        // Home screen
        composable("home") {
            HomeScreen(
                onSignOutClicked = {
                    navController.navigate("sign_in") {
                        popUpTo("home") {
                            inclusive = true
                        }
                    }
                },
                onBookClicked = { book ->
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.set("bookTitle", book.title)

                    navController.navigate("book_details/${book.id}")
                }
            )
        }
        // Book Details screen
        composable(
            route = "book_details/{bookId}",
            // We need to tell Navigation what type of argument it represents
            arguments = listOf(
                navArgument("bookId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            // retrieve arguments
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""

            // Getting title from previous screen
            val bookTitle = navController.previousBackStackEntry
                ?.savedStateHandle
                ?.get<String>("bookTitle") ?: "Untitled Book"

            BookDetailsScreen(
                bookId = bookId,
                bookTitle = bookTitle,
                onBackClicked = {
                    navController.popBackStack()
                },
                onStartChatting = {
                    // Sending title in current backStack entry
                    navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.set("bookTitle", bookTitle)

                    navController.navigate("chat/$bookId")
                }
            )
        }

        // Chat screen
        composable(
            route = "chat/{bookId}",
            arguments = listOf(
                navArgument("bookId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId") ?: ""

            // Getting title from previous screen
            val bookTitle = navController.previousBackStackEntry
                ?.savedStateHandle
                ?.get<String>("bookTitle") ?: "Untitled Book"

            ChatScreen(
                bookId = bookId,
                bookTitle = bookTitle,
                onBackClicked = { navController.popBackStack() }
            )
        }
    }
}
