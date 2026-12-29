package ng.eazylife.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun CustomerAccountScreen(padding: androidx.compose.foundation.layout.PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var createAccount by remember { mutableStateOf(false) }
    var resetMode by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            FirebaseClient.initialize(context.applicationContext)
            user = auth.currentUser
            ready = true
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Account services could not start."
        }
    }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { instance -> user = instance.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Your EazyLife account", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text("An account is optional. You can continue to shop, place requests and track orders without signing in.")
        if (!ready && user == null) {
            CircularProgressIndicator()
        } else if (user != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("You're signed in", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(user?.displayName?.takeIf { it.isNotBlank() } ?: "EazyLife customer")
                    Text(user?.email.orEmpty())
                    Text(if (user?.isEmailVerified == true) "Email verified" else "Email not yet verified")
                    if (user?.isEmailVerified != true) {
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    error = null
                                    try {
                                        auth.currentUser?.sendEmailVerification()?.await()
                                        message = "Verification email sent. Check your inbox, then return here."
                                    } catch (e: Exception) {
                                        error = e.localizedMessage ?: "Could not send verification email."
                                    } finally { busy = false }
                                }
                            },
                            enabled = !busy
                        ) { Text("Send verification email") }
                        TextButton(onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    auth.currentUser?.reload()?.await()
                                    user = auth.currentUser
                                    message = "Account status refreshed."
                                } catch (e: Exception) {
                                    error = e.localizedMessage ?: "Could not refresh account."
                                } finally { busy = false }
                            }
                        }, enabled = !busy) { Text("I've verified my email") }
                    }
                    Button(onClick = { auth.signOut(); message = "You have signed out." }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign out")
                    }
                }
            }
        } else {
            Text(if (resetMode) "Reset your password" else if (createAccount) "Create your account" else "Sign in")
            if (createAccount && !resetMode) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Full name") }, singleLine = true
                )
            }
            OutlinedTextField(
                value = email, onValueChange = { email = it.trim() }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Email address") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            if (!resetMode) {
                OutlinedTextField(
                    value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation()
                )
            }
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        message = null
                        try {
                            if (email.isBlank() || !email.contains("@")) {
                                error = "Enter a valid email address."
                            } else if (resetMode) {
                                auth.sendPasswordResetEmail(email).await()
                                message = "Password reset instructions have been sent to $email."
                                resetMode = false
                            } else if (password.length < 6) {
                                error = "Use a password with at least 6 characters."
                            } else if (createAccount) {
                                if (name.isBlank()) {
                                    error = "Enter your name to create an account."
                                } else {
                                    val result = auth.createUserWithEmailAndPassword(email, password).await()
                                    result.user?.updateProfile(
                                        UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
                                    )?.await()
                                    result.user?.sendEmailVerification()?.await()
                                    user = auth.currentUser
                                    message = "Account created. A verification email has been sent."
                                }
                            } else {
                                auth.signInWithEmailAndPassword(email, password).await()
                                user = auth.currentUser
                                message = "Welcome back."
                            }
                        } catch (e: Exception) {
                            error = when {
                                e.message?.contains("already in use", true) == true -> "This email already has an account. Sign in instead."
                                e.message?.contains("no user record", true) == true -> "No account was found for this email."
                                e.message?.contains("password is invalid", true) == true -> "The password is incorrect."
                                else -> e.localizedMessage ?: "The account request could not be completed."
                            }
                        } finally { busy = false }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) CircularProgressIndicator() else Text(if (resetMode) "Send reset link" else if (createAccount) "Create account" else "Sign in")
            }
            if (!resetMode) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { createAccount = !createAccount; error = null }) {
                        Text(if (createAccount) "Already have an account? Sign in" else "Create account")
                    }
                    if (!createAccount) TextButton(onClick = { resetMode = true; error = null }) { Text("Forgot password?") }
                }
            } else {
                TextButton(onClick = { resetMode = false; error = null }) { Text("Back to sign in") }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.height(8.dp))
        Text(
            "Your account uses Firebase Authentication. Guest checkout and existing tracking codes remain available independently of sign-in.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
