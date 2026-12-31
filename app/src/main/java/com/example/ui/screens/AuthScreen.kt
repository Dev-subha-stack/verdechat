package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.VirtualBoxDetector
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.data.sendPasswordReset
import com.example.data.signInWithEmail
import com.example.data.signUpWithEmail
import com.example.ui.components.VerdeLegalDocs
import com.example.ui.components.VerdeLegalDocumentDialog
import com.example.ui.theme.LocalVerdeColors

import java.security.SecureRandom

private enum class AuthTab {
    SIGN_IN, SIGN_UP
}

private fun generateSecureTestPassword(length: Int = 14): String {
    val charset = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    val random = SecureRandom()
    return buildString(length) {
        repeat(length) {
            append(charset[random.nextInt(charset.length)])
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val verde = LocalVerdeColors.current

    var activeTab by remember { mutableStateOf(AuthTab.SIGN_IN) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var isSubmittingEmail by remember { mutableStateOf(false) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var isSendingReset by remember { mutableStateOf(false) }
    var showTestAccountDialog by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<String?>(null) }

    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val isBusy = isCheckingAutoSignIn || isSubmittingEmail || isGoogleSigningIn || isSendingReset

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope,
        )
    }

    val submitEmailAuth: () -> Unit = {
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        val trimmedEmail = email.trim()
        val trimmedName = displayName.trim()

        when {
            activeTab == AuthTab.SIGN_UP && trimmedName.length < 2 -> {
                errorMessage = "Please enter your name (at least 2 characters)."
            }
            trimmedEmail.isEmpty() -> {
                errorMessage = "Please enter your email address."
            }
            !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                errorMessage = "Please enter a valid email address."
            }
            password.isEmpty() -> {
                errorMessage = "Please enter your password."
            }
            activeTab == AuthTab.SIGN_UP && password.length < 6 -> {
                errorMessage = "Password must be at least 6 characters."
            }
            activeTab == AuthTab.SIGN_UP && password != confirmPassword -> {
                errorMessage = "Passwords do not match."
            }
            activeTab == AuthTab.SIGN_IN -> {
                isSubmittingEmail = true
                signInWithEmail(
                    email = trimmedEmail,
                    password = password,
                    scope = scope,
                    onAuthSuccess = {
                        isSubmittingEmail = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isSubmittingEmail = false
                        errorMessage = msg
                    },
                )
            }
            else -> {
                isSubmittingEmail = true
                signUpWithEmail(
                    displayName = trimmedName,
                    email = trimmedEmail,
                    password = password,
                    scope = scope,
                    onAuthSuccess = {
                        isSubmittingEmail = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isSubmittingEmail = false
                        errorMessage = msg
                    },
                )
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_hero),
                    contentDescription = "VerdeChat messaging illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(28.dp)),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(id = R.string.sign_in_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(id = R.string.sign_in_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = verde.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Inline Sign In / Sign Up toggle tabs
                Surface(
                    color = if (verde.isDark) Color(0xFF20272B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AuthTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val containerColor by animateColorAsState(
                                targetValue = if (selected) {
                                    if (verde.isDark) Color(0xFF103629) else MaterialTheme.colorScheme.surface
                                } else Color.Transparent,
                                label = "authTabBg",
                            )
                            val labelColor by animateColorAsState(
                                targetValue = if (selected) {
                                    if (verde.isDark) Color(0xFFD9FDD3) else verde.accent
                                } else verde.textSecondary,
                                label = "authTabText",
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(containerColor)
                                    .clickable(enabled = !isBusy) {
                                        activeTab = tab
                                        errorMessage = null
                                        infoMessage = null
                                    }
                                    .testTag(
                                        if (tab == AuthTab.SIGN_IN) "auth_tab_sign_in" else "auth_tab_sign_up"
                                    ),
                            ) {
                                Text(
                                    text = if (tab == AuthTab.SIGN_IN) "Sign In" else "Sign Up",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = labelColor,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Error & info banners
                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                AnimatedVisibility(visible = infoMessage != null) {
                    Surface(
                        color = verde.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = verde.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = infoMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                // Name field (Sign Up only)
                AnimatedVisibility(
                    visible = activeTab == AuthTab.SIGN_UP,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it
                                errorMessage = null
                            },
                            label = { Text("Full name") },
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = verde.textSecondary)
                            },
                            singleLine = true,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Email field
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("Email address") },
                    leadingIcon = {
                        Icon(Icons.Filled.Email, contentDescription = null, tint = verde.textSecondary)
                    },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Password field
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("Password") },
                    leadingIcon = {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = verde.textSecondary)
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("auth_password_toggle"),
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = verde.textSecondary,
                            )
                        }
                    },
                    singleLine = true,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (activeTab == AuthTab.SIGN_IN) ImeAction.Done else ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (activeTab == AuthTab.SIGN_IN) submitEmailAuth()
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                )

                // Confirm password (Sign Up only)
                AnimatedVisibility(
                    visible = activeTab == AuthTab.SIGN_UP,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorMessage = null
                            },
                            label = { Text("Confirm password") },
                            leadingIcon = {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = verde.textSecondary)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                                    modifier = Modifier.testTag("auth_confirm_password_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (confirmPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password",
                                        tint = verde.textSecondary,
                                    )
                                }
                            },
                            singleLine = true,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitEmailAuth() },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_confirm_password_input"),
                        )
                    }
                }

                // Forgot password (Sign In only)
                if (activeTab == AuthTab.SIGN_IN) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        TextButton(
                            enabled = !isBusy,
                            onClick = {
                                focusManager.clearFocus()
                                errorMessage = null
                                infoMessage = null
                                val trimmedEmail = email.trim()
                                if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                                    errorMessage = "Enter a valid email address above to receive a password reset link."
                                    return@TextButton
                                }
                                isSendingReset = true
                                sendPasswordReset(
                                    email = trimmedEmail,
                                    scope = scope,
                                    onSuccess = {
                                        isSendingReset = false
                                        infoMessage = "Password reset link sent to $trimmedEmail."
                                    },
                                    onError = { msg ->
                                        isSendingReset = false
                                        errorMessage = msg
                                    },
                                )
                            },
                            modifier = Modifier.testTag("auth_forgot_password_button"),
                        ) {
                            if (isSendingReset) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = verde.accent,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = "Forgot password?",
                                color = verde.accent,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Primary Email/Password action button
                Button(
                    onClick = submitEmailAuth,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = verde.brandGreen,
                        contentColor = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("email_auth_submit_button"),
                ) {
                    if (isSubmittingEmail || isCheckingAutoSignIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when {
                                isCheckingAutoSignIn -> "Checking session..."
                                activeTab == AuthTab.SIGN_IN -> "Signing in..."
                                else -> "Creating account..."
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Text(
                            text = if (activeTab == AuthTab.SIGN_IN) "Sign In" else "Create Account",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // OR divider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = verde.divider,
                    )
                    Text(
                        text = "OR",
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = verde.divider,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Google Sign-In button below
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        errorMessage = null
                        infoMessage = null
                        isGoogleSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isGoogleSigningIn = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isGoogleSigningIn = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isGoogleSigningIn = false
                            },
                        )
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, verde.divider),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button"),
                ) {
                    if (isGoogleSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = verde.accent,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Connecting Google...",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = verde.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.sign_in_button),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (VirtualBoxDetector.isVirtualBoxDebugBuild()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            errorMessage = null
                            infoMessage = null
                            showTestAccountDialog = true
                        },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, verde.accent.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("live_db_test_account_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Science,
                            contentDescription = null,
                            tint = verde.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Test Account (Live DB)",
                            color = verde.accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Creates or signs into a real Firebase account connected to the database. Sign in with romendraroy4@gmail.com separately, then pick that profile in New Chat to message live.",
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = verde.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.end_to_end_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = verde.textSecondary,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(id = R.string.independent_app_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = { activeLegalDoc = "terms" },
                        modifier = Modifier.testTag("auth_terms_link"),
                    ) {
                        Text(
                            text = "Terms",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.accent,
                        )
                    }
                    Text("•", color = verde.textSecondary, style = MaterialTheme.typography.labelSmall)
                    TextButton(
                        onClick = { activeLegalDoc = "privacy" },
                        modifier = Modifier.testTag("auth_privacy_link"),
                    ) {
                        Text(
                            text = "Privacy",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.accent,
                        )
                    }
                    Text("•", color = verde.textSecondary, style = MaterialTheme.typography.labelSmall)
                    TextButton(
                        onClick = { activeLegalDoc = "legal" },
                        modifier = Modifier.testTag("auth_legal_notice_link"),
                    ) {
                        Text(
                            text = "Legal Notice",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.accent,
                        )
                    }
                }
            }
        }
    }

    when (activeLegalDoc) {
        "terms" -> VerdeLegalDocumentDialog(
            title = "Terms & Conditions",
            subtitle = "Effective: ${VerdeLegalDocs.EFFECTIVE_DATE}",
            sections = VerdeLegalDocs.termsSections,
            onDismiss = { activeLegalDoc = null },
        )
        "privacy" -> VerdeLegalDocumentDialog(
            title = "Privacy Policy",
            subtitle = "Last updated: ${VerdeLegalDocs.EFFECTIVE_DATE}",
            sections = VerdeLegalDocs.privacyPolicySections,
            onDismiss = { activeLegalDoc = null },
        )
        "legal" -> VerdeLegalDocumentDialog(
            title = "Legal & Trademark Notice",
            subtitle = "Updated: ${VerdeLegalDocs.EFFECTIVE_DATE}",
            sections = VerdeLegalDocs.trademarkDisclaimerSections,
            onDismiss = { activeLegalDoc = null },
        )
    }

    if (showTestAccountDialog) {
        TestAccountDialog(
            onDismiss = { showTestAccountDialog = false },
            onAuthSuccess = {
                showTestAccountDialog = false
                onAuthSuccess()
            },
        )
    }
}

