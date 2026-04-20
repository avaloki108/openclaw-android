package com.hollidayhq.openclaw.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hollidayhq.openclaw.gateway.GatewayClient
import com.hollidayhq.openclaw.gateway.GatewayEvent
import com.hollidayhq.openclaw.gateway.GatewayResponse
import kotlinx.coroutines.launch

data class ChatMessage(
    val role: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(gateway: GatewayClient?, activeSessionKey: String = "") {
    var inputText by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var sessionKey by remember { mutableStateOf(activeSessionKey) }
    var sessionKeyInput by remember { mutableStateOf(activeSessionKey) }
    val scope = rememberCoroutineScope()
    val connected by gateway?.connectionState?.collectAsState() ?: mutableStateOf(GatewayClient.ConnectionState.DISCONNECTED)

    // Listen for events
    LaunchedEffect(gateway) {
        gateway?.events?.collect { event ->
            when (event) {
                is GatewayEvent.ChatMessage -> {
                    messages = messages + ChatMessage("assistant", event.payload)
                }
                is GatewayEvent.Generic -> {
                    // Try to parse chat events from generic events
                    if (event.event.contains("chat") || event.event.contains("message")) {
                        messages = messages + ChatMessage("assistant", event.payload)
                    }
                }
                else -> {}
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chat") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .imePadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Message...") },
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        enabled = connected == GatewayClient.ConnectionState.CONNECTED
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank() && gateway != null) {
                                val msg = inputText
                                inputText = ""
                                messages = messages + ChatMessage("user", msg)
                                scope.launch {
                                    val result = gateway.chatSend(sessionKey, msg)
                                    if (result is GatewayResponse.Ok) {
                                        messages = messages + ChatMessage("assistant", result.payload)
                                    } else if (result is GatewayResponse.Err) {
                                        messages = messages + ChatMessage("system", "Error: ${result.error}")
                                    }
                                }
                            }
                        },
                        enabled = inputText.isNotBlank() && connected == GatewayClient.ConnectionState.CONNECTED
                    ) {
                        Icon(Icons.Default.Send, "Send", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Session key selector
            if (sessionKey.isEmpty()) {
                OutlinedTextField(
                    value = sessionKeyInput,
                    onValueChange = { sessionKeyInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("Enter session key or leave for default") },
                    singleLine = true
                )
                TextButton(
                    onClick = { sessionKey = sessionKeyInput.ifBlank { "default" } },
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text("Start Chat")
                }
            } else {
                Text(
                    "Session: $sessionKey",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Messages
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                reverseLayout = true
            ) {
                items(messages.reversed()) { msg ->
                    MessageBubble(msg)
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == "user"
    val isSystem = msg.role == "system"
    val alignment = when {
        isUser -> Alignment.End
        isSystem -> Alignment.CenterHorizontally
        else -> Alignment.Start
    }
    val color = when {
        isUser -> MaterialTheme.colorScheme.primaryContainer
        isSystem -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when {
        isUser -> MaterialTheme.colorScheme.onPrimaryContainer
        isSystem -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = color,
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            Text(
                msg.content,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = textColor
            )
        }
    }
}
