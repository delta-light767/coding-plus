package com.codingplus.app.security

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.codingplus.app.vault.VaultItem
import com.codingplus.app.vault.VaultRepository
import java.io.File

/**
 * Security Center for the local encrypted vault.
 *
 * The vault is unlocked only after Android confirms a strong biometric or
 * the device credential. Android owns biometric retry and lockout behavior.
 */
@Composable
fun SecurityCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val repository = remember { VaultRepository(context) }

    var unlocked by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf(emptyList<VaultItem>()) }
    var status by remember { mutableStateOf("Vault locked. Authenticate to view encrypted files.") }
    var pendingExport by remember { mutableStateOf<VaultItem?>(null) }
    var pendingDelete by remember { mutableStateOf<VaultItem?>(null) }

    fun refreshItems() {
        items = repository.list()
    }

    fun importUri(uri: Uri) {
        val temporary = File.createTempFile("coding-plus-import-", ".bin", context.cacheDir)
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Android could not open the selected file")
            input.use { source -> temporary.outputStream().use { target -> source.copyTo(target) } }
            val suggestedName = uri.lastPathSegment
                ?.substringAfterLast(':')
                ?.substringAfterLast('/')
                ?.take(120)
                ?.takeIf { it.isNotBlank() }
                ?: "Imported file"
            val item = repository.importFile(temporary, suggestedName)
            refreshItems()
            status = "Encrypted and stored: ${item.displayName}"
        } catch (error: Exception) {
            status = "Import failed: ${error.message ?: error.javaClass.simpleName}"
        } finally {
            temporary.delete()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null && unlocked) importUri(uri) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val item = pendingExport
        pendingExport = null
        if (uri != null && item != null && unlocked) {
            val temporary = File.createTempFile("coding-plus-export-", ".bin", context.cacheDir)
            try {
                repository.exportTo(item.id, temporary)
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("Android could not create the destination file")
                output.use { destination ->
                    temporary.inputStream().use { source -> source.copyTo(destination) }
                }
                status = "Exported: ${item.displayName}"
            } catch (error: Exception) {
                status = "Export failed: ${error.message ?: error.javaClass.simpleName}"
            } finally {
                temporary.delete()
            }
        }
    }

    fun authenticate() {
        if (activity == null) {
            status = "Biometric authentication requires the app's Android activity."
            return
        }
        val availability = DeviceAuthentication.canAuthenticate(activity)
        if (availability != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
            status = when (availability) {
                androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "No strong biometric or device credential is enrolled. Set one up in Android Settings."
                androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "This device does not provide a supported biometric authenticator."
                androidx.biometric.BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                    "The authenticator is temporarily unavailable."
                else -> "Android reports that secure device authentication is unavailable (code $availability)."
            }
            return
        }
        DeviceAuthentication.authenticate(
            activity = activity,
            title = "Unlock CODING PLUS Vault",
            subtitle = "Authenticate to access encrypted files"
        ) { success, message ->
            if (success) {
                unlocked = true
                refreshItems()
                status = "Vault unlocked for this Security Center session."
            } else {
                status = message ?: "Authentication was not completed."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("SECURITY CENTER", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onBack) { Text("Back to IDE") }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (unlocked) "Vault unlocked" else "Vault locked", style = MaterialTheme.typography.titleMedium)
                Text(status, style = MaterialTheme.typography.bodyMedium)
                if (!unlocked) {
                    Button(onClick = { authenticate() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Authenticate and unlock")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                            Text("Import file")
                        }
                        OutlinedButton(onClick = { refreshItems(); status = "Vault list refreshed." }) {
                            Text("Refresh")
                        }
                    }
                }
            }
        }

        Text("ENCRYPTED FILES", style = MaterialTheme.typography.titleSmall)
        if (!unlocked) {
            Text("Authenticate first. File names and contents remain hidden while the vault is locked.")
        } else if (items.isEmpty()) {
            Text("Your vault is empty. Import a file to encrypt it with the Android Keystore-backed vault key.")
        } else {
            items.forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("${item.size} bytes encrypted", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                pendingExport = item
                                exportLauncher.launch(item.displayName)
                            }) { Text("Export") }
                            TextButton(onClick = { pendingDelete = item }) { Text("Delete") }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "Security notes: files are encrypted locally with AES-256-GCM and a non-exportable Android Keystore key. Android's system prompt controls biometric retries and device-credential fallback. If the Keystore key is permanently invalidated or the app data is removed, encrypted files may be unrecoverable. Keep separate backups of important originals.",
            style = MaterialTheme.typography.bodySmall
        )
    }

    val itemToDelete = pendingDelete
    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete encrypted file?") },
            text = { Text("Delete ${itemToDelete.displayName} from this device? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { repository.delete(itemToDelete.id) }
                        .onSuccess {
                            refreshItems()
                            status = "Deleted: ${itemToDelete.displayName}"
                        }
                        .onFailure { status = "Delete failed: ${it.message}" }
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}
