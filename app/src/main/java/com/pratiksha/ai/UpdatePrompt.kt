package com.pratiksha.ai

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/** Update ka dialog. App khulte hi check hota hai, aur naya version mile to download apne aap shuru. */
@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    UpdateManager.attach(context)
    LaunchedEffect(Unit) { UpdateManager.checkOnStart(context) }

    val info = UpdateManager.available ?: return
    val ready = UpdateManager.readyApk
    AlertDialog(
        onDismissRequest = { if (ready == null) UpdateManager.dismiss() },
        title = { Text("Naya update ${info.tag}") },
        text = {
            Text(
                when {
                    UpdateManager.percent >= 0 -> "Download ho raha hai: ${UpdateManager.percent}%"
                    UpdateManager.status.isNotBlank() -> UpdateManager.status
                    else -> "Naya version mil gaya."
                }
            )
        },
        confirmButton = {
            if (ready != null) {
                TextButton(onClick = { UpdateManager.install(context) }) { Text("Install karo") }
            }
        },
        dismissButton = {
            TextButton(onClick = { UpdateManager.dismiss() }) { Text("Baad mein") }
        }
    )
}
