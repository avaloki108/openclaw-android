package com.hollidayhq.openclaw.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.hollidayhq.openclaw.gateway.GatewayClient
import com.hollidayhq.openclaw.gateway.GatewayResponse
import kotlinx.coroutines.launch

data class StatusCard(
    val title: String,
    val value: String,
    val icon: ImageVector,
    val color: Color = MaterialTheme.colorScheme.primary
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(gateway: GatewayClient?) {
    val scope = rememberCoroutineScope()
    var statusJson by remember { mutableStateOf<String?>(null) }
    var healthJson by remember { mutableStateOf<String?>(null) }
    var modelsJson by remember { mutableStateOf<String?>(null) }
    var usageJson by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val connected by gateway?.connectionState?.collectAsState() ?: mutableStateOf(GatewayClient.ConnectionState.DISCONNECTED)

    LaunchedEffect(connected) {
        if (connected == GatewayClient.ConnectionState.CONNECTED && gateway != null) {
            loading = true
            scope.launch {
                val status = gateway.getStatus()
                if (status is GatewayResponse.Ok) statusJson = status.payload
                val health = gateway.getHealth()
                if (health is GatewayResponse.Ok) healthJson = health.payload
                val models = gateway.getModels()
                if (models is GatewayResponse.Ok) modelsJson = models.payload
                loading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OpenClaw Dashboard") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Connection status banner
            val connColor = when (connected) {
                GatewayClient.ConnectionState.CONNECTED -> MaterialTheme.colorScheme.primary
                GatewayClient.ConnectionState.CONNECTING -> MaterialTheme.colorScheme.tertiary
                GatewayClient.ConnectionState.FAILED -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline
            }
            val connText = when (connected) {
                GatewayClient.ConnectionState.CONNECTED -> "Connected"
                GatewayClient.ConnectionState.CONNECTING -> "Connecting..."
                GatewayClient.ConnectionState.FAILED -> "Failed"
                else -> "Disconnected"
            }

            Card(colors = CardDefaults.cardColors(containerColor = connColor.copy(alpha = 0.15f))) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CloudDone, null, tint = connColor)
                    Spacer(Modifier.width(12.dp))
                    Text(connText, style = MaterialTheme.typography.titleMedium, color = connColor)
                }
            }

            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Status cards grid
            if (statusJson != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusChip("Status", "Online", Icons.Default.CheckCircle, Modifier.weight(1f))
                    StatusChip("Protocol", "v3", Icons.Default.Link, Modifier.weight(1f))
                }
            }

            if (modelsJson != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Models", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            modelsJson!!.take(500),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (healthJson != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Health", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            healthJson!!.take(500),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Raw JSON dump for debugging
            if (statusJson != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Gateway Status (raw)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            statusJson!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            error?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(it, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
