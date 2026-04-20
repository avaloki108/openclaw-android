package com.hollidayhq.openclaw.ui.screens

import androidx.compose.foundation.layout.*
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
fun LogsScreen(gateway: GatewayClient?) {
    var logsJson by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val connected by gateway?.connectionState?.collectAsState() ?: mutableStateOf(GatewayClient.ConnectionState.DISCONNECTED)

    fun refresh() {
        if (gateway == null || connected != GatewayClient.ConnectionState.CONNECTED) return
        scope.launch {
            loading = true
            val result = gateway.getLogs(limit = 200)
            logsJson = when (result) {
                is GatewayResponse.Ok -> result.payload
                is GatewayResponse.Err -> "Error: ${result.error}"
            }
            loading = false
        }
    }

    LaunchedEffect(connected) {
        if (connected == GatewayClient.ConnectionState.CONNECTED) refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Logs") },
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

            logsJson?.let { logs ->
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        logs,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
