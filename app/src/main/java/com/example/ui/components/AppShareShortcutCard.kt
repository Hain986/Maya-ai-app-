package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.system.DeviceControlManager
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMayaTheme

@Composable
fun AppShareShortcutCard(
    deviceControl: DeviceControlManager,
    onShowBanner: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val context = LocalContext.current
    var shareUrl by remember { mutableStateOf(deviceControl.getAppShareUrl()) }

    val saveShortcutHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            try {
                val html = deviceControl.buildBrowserShortcutHtml(shareUrl)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                }
                onShowBanner("Browser shortcut saved! Open Maya-AI-Shortcut.html in any browser.")
            } catch (e: Exception) {
                onShowBanner(e.localizedMessage ?: "Failed to save browser shortcut file.")
            }
        }
    }

    HudGlassCard(
        accentColor = mayaTheme.primary,
        modifier = modifier
    ) {
        HudSectionHeader(
            title = "App Share Link & Shortcuts",
            subtitle = "Open in any browser, download shortcut, or pin to Home Screen",
            icon = Icons.Default.Share,
            trailing = {
                StatusPillBadge(label = "ANY BROWSER", active = true)
            }
        )

        androidx.compose.material3.OutlinedTextField(
            value = shareUrl,
            onValueChange = { shareUrl = it },
            label = { Text("App Server IP / Share URL (Editable)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editable_share_url_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val devUrl = "https://ais-dev-zznot3dsqcnd5k6jtqiyts-990908987831.asia-east1.run.app"
            val preUrl = "https://ais-pre-zznot3dsqcnd5k6jtqiyts-990908987831.asia-east1.run.app"
            val localUrl = "http://localhost:8080"

            androidx.compose.material3.FilterChip(
                selected = shareUrl == devUrl,
                onClick = { shareUrl = devUrl },
                label = { Text("Dev Server IP", style = MaterialTheme.typography.labelSmall) }
            )
            androidx.compose.material3.FilterChip(
                selected = shareUrl == preUrl,
                onClick = { shareUrl = preUrl },
                label = { Text("Preview Server", style = MaterialTheme.typography.labelSmall) }
            )
            androidx.compose.material3.FilterChip(
                selected = shareUrl == localUrl,
                onClick = { shareUrl = localUrl },
                label = { Text("Local / Custom IP", style = MaterialTheme.typography.labelSmall) }
            )
        }

        // Live Shareable URL Display + Quick Copy / Open
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = mayaTheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = mayaTheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = shareUrl,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily
                    ),
                    color = mayaTheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Maya AI App Link", shareUrl))
                        onShowBanner("App share link copied to clipboard!")
                    },
                    modifier = Modifier.testTag("copy_app_share_link_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy App Share Link",
                        tint = mayaTheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clipText = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                        if (!clipText.isNullOrBlank()) {
                            shareUrl = clipText.trim()
                            onShowBanner("Pasted link from clipboard!")
                        } else {
                            onShowBanner("Clipboard is empty.")
                        }
                    },
                    modifier = Modifier.testTag("paste_app_share_link_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = "Paste App Share Link",
                        tint = mayaTheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (!deviceControl.launchUrl(shareUrl)) {
                            onShowBanner("No browser found to open link.")
                        }
                    },
                    modifier = Modifier.testTag("open_app_browser_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = "Open App Link in Any Browser",
                        tint = mayaTheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Primary Row: Share Link + Install App Home Shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (!deviceControl.shareAppLink(shareUrl)) {
                        onShowBanner("Unable to open Android share sheet.")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = mayaTheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_app_link_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.share_app_link),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    deviceControl.pinAppHomeShortcut()
                        .onSuccess { onShowBanner(it) }
                        .onFailure { onShowBanner(it.localizedMessage ?: "Shortcut not supported.") }
                },
                colors = ButtonDefaults.buttonColors(containerColor = mayaTheme.secondary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("install_home_shortcut_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AddToHomeScreen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.install_home_shortcut),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Secondary Row: Install Browser Shortcut + Download Browser Shortcut (.html)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    deviceControl.pinBrowserWebShortcut(shareUrl)
                        .onSuccess { onShowBanner(it) }
                        .onFailure { onShowBanner(it.localizedMessage ?: "Browser shortcut not supported.") }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("install_browser_shortcut_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInBrowser,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Browser Shortcut",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = { saveShortcutHtmlLauncher.launch("Maya-AI-Shortcut.html") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("download_browser_shortcut_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Save .html Shortcut",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
