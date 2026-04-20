package com.hollidayhq.openclaw.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hollidayhq.openclaw.gateway.GatewayClient
import com.hollidayhq.openclaw.gateway.GatewayResponse
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionsScreen(gateway: GatewayClient?) {
    var sessionsJson by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val connected by gateway?.connectionState?.collectAsState() ?: mutableStateOf(GatewayClient.ConnectionState.DISCONNECTED)

    fun refresh() {
        if (gateway == null || connected != GatewayClient.ConnectionState.CONNECTED) return
        scope.launch {
            loading = true
            val result = gateway.getSessions()
            if (result is GatewayResponse.Ok) sessionsJson = result.payload
            loading = false
        }
    }

    LaunchedEffect(connected) {
        if (connected == GatewayClient.ConnectionState.CONNECTED) refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sessions") },
                actions = {
                    IconButton(onClick = { refresh() }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
        ) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

            sessionsJson?.let { json ->
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        json,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } ?: if (!loading) {
                Text("No sessions loaded. Pull to refresh.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
