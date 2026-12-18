package ai.enternalrev.assistant.ui

import ai.enternalrev.assistant.BuildConfig
import ai.enternalrev.assistant.ChatViewModel
import ai.enternalrev.assistant.data.DEFAULT_SYSTEM_PROMPT
import ai.enternalrev.assistant.data.PROVIDERS
import ai.enternalrev.assistant.data.Provider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val state = vm.state
    val s = state.settings
    val context = LocalContext.current
    val provider = PROVIDERS.firstOrNull { it.id == s.provider } ?: PROVIDERS.first()
    var apiKey by remember(s.provider) { mutableStateOf(vm.apiKey(s.provider)) }
    var showKey by remember { mutableStateOf(false) }
    var maxTokensText by remember(s.maxTokens) { mutableStateOf(s.maxTokens.toString()) }
    var confirmClear by remember { mutableStateOf(false) }

    val selectProvider: (Provider) -> Unit = { p ->
        if (p.id != s.provider) {
            vm.updateSettings(
                s.copy(
                    provider = p.id,
                    model = p.defaultModel,
                    baseUrl = if (p.id == "custom" && s.baseUrl.isBlank()) {
                        "http://192.168.1.10:11434/v1"
                    } else {
                        s.baseUrl
                    },
                ),
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // ---------- Provider ----------
            item { SectionTitle("Provider") }
            item {
                Column {
                    PROVIDERS.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectProvider(p) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = s.provider == p.id, onClick = { selectProvider(p) })
                            Text(p.label)
                        }
                    }
                }
            }

            // ---------- API key ----------
            item { SectionTitle("API key · ${provider.label}") }
            item {
                Column {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { value ->
                            apiKey = value
                            vm.setApiKey(s.provider, value)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("API key") },
                        singleLine = true,
                        visualTransformation = if (showKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showKey) "Hide key" else "Show key",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Encrypted with the Android Keystore and stored only on this device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ---------- Model ----------
            item { SectionTitle("Model") }
            item {
                Column {
                    OutlinedTextField(
                        value = s.model,
                        onValueChange = { vm.updateSettings(s.copy(model = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Model name") },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        provider.models.forEach { modelName ->
                            FilterChip(
                                selected = s.model == modelName,
                                onClick = { vm.updateSettings(s.copy(model = modelName)) },
                                label = { Text(modelName) },
                            )
                        }
                    }
                }
            }

            // ---------- Base URL (custom) ----------
            if (s.provider == "custom") {
                item { SectionTitle("Base URL") }
                item {
                    Column {
                        OutlinedTextField(
                            value = s.baseUrl,
                            onValueChange = { vm.updateSettings(s.copy(baseUrl = it)) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("OpenAI-compatible endpoint") },
                            placeholder = { Text("http://192.168.1.10:11434/v1") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Works with Ollama, LM Studio, llama.cpp, vLLM and any other OpenAI-compatible server on your LAN or the internet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ---------- System prompt ----------
            item { SectionTitle("System prompt") }
            item {
                Column {
                    OutlinedTextField(
                        value = s.systemPrompt,
                        onValueChange = { vm.updateSettings(s.copy(systemPrompt = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                    )
                    TextButton(
                        onClick = { vm.updateSettings(s.copy(systemPrompt = DEFAULT_SYSTEM_PROMPT)) },
                    ) {
                        Text("Reset prompt")
                    }
                }
            }

            // ---------- Generation ----------
            item { SectionTitle("Generation") }
            item {
                Column {
                    Text(
                        "Temperature: ${"%.1f".format(s.temperature)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = s.temperature,
                        onValueChange = { value ->
                            vm.updateSettings(s.copy(temperature = (value * 10).roundToInt() / 10f))
                        },
                        valueRange = 0f..1.5f,
                    )
                    OutlinedTextField(
                        value = maxTokensText,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }.take(5)
                            maxTokensText = digits
                            digits.toIntOrNull()?.let { n ->
                                if (n in 64..32768) vm.updateSettings(s.copy(maxTokens = n))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Max response tokens") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    TileRow(label = "Stream responses", checked = s.stream) {
                        vm.updateSettings(s.copy(stream = it))
                    }
                    TileRow(label = "Speak replies aloud (TTS)", checked = s.speakReplies) {
                        vm.updateSettings(s.copy(speakReplies = it))
                    }
                }
            }

            // ---------- Appearance ----------
            item { SectionTitle("Appearance") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (id, label) ->
                        FilterChip(
                            selected = s.theme == id,
                            onClick = { vm.updateSettings(s.copy(theme = id)) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // ---------- Updates ----------
            item { SectionTitle("Updates") }
            item {
                Column {
                    TileRow(
                        label = "Check for updates on launch",
                        checked = s.autoCheckUpdates,
                    ) { vm.updateSettings(s.copy(autoCheckUpdates = it)) }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { vm.checkForUpdates(silent = false) },
                        enabled = !state.checkingUpdate,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.checkingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Check for updates")
                    }
                    val update = state.update
                    if (update != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "New version available: v${update.version}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(6.dp))
                        val progress = state.updateProgress
                        Button(
                            onClick = { vm.downloadUpdate() },
                            enabled = progress == null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (progress == null) "Download & install v${update.version}"
                                else "Downloading… ${(progress * 100).roundToInt()}%",
                            )
                        }
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = progress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "New releases are installed over the existing app with the same signing key, so your chats and settings stay. Android will ask you to confirm the install.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ---------- Data ----------
            item { SectionTitle("Data") }
            item {
                OutlinedButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete all chats")
                }
            }

            // ---------- About ----------
            item { SectionTitle("About") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Enternalrev AI v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Package ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Open source under the MIT license. Based on the Freefall project by @walidboulanouar, rebranded and extended for Android by @enternalrev.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        TextButton(
                            onClick = {
                                openUrl(context, "https://github.com/enternalrev/enternalrev-ai")
                            },
                        ) { Text("GitHub repo") }
                        TextButton(
                            onClick = {
                                openUrl(context, "https://github.com/enternalrev/enternalrev-ai/releases")
                            },
                        ) { Text("Releases") }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Delete all chats?") },
            text = { Text("This permanently removes every conversation stored on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    state.conversations.map { it.id }.forEach { vm.deleteConversation(it) }
                    confirmClear = false
                }) { Text("Delete all") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun TileRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
    }
}