@Composable
private fun TestAccountDialog(
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var createNewAccount by remember { mutableStateOf(true) }
    var testName by remember { mutableStateOf("Test User") }
    var testEmail by remember { mutableStateOf("tester@verdechat.test") }
    var testPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }

    val submit: () -> Unit = {
        focusManager.clearFocus()
        dialogError = null
        val trimmedName = testName.trim()
        val trimmedEmail = testEmail.trim()

        when {
            createNewAccount && trimmedName.length < 2 -> {
                dialogError = "Enter a display name (at least 2 characters)."
            }
            trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                dialogError = "Enter a valid email address."
            }
            testPassword.length < 6 -> {
                dialogError = "Enter a password (min 6 characters) or tap Random."
            }
            createNewAccount -> {
                isLoading = true
                signUpWithEmail(
                    displayName = trimmedName,
                    email = trimmedEmail,
                    password = testPassword,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        dialogError = msg
                    },
                )
            }
            else -> {
                isLoading = true
                signInWithEmail(
                    email = trimmedEmail,
                    password = testPassword,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        dialogError = msg
                    },
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Science,
                    contentDescription = null,
                    tint = verde.accent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Live DB Test Account",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Connects directly to Firebase & Firestore so you can send real messages and polls to romendraroy4@gmail.com once that account has signed in at least once.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        listOf(true to "Create New", false to "Sign In").forEach { (isCreate, label) ->
                            val selected = createNewAccount == isCreate
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                                    )
                                    .clickable(enabled = !isLoading) {
                                        createNewAccount = isCreate
                                        dialogError = null
                                    }
                                    .testTag(
                                        if (isCreate) "test_account_mode_create" else "test_account_mode_sign_in"
                                    ),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) verde.accent else verde.textSecondary,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = dialogError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = dialogError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                if (createNewAccount) {
                    OutlinedTextField(
                        value = testName,
                        onValueChange = {
                            testName = it
                            dialogError = null
                        },
                        label = { Text("Display name") },
                        singleLine = true,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_account_name_input"),
                    )
                }

                OutlinedTextField(
                    value = testEmail,
                    onValueChange = {
                        testEmail = it
                        dialogError = null
                    },
                    label = { Text("Test email") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_account_email_input"),
                )

                OutlinedTextField(
                    value = testPassword,
                    onValueChange = {
                        testPassword = it
                        dialogError = null
                    },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("test_account_password_toggle"),
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = verde.textSecondary,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_account_password_input"),
                )

                if (createNewAccount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "No hardcoded credentials",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                        TextButton(
                            enabled = !isLoading,
                            onClick = {
                                testPassword = generateSecureTestPassword()
                                passwordVisible = true
                                dialogError = null
                            },
                            modifier = Modifier.testTag("test_account_random_password_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = verde.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Random",
                                color = verde.accent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.testTag("test_account_cancel_button"),
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = submit,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = verde.accent,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("test_account_submit_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (createNewAccount) "Create & Connect" else "Sign In")
            }
        },
    )
}

