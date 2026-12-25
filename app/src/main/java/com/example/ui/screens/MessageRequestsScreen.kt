package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatThread
import com.example.data.UserPublic
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalVerdeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageRequestsScreen(
    currentUserId: String,
    selfPhotoUrl: String? = null,
    requests: List<ChatThread>,
    publicUsers: List<UserPublic>,
    onBack: () -> Unit,
    onOpenRequest: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Message requests",
                        fontWeight = FontWeight.SemiBold,
                        color = verde.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("message_requests_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = verde.textPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = verde.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Senders won't know you've seen their request or online status until you accept.",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                }
            }
            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

            if (requests.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(verde.accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MarkChatUnread,
                                contentDescription = null,
                                tint = verde.accent,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Text(
                            text = "No message requests",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.textPrimary,
                        )
                        Text(
                            text = "New chats from people who haven't connected with you yet will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(requests, key = { it.id }) { req ->
                        val displayName = req.resolveDisplayName(currentUserId)
                        val preview = if (req.requestIntroSent) {
                            req.lastMessageText.ifBlank { "Sent a message request" }
                        } else {
                            "Wants to send you a message"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRequest(req.id) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("request_item_${req.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UserAvatar(
                                name = displayName,
                                photoUrl = req.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                isGroup = false,
                                isOnline = false,
                                size = 52.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = TimestampFormatter.formatChatListTime(req.updatedAt ?: req.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.accent,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = verde.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        HorizontalDivider(
                            color = verde.divider,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 82.dp),
                        )
                    }
                }
            }
        }
    }
}
