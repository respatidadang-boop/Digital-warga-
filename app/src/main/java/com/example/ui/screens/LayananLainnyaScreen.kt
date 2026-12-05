package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.ui.components.AppLogoImage
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.navigation.AppRoute

private data class MenuEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null,
    val onClick: () -> Unit
)

@Composable
fun LayananLainnyaScreen(
    settings: AppSettings,
    isAdmin: Boolean,
    onNavigate: (AppRoute) -> Unit,
    onOpenAdminLogin: () -> Unit,
    onLogoutAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        MenuEntry(
            title = "Database Warga",
            subtitle = "Data kepala keluarga, NIK, blok rumah & status hunian",
            icon = Icons.Filled.People,
            onClick = { onNavigate(AppRoute.DataWarga) }
        ),
        MenuEntry(
            title = "Pengaduan & Aspirasi Warga",
            subtitle = "Lapor keluhan fasilitas, usulan, dan pantau tindak lanjut",
            icon = Icons.Filled.Feedback,
            onClick = { onNavigate(AppRoute.Pengaduan) }
        ),
        MenuEntry(
            title = "Kepengurusan RT / RW",
            subtitle = "Struktur organisasi pengurus & kontak darurat",
            icon = Icons.Filled.Groups,
            onClick = { onNavigate(AppRoute.Kepengurusan) }
        ),
        MenuEntry(
            title = "Google Drive & Spreadsheet",
            subtitle = if (settings.spreadsheetId.isBlank()) "Buat otomatis & sinkronkan 7 sheet database" else "Terhubung: ${settings.spreadsheetName}",
            icon = Icons.Filled.CloudSync,
            badge = if (settings.spreadsheetId.isNotBlank()) "Aktif" else null,
            onClick = { onNavigate(AppRoute.GoogleSync) }
        ),
        MenuEntry(
            title = "Pengaturan Aplikasi & Kop Surat",
            subtitle = "Nama aplikasi, logo instansi, wilayah, TTD barcode & ganti PIN",
            icon = Icons.Filled.Settings,
            onClick = { onNavigate(AppRoute.Pengaturan) }
        )
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    AppLogoImage(logoPath = settings.appLogoPath, size = 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(settings.appName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "RT ${settings.rtNumber} / RW ${settings.rwNumber} • ${settings.namaLingkungan}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (isAdmin) "Admin" else "Warga",
                        tone = if (isAdmin) StatusTone.GREEN else StatusTone.BLUE
                    )
                }
            }
        }

        item {
            Card(
                onClick = { if (isAdmin) onLogoutAdmin() else onOpenAdminLogin() },
                colors = CardDefaults.cardColors(
                    containerColor = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = if (isAdmin) Icons.Filled.LockOpen else Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdmin) "Keluar dari Mode Admin" else "Login Admin (PIN)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAdmin) "Kembali ke tampilan standar warga" else "Aktifkan akses penuh tambah, edit, hapus, & setujui surat PDF",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        items(entries) { entry ->
            Card(
                onClick = entry.onClick,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(entry.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (entry.badge != null) {
                                StatusPill(entry.badge, StatusTone.GREEN)
                            }
                        }
                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
    }
}
