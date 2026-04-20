package com.hollidayhq.openclaw.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hollidayhq.openclaw.gateway.GatewayClient
import com.hollidayhq.openclaw.gateway.GatewayResponse
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(gateway: GatewayClient?) {
    var configKey by remember { mutableStateOf("") }
    var configResult by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val connected by gateway?.connectionState?.collectAsState() ?: mutableStateOf(GatewayClient.ConnectionState.DISCONNECTED)

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Config") })
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = configKey,
                onValueChange = { configKey = it },
                label = { Text("Config key (e.g. gateway.bind, agents.defaults.model.primary)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = connected == GatewayClient.ConnectionState.CONNECTED
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (gateway != null && configKey.isNotBlank()) {
                            scope.launch {
                                loading = true
                                val result = gateway.configGet(configKey)
                                configResult = when (result) {
                                    is GatewayResponse.Ok -> result.payload
                                    is GatewayResponse.Err -> "Error: ${result.error}"
                                }
                                loading = false
                            }
                        }
                    },
                    enabled = configKey.isNotBlank() && connected == GatewayClient.ConnectionState.CONNECTED && !loading
                ) {
                    Text("Get")
                }
            }

            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

            configResult?.let { result ->
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        result,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
