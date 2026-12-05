package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.remote.DriveSpreadsheetFile
import com.example.data.remote.SpreadsheetSyncManager
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.Formatters

@Composable
fun GoogleSyncScreen(
    settings: AppSettings,
    accessToken: String?,
    driveFiles: List<DriveSpreadsheetFile>,
    isBusy: Boolean,
    onConnectGoogle: (Activity) -> Unit,
    onDisconnectGoogle: () -> Unit,
    onCreateSpreadsheet: () -> Unit,
    onConnectExisting: (String, String) -> Unit,
    onRefreshDriveList: () -> Unit,
    onPushSync: () -> Unit,
    onPullSync: () -> Unit,
    onExportCsv: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var manualSheetInput by remember { mutableStateOf(settings.spreadsheetId) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        // Google Account OAuth Card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (accessToken != null)
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (accessToken != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Koneksi Google Drive & Sheets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        StatusPill(
                            label = if (accessToken != null) "Terhubung" else "Belum Login",
                            tone = if (accessToken != null) StatusTone.GREEN else StatusTone.AMBER
                        )
                    }

                    if (settings.googleAccountEmail.isNotBlank()) {
                        Text(
                            "Akun: ${settings.googleAccountEmail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        "Database warga, kas, pengumuman, surat pengantar, pengaduan, kepengurusan, dan pengaturan disimpan dan disinkronkan langsung ke Google Spreadsheet di Google Drive Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = !isBusy && activity != null,
                            onClick = { activity?.let { onConnectGoogle(it) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_connect_google")
                        ) {
                            Text(if (accessToken == null) "Hubungkan Google" else "Perbarui Sesi")
                        }
                        if (accessToken != null) {
                            OutlinedButton(onClick = onDisconnectGoogle) {
                                Text("Putuskan")
                            }
                        }
                    }
                }
            }
        }

        // Create or Sync Spreadsheet Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Spreadsheet Database RT/RW", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    if (settings.spreadsheetId.isNotBlank()) {
                        Text(
                            settings.spreadsheetName.ifBlank { "Spreadsheet DIGITAL WARGA" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "ID: ${settings.spreadsheetId}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Sinkronisasi terakhir: ${Formatters.formatTimestamp(settings.lastSyncTimestamp)}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                enabled = !isBusy && accessToken != null,
                                onClick = onPushSync,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kirim ke Sheets")
                            }
                            FilledTonalButton(
                                enabled = !isBusy && accessToken != null,
                                onClick = onPullSync,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tarik Data")
                            }
                        }

                        if (settings.spreadsheetUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settings.spreadsheetUrl)))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buka di Google Sheets")
                            }
                        }
                        HorizontalDivider()
                    }

                    Button(
                        enabled = !isBusy && accessToken != null,
                        onClick = onCreateSpreadsheet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_create_spreadsheet")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buat Spreadsheet DIGITAL WARGA Baru (7 Tab)")
                    }

                    OutlinedTextField(
                        value = manualSheetInput,
                        onValueChange = { manualSheetInput = it },
                        label = { Text("Atau Tempel URL / ID Spreadsheet yang Ada") },
                        singleLine = true,
                        trailingIcon = {
                            TextButton(
                                enabled = accessToken != null && manualSheetInput.isNotBlank(),
                                onClick = { onConnectExisting(manualSheetInput, "Spreadsheet Tertaut") }
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = "Tautkan")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (accessToken != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Spreadsheet di Google Drive Anda", style = MaterialTheme.typography.titleSmall)
                            IconButtonAction(onClick = onRefreshDriveList)
                        }
                        driveFiles.take(6).forEach { f ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        manualSheetInput = f.id
                                        onConnectExisting(f.id, f.name)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(f.id, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                                }
                                Text("Pilih", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Schema & Offline CSV Export Section
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    "Struktur 7 Sheet Database & Ekspor CSV",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Gunakan ekspor CSV jika ingin membuka atau mengimpor tiap tabel secara manual ke Google Sheets / Excel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(SpreadsheetSyncManager.ALL_SCHEMAS) { schema ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sheet: ${schema.sheetName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(schema.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = { onExportCsv(schema.sheetName) }) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV")
                        }
                    }
                    Text(
                        "Kolom: ${schema.columns.joinToString(" | ")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun IconButtonAction(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang daftar Drive", modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Muat Ulang")
    }
}
