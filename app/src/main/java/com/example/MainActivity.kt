package com.example

import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.AuthManager
import com.example.data.cloud.CloudExpenseRepository
import com.example.data.cloud.SignInCancelledException
import com.example.data.cloud.authStateFlow
import com.example.data.local.AppDatabase
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ExpenseTrackerViewModel
import com.example.ui.viewmodel.ExpenseTrackerViewModelFactory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

/**
 * Main entry point of the Expense and Income Tracker Android Application.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()

    val auth = remember { Firebase.auth }
    val firestore = remember(appContext) {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }
    val localDb = remember(appContext) { AppDatabase.getDatabase(appContext) }

    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            isSigningIn = isSigningIn,
            errorMessage = authError,
            onGoogleSignInClick = {
                if (isSigningIn) return@AuthScreen
                val hostContext = activity ?: context
                isSigningIn = true
                authError = null
                scope.launch {
                    val result = AuthManager.signInWithGoogle(hostContext, auth)
                    isSigningIn = false
                    result.onFailure { error ->
                        if (error !is SignInCancelledException) {
                            authError = error.localizedMessage ?: "Google Sign-In failed."
                        }
                    }
                }
            }
        )
    } else {
        key(user.uid) {
            val repository = remember(user.uid, firestore, auth, localDb) {
                CloudExpenseRepository(
                    db = firestore,
                    auth = auth,
                    localDb = localDb
                )
            }
            val viewModel: ExpenseTrackerViewModel = viewModel(
                key = user.uid,
                factory = ExpenseTrackerViewModelFactory(
                    userId = user.uid,
                    accountDisplayName = user.displayName.orEmpty(),
                    accountEmail = user.email.orEmpty(),
                    repository = repository
                )
            )
            MainScreen(
                viewModel = viewModel,
                onSignOut = {
                    scope.launch {
                        authError = null
                        AuthManager.signOut(appContext, auth)
                    }
                }
            )
        }
    }
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
