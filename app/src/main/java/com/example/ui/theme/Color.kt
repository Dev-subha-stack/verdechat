package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Shared brand & interactive accents (exact modern WhatsApp palette)
val BrandGreen = Color(0xFF21C063)       // Unread badges, FABs, send/mic button, active timestamps
val EmeraldPrimary = Color(0xFF00A884)   // Light mode Action Teal
val EmeraldDark = Color(0xFF008069)
val EmeraldDeep = Color(0xFF075E54)      // Light mode deep green
val MintLight = Color(0xFFD9FDD3)
val MintContainer = Color(0xFFD8FDD2)
val MintDark = Color(0xFF144D37)

// Light mode palette
val LightBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0F2F5)
val LightInputBarBg = Color(0xFFF0F2F5)
val LightInputPillBg = Color(0xFFFFFFFF)
val LightChatWallpaperBg = Color(0xFFECE5DD)
val LightIncomingBubble = Color(0xFFFFFFFF)
val LightOutgoingBubble = Color(0xFFD9FDD3)
val LightTextPrimary = Color(0xFF111B21)
val LightTextSecondary = Color(0xFF667781)
val LightDivider = Color(0xFFE9EDEF)

// Dark mode palette (exact 1:1 WhatsApp 2025/2026 dark theme)
val DarkBackground = Color(0xFF0B1014)        // Deep charcoal-black canvas, top bar, & nav bar
val DarkSurface = Color(0xFF0B1014)           // Seamless flat main surface
val DarkSurfaceVariant = Color(0xFF20272B)    // Search pill, composer bar, action circles
val DarkInputBarBg = Color(0xFF20272B)        // Dark mode message input pill
val DarkChatWallpaperBg = Color(0xFF0B1014)
val DarkIncomingBubble = Color(0xFF1F272A)    // Cool charcoal incoming bubble
val DarkOutgoingBubble = Color(0xFF144D37)    // Rich forest emerald outgoing bubble
val DarkTextPrimary = Color(0xFFF7F8FA)       // Crisp off-white primary text
val DarkTextSecondary = Color(0xFF8D9599)     // Neutral muted gray secondary text
val DarkDivider = Color(0xFF1C2327)           // Ultra-subtle hairline divider

// Semantic status & link colors
val ReadReceiptBlue = Color(0xFF53BDEB)       // WhatsApp double-check blue ticks
val LinkBlue = Color(0xFF53BDEB)              // Hyperlinks
val UnreadBadgeGreen = BrandGreen
val MissedCallRed = Color(0xFFEA0038)
val OnlineGreen = BrandGreen
val StatusRingUnseen = BrandGreen
val StatusRingSeen = Color(0xFF8D9599)

// Attachment menu colors (refined modern palette)
val AttachDocumentColor = Color(0xFF818CF8)
val AttachCameraColor = Color(0xFFFB7185)
val AttachGalleryColor = Color(0xFFC084FC)
val AttachAudioColor = Color(0xFFFB923C)
val AttachLocationColor = Color(0xFF34D399)
val AttachPollColor = Color(0xFF38BDF8)
