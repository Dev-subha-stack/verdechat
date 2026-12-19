package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.example.data.NotificationHelper
import com.example.ui.VerdeChatRoot

class MainActivity : FragmentActivity() {
    private var launchChatId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchChatId = intent?.getStringExtra(NotificationHelper.EXTRA_CHAT_ID)
        enableEdgeToEdge()
        setContent {
            VerdeChatRoot(
                launchChatId = launchChatId,
                onConsumeLaunchChatId = { launchChatId = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchChatId = intent.getStringExtra(NotificationHelper.EXTRA_CHAT_ID)
    }
}
