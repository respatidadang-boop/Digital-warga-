package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.ui.components.AppLogoImage
import com.example.ui.components.DigitalSignaturePreviewCard
import java.util.UUID

@Composable
fun PengaturanScreen(
    settings: AppSettings,
    isAdmin: Boolean,
    onOpenAdminLogin: () -> Unit,
    onLogoutAdmin: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPickAppLogo: (Uri) -> Unit,
    onResetAppLogo: () -> Unit,
    onPickInstansiLogo: (Uri) -> Unit,
    onResetInstansiLogo: () -> Unit,
    onChangePin: (String, String) -> Boolean,
    onClearData: () -> Unit,
    onRestoreSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    var appName by remember { mutableStateOf(settings.appName) }
    var rtNum by remember { mutableStateOf(settings.rtNumber) }
    var rwNum by remember { mutableStateOf(settings.rwNumber) }
    var lingkungan by remember { mutableStateOf(settings.namaLingkungan) }
    var kelurahan by remember { mutableStateOf(settings.kelurahan) }
    var kecamatan by remember { mutableStateOf(settings.kecamatan) }
    var kota by remember { mutableStateOf(settings.kotaKabupaten) }
    var provinsi by remember { mutableStateOf(settings.provinsi) }
    var kodePos by remember { mutableStateOf(settings.kodePos) }
    var alamatSek by remember { mutableStateOf(settings.alamatSekretariat) }
    var telpSek by remember { mutableStateOf(settings.teleponSekretariat) }
    var emailSek by remember { mutableStateOf(settings.emailSekretariat) }

    var useManualKop by remember { mutableStateOf(settings.useManualKop) }
    var kop1 by remember { mutableStateOf(settings.kopBaris1) }
    var kop2 by remember { mutableStateOf(settings.kopBaris2) }
    var kop3 by remember { mutableStateOf(settings.kopBaris3) }
    var kopAlamat by remember { mutableStateOf(settings.kopAlamatManual) }
    var kopFooter by remember { mutableStateOf(settings.kopCatatanKaki) }

    var rtNama by remember { mutableStateOf(settings.ketuaRtNama) }
    var rtNip by remember { mutableStateOf(settings.ketuaRtNip) }
    var rtSigCode by remember { mutableStateOf(settings.ketuaRtSignatureCode) }
    var rtSigActive by remember { mutableStateOf(settings.ketuaRtSignatureActive) }

    var rwNama by remember { mutableStateOf(settings.ketuaRwNama) }
    var rwNip by remember { mutableStateOf(settings.ketuaRwNip) }
    var rwSigCode by remember { mutableStateOf(settings.ketuaRwSignatureCode) }
    var rwSigActive by remember { mutableStateOf(settings.ketuaRwSignatureActive) }

    var showChangePinDialog by remember { mutableStateOf(false) }
    var confirmClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        appName = settings.appName
        rtNum = settings.rtNumber
        rwNum = settings.rwNumber
        lingkungan = settings.namaLingkungan
        kelurahan = settings.kelurahan
        kecamatan = settings.kecamatan
        kota = settings.kotaKabupaten
        provinsi = settings.provinsi
        kodePos = settings.kodePos
        alamatSek = settings.alamatSekretariat
        telpSek = settings.teleponSekretariat
        emailSek = settings.emailSekretariat
        useManualKop = settings.useManualKop
        kop1 = settings.kopBaris1
        kop2 = settings.kopBaris2
        kop3 = settings.kopBaris3
        kopAlamat = settings.kopAlamatManual
        kopFooter = settings.kopCatatanKaki
        rtNama = settings.ketuaRtNama
        rtNip = settings.ketuaRtNip
        rtSigCode = settings.ketuaRtSignatureCode
        rtSigActive = settings.ketuaRtSignatureActive
        rwNama = settings.ketuaRwNama
        rwNip = settings.ketuaRwNip
        rwSigCode = settings.ketuaRwSignatureCode
        rwSigActive = settings.ketuaRwSignatureActive
    }

    val appLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickAppLogo(uri)
    }
    val instansiLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickInstansiLogo(uri)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
    ) {
        if (!isAdmin) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Akses Pengaturan Terbatas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Masuk sebagai Admin menggunakan PIN untuk mengubah nama/logo aplikasi, identitas wilayah, kop surat PDF, tanda tangan barcode RT/RW, atau PIN admin.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = onOpenAdminLogin) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Login Admin Sekarang")
                        }
                    }
                }
            }
        }

        // 1. Branding Aplikasi
        item {
            SettingsSectionCard(title = "1. Nama & Logo Aplikasi") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppLogoImage(logoPath = settings.appLogoPath, size = 60.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            enabled = isAdmin,
                            onClick = {
                                appLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unggah Logo Aplikasi")
                        }
                        if (settings.appLogoPath.isNotBlank() && isAdmin) {
                            TextButton(onClick = onResetAppLogo) {
                                Text("Kembalikan Logo Default")
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    enabled = isAdmin,
                    label = { Text("Nama Aplikasi (Header & Dokumen)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_app_name")
                )
            }
        }

        // 2. Identitas Wilayah RT/RW
        item {
            SettingsSectionCard(title = "2. Identitas Wilayah RT / RW") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rtNum, onValueChange = { rtNum = it }, enabled = isAdmin, label = { Text("No. RT") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rwNum, onValueChange = { rwNum = it }, enabled = isAdmin, label = { Text("No. RW") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = kodePos, onValueChange = { kodePos = it }, enabled = isAdmin, label = { Text("Kode Pos") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = lingkungan, onValueChange = { lingkungan = it }, enabled = isAdmin, label = { Text("Nama Perumahan / Kampung") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kelurahan, onValueChange = { kelurahan = it }, enabled = isAdmin, label = { Text("Kelurahan / Desa") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = kecamatan, onValueChange = { kecamatan = it }, enabled = isAdmin, label = { Text("Kecamatan") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kota, onValueChange = { kota = it }, enabled = isAdmin, label = { Text("Kota / Kabupaten") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = provinsi, onValueChange = { provinsi = it }, enabled = isAdmin, label = { Text("Provinsi") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = alamatSek, onValueChange = { alamatSek = it }, enabled = isAdmin, label = { Text("Alamat Sekretariat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = telpSek, onValueChange = { telpSek = it }, enabled = isAdmin, label = { Text("Telp / WA") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = emailSek, onValueChange = { emailSek = it }, enabled = isAdmin, label = { Text("Email") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }

        // 3. Kop Surat & Logo Instansi PDF
        item {
            val previewSettings = settings.copy(
                rtNumber = rtNum,
                rwNumber = rwNum,
                namaLingkungan = lingkungan,
                kelurahan = kelurahan,
                kecamatan = kecamatan,
                kotaKabupaten = kota,
                kodePos = kodePos,
                alamatSekretariat = alamatSek,
                teleponSekretariat = telpSek,
                useManualKop = useManualKop,
                kopBaris1 = kop1,
                kopBaris2 = kop2,
                kopBaris3 = kop3,
                kopAlamatManual = kopAlamat
            )
            SettingsSectionCard(title = "3. Kop Surat PDF & Logo Instansi") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppLogoImage(logoPath = settings.instansiLogoPath.ifBlank { settings.appLogoPath }, size = 56.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            enabled = isAdmin,
                            onClick = {
                                instansiLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unggah Logo Instansi PDF")
                        }
                        if (settings.instansiLogoPath.isNotBlank() && isAdmin) {
                            TextButton(onClick = onResetInstansiLogo) { Text("Reset Logo Instansi") }
                        }
                    }
                }

                // Live Kop Surat Preview
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(10.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        previewSettings.effectiveKopBaris1(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        previewSettings.effectiveKopBaris2(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        previewSettings.effectiveKopBaris3(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        previewSettings.effectiveKopAlamat(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(thickness = 2.dp, color = Color.Black)
                    Spacer(Modifier.height(2.dp))
                    HorizontalDivider(thickness = 0.8.dp, color = Color.Black)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ubah Kop Surat Secara Manual", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (useManualKop) "Menggunakan teks kop kustom di bawah" else "Otomatis mengikuti identitas wilayah RT/RW",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useManualKop,
                        enabled = isAdmin,
                        onCheckedChange = { useManualKop = it }
                    )
                }

                if (useManualKop) {
                    OutlinedTextField(value = kop1, onValueChange = { kop1 = it }, enabled = isAdmin, label = { Text("Kop Baris 1 (Pemda)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = kop2, onValueChange = { kop2 = it }, enabled = isAdmin, label = { Text("Kop Baris 2 (Kec/Kel)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = kop3, onValueChange = { kop3 = it }, enabled = isAdmin, label = { Text("Kop Baris 3 (RT/RW)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = kopAlamat, onValueChange = { kopAlamat = it }, enabled = isAdmin, label = { Text("Kop Alamat & Kontak") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = kopFooter, onValueChange = { kopFooter = it }, enabled = isAdmin, label = { Text("Catatan Kaki PDF") }, modifier = Modifier.fillMaxWidth())
            }
        }

        // 4. Tanda Tangan Barcode RT & RW
        item {
            SettingsSectionCard(title = "4. Generator Tanda Tangan Barcode RT & RW") {
                Text("Ketua RT", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = rtNama, onValueChange = { rtNama = it }, enabled = isAdmin, label = { Text("Nama Ketua RT") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rtNip, onValueChange = { rtNip = it }, enabled = isAdmin, label = { Text("ID / Registrasi Ketua RT") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aktifkan TTD Barcode RT", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = rtSigActive, enabled = isAdmin, onCheckedChange = { rtSigActive = it })
                }
                if (isAdmin) {
                    OutlinedButton(onClick = {
                        rtSigCode = "TTD-RT$rtNum-${UUID.randomUUID().toString().take(6).uppercase()}"
                    }) {
                        Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buat Ulang Barcode Ketua RT")
                    }
                }
                DigitalSignaturePreviewCard(
                    jabatan = "Ketua RT $rtNum",
                    nama = rtNama,
                    nip = rtNip,
                    signatureCode = rtSigCode,
                    isActive = rtSigActive,
                    settings = settings
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                Text("Ketua RW", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = rwNama, onValueChange = { rwNama = it }, enabled = isAdmin, label = { Text("Nama Ketua RW") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rwNip, onValueChange = { rwNip = it }, enabled = isAdmin, label = { Text("ID / Registrasi Ketua RW") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Aktifkan TTD Barcode RW", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = rwSigActive, enabled = isAdmin, onCheckedChange = { rwSigActive = it })
                }
                if (isAdmin) {
                    OutlinedButton(onClick = {
                        rwSigCode = "TTD-RW$rwNum-${UUID.randomUUID().toString().take(6).uppercase()}"
                    }) {
                        Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buat Ulang Barcode Ketua RW")
                    }
                }
                DigitalSignaturePreviewCard(
                    jabatan = "Ketua RW $rwNum",
                    nama = rwNama,
                    nip = rwNip,
                    signatureCode = rwSigCode,
                    isActive = rwSigActive,
                    settings = settings
                )
            }
        }

        // Save Button for Settings
        if (isAdmin) {
            item {
                Button(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                appName = appName.trim().ifBlank { "DIGITAL WARGA" },
                                rtNumber = rtNum.trim(),
                                rwNumber = rwNum.trim(),
                                namaLingkungan = lingkungan.trim(),
                                kelurahan = kelurahan.trim(),
                                kecamatan = kecamatan.trim(),
                                kotaKabupaten = kota.trim(),
                                provinsi = provinsi.trim(),
                                kodePos = kodePos.trim(),
                                alamatSekretariat = alamatSek.trim(),
                                teleponSekretariat = telpSek.trim(),
                                emailSekretariat = emailSek.trim(),
                                useManualKop = useManualKop,
                                kopBaris1 = kop1.trim(),
                                kopBaris2 = kop2.trim(),
                                kopBaris3 = kop3.trim(),
                                kopAlamatManual = kopAlamat.trim(),
                                kopCatatanKaki = kopFooter.trim(),
                                ketuaRtNama = rtNama.trim(),
                                ketuaRtNip = rtNip.trim(),
                                ketuaRtSignatureCode = rtSigCode,
                                ketuaRtSignatureActive = rtSigActive,
                                ketuaRwNama = rwNama.trim(),
                                ketuaRwNip = rwNip.trim(),
                                ketuaRwSignatureCode = rwSigCode,
                                ketuaRwSignatureActive = rwSigActive
                            )
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_save_settings")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan Semua Pengaturan Wilayah & TTD")
                }
            }

            // 5. Security & Data Management
            item {
                SettingsSectionCard(title = "5. Keamanan PIN & Manajemen Data") {
                    OutlinedButton(
                        onClick = { showChangePinDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ganti PIN Admin")
                    }
                    OutlinedButton(
                        onClick = onLogoutAdmin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Keluar dari Mode Admin")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onRestoreSample,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Data Contoh")
                        }
                        Button(
                            onClick = { confirmClearDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kosongkan")
                        }
                    }
                }
            }
        }
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onConfirm = { oldPin, newPin ->
                if (onChangePin(oldPin, newPin)) {
                    showChangePinDialog = false
                }
            }
        )
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            title = { Text("Kosongkan Semua Data?") },
            text = { Text("Seluruh data pengumuman, surat, kas, warga, pengaduan, dan pengurus lokal akan dikosongkan agar siap diisi data wilayah asli Anda.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onClearData()
                        confirmClearDialog = false
                    }
                ) {
                    Text("Ya, Kosongkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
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
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ganti PIN Admin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = oldPin,
                    onValueChange = { if (it.all { c -> c.isDigit() }) oldPin = it; error = null },
                    label = { Text("PIN Lama") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 10) newPin = it; error = null },
                    label = { Text("PIN Baru (min. 4 digit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 10) confirmPin = it; error = null },
                    label = { Text("Ulangi PIN Baru") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    newPin.length < 4 -> error = "PIN baru minimal 4 digit."
                    newPin != confirmPin -> error = "Konfirmasi PIN baru tidak cocok."
                    else -> onConfirm(oldPin, newPin)
                }
            }) {
                Text("Simpan PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
