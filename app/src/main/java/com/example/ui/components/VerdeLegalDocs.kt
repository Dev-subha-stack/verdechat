package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVerdeColors

/**
 * Centralized legal documents, trademark/non-affiliation disclaimers, and third-party
 * open-source notices for VerdeChat. Shared by Settings -> About and AuthScreen.
 */
object VerdeLegalDocs {

    const val EFFECTIVE_DATE = "December 2026"

    const val INDEPENDENT_DISCLAIMER_SHORT =
        "VerdeChat is an independent app and is not affiliated with, endorsed by, or sponsored by WhatsApp LLC or Meta Platforms, Inc."

    val trademarkDisclaimerSections: List<Pair<String, String>> = listOf(
        "1. Independent Application" to
            "VerdeChat is an independently designed and developed messaging application created by Subhajit Roy. It is not affiliated with, endorsed by, sponsored by, authorized by, or in any way officially connected to WhatsApp LLC, Meta Platforms, Inc., or any other third-party messaging provider.",
        "2. Trademarks & Brand Names" to
            "\"WhatsApp\" is a registered trademark of WhatsApp LLC, and \"Meta\" is a trademark of Meta Platforms, Inc. All other product names, service names, logos, and trademarks belong to their respective owners and are mentioned solely for identification or disclaimer purposes.",
        "3. Original Code, Branding & Assets" to
            "VerdeChat uses its own original name, app icon, branding, source code, backend configuration, and Material Design 3 interface built with Android Jetpack Compose. Common messaging layouts (such as chat lists, message bubbles, tabs, and call controls) represent functional UI conventions; no proprietary WhatsApp source code, logos, artwork, sounds, or trademarked brand assets are copied or redistributed.",
        "4. No Interoperability or Impersonation" to
            "VerdeChat does not claim to be WhatsApp, does not impersonate WhatsApp or Meta, does not interoperate with WhatsApp servers, and never accesses WhatsApp accounts, contacts, chats, or backups.",
        "5. Intellectual Property Inquiries" to
            "VerdeChat respects intellectual property rights. If any rights holder believes that any element of VerdeChat raises a trademark, copyright, or trade-dress concern, please reach out through the in-app Feedback & Bug Reports screen so it can be promptly reviewed, updated, or removed.",
    )

    val privacyPolicySections: List<Pair<String, String>> = listOf(
        "1. Information We Collect" to
            "We collect only the account and profile details you provide (such as your display name, email address, about bio, and optional profile photo) along with the messages, statuses, and media you choose to send.",
        "2. Message Privacy & Security" to
            "Conversations and call signaling are protected in transit using modern TLS encryption and scoped strictly to chat participants via zero-trust access rules. Only authorized members of a chat or group can read or send messages.",
        "3. Disappearing & Deleted Messages" to
            "When you delete a message for everyone, its content and attachments are permanently removed from the shared chat record. Disappearing messages expire automatically based on your chosen timer.",
        "4. VerdeAI & Local Memory" to
            "When you chat with VerdeAI or generate images, your prompt is sent to VerdeChat's AI services to produce your reply. Personal memory facts you save for VerdeAI are stored locally on your device and can be deleted anytime.",
        "5. Permissions & Third-Party Services" to
            "Microphone, camera, and notification permissions are requested only when you actively use those features. Media selection uses the Android Photo Picker without broad storage permissions. GIF search uses Klipy only when you search for GIFs.",
        "6. Account Security & Control" to
            "Your private account settings and call history are isolated to your authenticated account. You can update your profile, manage read receipts, lock chats, or sign out at any time from Settings.",
        "7. Account & Data Deletion" to
            "You can permanently delete your VerdeChat account directly in the app via Settings → Delete account. After confirming with a recent sign-in, your profile, call logs, scheduled messages, VerdeAI threads, FCM device tokens, saved snippets, and login account are permanently deleted. To stay compliant with security rules, non-identifiable usage counters and shared messages already sent to other chat members may remain unless deleted for everyone first.",
    )

    val termsSections: List<Pair<String, String>> = listOf(
        "1. Acceptance of Terms" to
            "By accessing or using VerdeChat, you agree to comply with these Terms & Conditions and all applicable laws.",
        "2. Independent App & Non-Affiliation" to
            "VerdeChat is an independent app created by Subhajit Roy and is not affiliated with, endorsed by, or sponsored by WhatsApp LLC, Meta Platforms, Inc., or any other third-party messaging service. Trademarks referenced in disclaimers belong to their respective owners.",
        "3. Acceptable Use" to
            "You agree to use VerdeChat respectfully and responsibly. You may not send spam, harassment, unlawful material, malicious files, or impersonate other individuals or brands.",
        "4. Community & Group Guidelines" to
            "Group and community admins are responsible for moderating their spaces using the available permission controls, including restricting message sending, editing settings, and approving new participants.",
        "5. User Content & Responsibilities" to
            "You retain ownership of the messages, voice notes, photos, and statuses you share. You are responsible for ensuring you have the right to share any content or media you post.",
        "6. AI-Generated Content & Code Preview" to
            "VerdeAI replies, generated images, and code snippets may contain mistakes. Verify important information before relying on it. In-app code previews run inside an offline sandbox with external links and network access blocked.",
        "7. Service Availability & Liability" to
            "VerdeChat is provided \"as is\" without warranties of uninterrupted availability, fitness for a particular purpose, or non-infringement. To the maximum extent permitted by law, the developer is not liable for indirect or consequential damages arising from use of the app.",
        "8. Contact & Credits" to
            "VerdeChat was designed and developed by Subhajit Roy. AI trained by sub_terra. For legal, trademark, or support requests, use Feedback & Bug Reports in Settings.",
    )

    val openSourceNoticesSections: List<Pair<String, String>> = listOf(
        "Android Jetpack & Material Design 3" to
            "Includes AndroidX Core, Lifecycle, Navigation, DataStore, Biometric, Credentials, Jetpack Compose, and Material Icons/Components. Licensed under the Apache License, Version 2.0.",
        "Kotlin & Kotlinx Coroutines" to
            "Provided by JetBrains s.r.o. and contributors. Licensed under the Apache License, Version 2.0.",
        "Firebase Android SDK" to
            "Includes Firebase Authentication, Cloud Firestore, and Cloud Messaging by Google LLC. Licensed under the Apache License, Version 2.0.",
        "Coil (Compose Image Loading)" to
            "Image loading library for Android backed by Kotlin Coroutines. Licensed under the Apache License, Version 2.0.",
        "AndroidX Media3 (ExoPlayer)" to
            "Media playback library by Google LLC. Licensed under the Apache License, Version 2.0.",
        "Stream WebRTC Android" to
            "Real-time voice and video calling library based on WebRTC. Distributed under BSD-style / Apache 2.0 terms.",
        "Klipy GIF Service" to
            "GIF search and discovery inside the chat composer is powered by Klipy. Displayed GIFs remain subject to Klipy's terms and respective creators' rights.",
        "Apache License 2.0 Notice" to
            "Apache-licensed libraries are distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See https://www.apache.org/licenses/LICENSE-2.0 for full license text.",
    )
}

@Composable
fun VerdeLegalDocumentDialog(
    title: String,
    subtitle: String,
    sections: List<Pair<String, String>>,
    onDismiss: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary,
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.accent,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textPrimary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("legal_dialog_close_button"),
            ) {
                Text("Close")
            }
        },
    )
}
