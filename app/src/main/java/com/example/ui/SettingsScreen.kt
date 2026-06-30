package com.aistudio.kurdiptv.kpqmz.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel
) {
    val speed by viewModel.networkSpeedMbps.collectAsState()
    val isTesting by viewModel.isTestingSpeed.collectAsState()
    val bufferSize by viewModel.bufferSize.collectAsState()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Settings", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Network Speed Test
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Internet Speed Test", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            val statusText = when {
                                isTesting -> "Testing..."
                                speed == null -> "Not tested yet"
                                speed!! < 0 -> "Test error"
                                else -> String.format("%.2f Mbps", speed)
                            }
                            Text(statusText, style = MaterialTheme.typography.bodyLarge)
                        }

                        if (speed != null && speed!! > 0 && !isTesting) {
                            val quality = when {
                                speed!! > 20 -> "High Quality (4K/HD) is smooth."
                                speed!! > 5 -> "Medium Quality (SD/HD) is suitable."
                                else -> "Low speed, choose lower quality."
                            }
                            Text("Suggestion: $quality", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                        }

                        Button(
                            onClick = { viewModel.runSpeedTest() },
                            enabled = !isTesting,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Test")
                            }
                        }
                    }
                }

                // Buffer Size Settings
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Buffer Size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("If your internet is unstable, choose a larger size to reduce buffering.", style = MaterialTheme.typography.bodyMedium)
                        
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Low (16MB)")
                            Slider(
                                value = bufferSize.toFloat(),
                                onValueChange = { viewModel.setBufferSize(it.toInt()) },
                                valueRange = 16f..128f,
                                steps = 3,
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            Text("High (128MB)")
                        }
                        Text("Selected size: ${bufferSize}MB", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }

                // Theme Selection
                val currentTheme by viewModel.currentTheme.collectAsState()
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("App Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(com.example.ui.theme.ThemeType.values().size) { index ->
                                val theme = com.example.ui.theme.ThemeType.values()[index]
                                val isSelected = currentTheme == theme
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.updateTheme(theme) },
                                    label = { Text(theme.name.replace("_", " ")) }
                                )
                            }
                        }
                    }
                }

                // Parental Controls
                val parentalPin by viewModel.parentalPin.collectAsState()
                var showPinDialog by remember { mutableStateOf(false) }
                var newPin by remember { mutableStateOf("") }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Parental Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (parentalPin == null) "PIN is not set. Adult content is accessible." else "PIN is active. Adult content is locked.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (parentalPin == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        
                        Button(
                            onClick = { showPinDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (parentalPin == null) "Set PIN" else "Change/Remove PIN")
                        }
                    }
                }

                if (showPinDialog) {
                    AlertDialog(
                        onDismissRequest = { showPinDialog = false },
                        title = { Text("Parental PIN") },
                        text = {
                            Column {
                                Text("Enter a 4-digit PIN to lock adult content. Leave blank to remove PIN.")
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = newPin,
                                    onValueChange = { if (it.length <= 4) newPin = it },
                                    singleLine = true,
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword)
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.setParentalPin(if (newPin.length == 4) newPin else null)
                                showPinDialog = false
                                newPin = ""
                            }) {
                                Text("Save")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showPinDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}
