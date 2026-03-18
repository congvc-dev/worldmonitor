package app.worldmonitor.android.screens.alerts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.worldmonitor.shared.domain.model.AlertRule
import app.worldmonitor.shared.domain.model.AlertRuleType
import app.worldmonitor.shared.presentation.alerts.AlertsUiIntent
import app.worldmonitor.shared.presentation.alerts.AlertsUiState
import app.worldmonitor.shared.presentation.alerts.AlertsViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun AlertsScreen(
    viewModel: AlertsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alert Rules") },
                actions = {
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add alert rule")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (val state = uiState) {
                is AlertsUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is AlertsUiState.Error -> {
                    Text(
                        text     = state.error.userMessage(),
                        color    = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                is AlertsUiState.Success -> {
                    if (state.rules.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("No alert rules yet.", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Tap + to create your first alert",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(state.rules, key = { it.id }) { rule ->
                                AlertRuleCard(
                                    rule     = rule,
                                    onToggle = { enabled ->
                                        viewModel.dispatch(AlertsUiIntent.ToggleRule(rule.id, enabled))
                                    },
                                    onDelete = {
                                        viewModel.dispatch(AlertsUiIntent.DeleteRule(rule.id))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAlertRuleDialog(
            onDismiss = { showCreateDialog = false },
            onCreate  = { type, name, config ->
                viewModel.dispatch(AlertsUiIntent.CreateRule(type, name, config))
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun AlertRuleCard(
    rule: AlertRule,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = rule.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text  = rule.type.name.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                rule.lastFired?.let {
                    Text(
                        text = "Last fired: ${
                            java.text.SimpleDateFormat("MMM dd HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date(it))
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked         = rule.enabled,
                onCheckedChange = onToggle
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete rule",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CreateAlertRuleDialog(
    onDismiss: () -> Unit,
    onCreate:  (AlertRuleType, String, String) -> Unit
) {
    var ruleName     by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AlertRuleType.KEYWORD_NEWS) }
    var configJson   by remember { mutableStateOf("{}") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Alert Rule") },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value         = ruleName,
                    onValueChange = { ruleName = it },
                    label         = { Text("Rule Name") },
                    modifier      = Modifier.fillMaxWidth()
                )
                Text("Type", style = MaterialTheme.typography.labelMedium)
                AlertRuleType.values().forEach { type ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { selectedType = type }
                    ) {
                        RadioButton(
                            selected = selectedType == type,
                            onClick  = { selectedType = type }
                        )
                        Text(
                            text  = type.name.replace('_', ' '),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                OutlinedTextField(
                    value         = configJson,
                    onValueChange = { configJson = it },
                    label         = { Text("Config JSON") },
                    modifier      = Modifier.fillMaxWidth(),
                    minLines      = 2
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (ruleName.isNotBlank()) {
                        onCreate(selectedType, ruleName, configJson)
                    }
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
