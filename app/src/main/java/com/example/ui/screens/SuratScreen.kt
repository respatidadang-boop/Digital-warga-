package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.PenandatanganSurat
import com.example.data.model.StatusSurat
import com.example.data.model.SuratPengantarEntity
import com.example.data.model.WargaEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.Formatters
import com.example.util.QrBarcodeGenerator
import java.util.UUID

private val JENIS_SURAT_OPTIONS = listOf(
    "Surat Pengantar KTP / KK",
    "Surat Keterangan Domisili",
    "Surat Keterangan Usaha (SKU)",
    "Surat Keterangan Tidak Mampu (SKTM)",
    "Surat Pengantar Nikah (N1-N4)",
    "Surat Keterangan Kelahiran / Kematian",
    "Surat Keterangan Pindah / Datang",
    "Surat Pengantar Keperluan Khusus"
)

@Composable
fun SuratScreen(
    suratList: List<SuratPengantarEntity>,
    wargaList: List<WargaEntity>,
    settings: AppSettings,
    isAdmin: Boolean,
    onSaveSurat: (SuratPengantarEntity) -> Unit,
    onApproveSurat: (SuratPengantarEntity, String, String) -> Unit,
    onUpdateStatus: (SuratPengantarEntity, StatusSurat, String) -> Unit,
    onDeleteSurat: (String) -> Unit,
    onGeneratePdf: (SuratPengantarEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editingSurat by remember { mutableStateOf<SuratPengantarEntity?>(null) }
    var approvingSurat by remember { mutableStateOf<SuratPengantarEntity?>(null) }
    var rejectingSurat by remember { mutableStateOf<SuratPengantarEntity?>(null) }
    var qrPreviewSurat by remember { mutableStateOf<SuratPengantarEntity?>(null) }
    var deletingSurat by remember { mutableStateOf<SuratPengantarEntity?>(null) }

    val filtered = remember(suratList, search, filterStatus) {
        suratList.filter { s ->
            val matchStatus = filterStatus == null || s.status == filterStatus
            val matchText = search.isBlank() ||
                s.namaPemohon.contains(search, true) ||
                s.jenisSurat.contains(search, true) ||
                s.nomorSurat.contains(search, true) ||
                s.nik.contains(search, true)
            matchStatus && matchText
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Cari nama pemohon, NIK, atau no. surat...") },
                    singleLine = true,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text("Semua (${suratList.size})") }
                        )
                    }
                    items(StatusSurat.entries) { st ->
                        FilterChip(
                            selected = filterStatus == st.name,
                            onClick = { filterStatus = if (filterStatus == st.name) null else st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Belum Ada Pengajuan Surat",
                        subtitle = "Warga dapat mengajukan surat pengantar KTP, Domisili, SKU, SKTM, dan lainnya. Surat yang disetujui otomatis menghasilkan PDF berkop & QR Code.",
                        actionLabel = "Ajukan Surat Pengantar",
                        onAction = {
                            editingSurat = null
                            showForm = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { surat ->
                    val statusEnum = runCatching { StatusSurat.valueOf(surat.status) }.getOrDefault(StatusSurat.MENUNGGU)
                    val tone = when (statusEnum) {
                        StatusSurat.DISETUJUI -> StatusTone.GREEN
                        StatusSurat.DIPROSES -> StatusTone.BLUE
                        StatusSurat.MENUNGGU -> StatusTone.AMBER
                        StatusSurat.DITOLAK -> StatusTone.RED
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatusPill(statusEnum.label, tone)
                                Text(
                                    surat.tanggalPengajuan,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(surat.jenisSurat, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (surat.nomorSurat.isNotBlank()) {
                                Text(
                                    "No: ${surat.nomorSurat}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                "${surat.namaPemohon} • NIK: ${surat.nik}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Keperluan: ${surat.keperluan}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (surat.catatanAdmin.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Catatan Pengurus: ${surat.catatanAdmin}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (statusEnum == StatusSurat.DISETUJUI) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { onGeneratePdf(surat) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("btn_pdf_${surat.id}")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Cetak PDF Ber-QR")
                                    }
                                    OutlinedButton(onClick = { qrPreviewSurat = surat }) {
                                        Icon(Icons.Filled.QrCode2, contentDescription = "Lihat QR Verifikasi")
                                    }
                                }
                            }

                            if (isAdmin) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (statusEnum != StatusSurat.DISETUJUI) {
                                        Button(
                                            onClick = { approvingSurat = surat },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Setujui & PDF")
                                        }
                                        OutlinedButton(
                                            onClick = { rejectingSurat = surat }
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Tolak")
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                    IconButton(onClick = {
                                        editingSurat = surat
                                        showForm = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Surat")
                                    }
                                    IconButton(onClick = { deletingSurat = surat }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus Surat", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingSurat = null
                showForm = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_add_surat")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Ajukan Surat Pengantar")
        }
    }

    if (showForm) {
        SuratFormDialog(
            initial = editingSurat,
            wargaList = wargaList,
            onDismiss = { showForm = false },
            onSave = {
                onSaveSurat(it)
                showForm = false
            }
        )
    }

    approvingSurat?.let { surat ->
        ApproveSuratDialog(
            surat = surat,
            settings = settings,
            onDismiss = { approvingSurat = null },
            onApprove = { penandatangan, catatan ->
                onApproveSurat(surat, penandatangan, catatan)
                approvingSurat = null
            }
        )
    }

    rejectingSurat?.let { surat ->
        var reason by remember { mutableStateOf(surat.catatanAdmin) }
        AlertDialog(
            onDismissRequest = { rejectingSurat = null },
            title = { Text("Tolak Pengajuan Surat") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan Penolakan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateStatus(surat, StatusSurat.DITOLAK, reason.ifBlank { "Berkas belum lengkap." })
                    rejectingSurat = null
                }) {
                    Text("Tolak Surat")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingSurat = null }) { Text("Batal") }
            }
        )
    }

    qrPreviewSurat?.let { surat ->
        val payload = remember(surat, settings) { QrBarcodeGenerator.buildSuratVerificationPayload(surat, settings) }
        val bmp = remember(payload) { QrBarcodeGenerator.generateQrBitmap(payload, 360) }
        AlertDialog(
            onDismissRequest = { qrPreviewSurat = null },
            title = { Text("QR Code Verifikasi Surat") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR Verifikasi",
                            modifier = Modifier
                                .size(210.dp)
                                .padding(10.dp)
                        )
                    }
                    Text(
                        surat.nomorSurat,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Kode Validasi: ${surat.kodeVerifikasi}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { qrPreviewSurat = null }) { Text("Tutup") }
            }
        )
    }

    deletingSurat?.let { surat ->
        ConfirmDeleteDialog(
            title = "Hapus Pengajuan Surat?",
            message = "Data surat atas nama '${surat.namaPemohon}' akan dihapus.",
            onDismiss = { deletingSurat = null },
            onConfirm = {
                onDeleteSurat(surat.id)
                deletingSurat = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuratFormDialog(
    initial: SuratPengantarEntity?,
    wargaList: List<WargaEntity>,
    onDismiss: () -> Unit,
    onSave: (SuratPengantarEntity) -> Unit
) {
    var nama by remember { mutableStateOf(initial?.namaPemohon ?: "") }
    var nik by remember { mutableStateOf(initial?.nik ?: "") }
    var noKk by remember { mutableStateOf(initial?.noKk ?: "") }
    var tempatLahir by remember { mutableStateOf(initial?.tempatLahir ?: "") }
    var tglLahir by remember { mutableStateOf(initial?.tanggalLahir ?: "") }
    var jk by remember { mutableStateOf(initial?.jenisKelamin ?: "Laki-laki") }
    var agama by remember { mutableStateOf(initial?.agama ?: "Islam") }
    var pekerjaan by remember { mutableStateOf(initial?.pekerjaan ?: "") }
    var alamat by remember { mutableStateOf(initial?.alamat ?: "") }
    var noHp by remember { mutableStateOf(initial?.noHp ?: "") }
    var jenisSurat by remember { mutableStateOf(initial?.jenisSurat ?: JENIS_SURAT_OPTIONS[1]) }
    var keperluan by remember { mutableStateOf(initial?.keperluan ?: "") }
    var jenisExpanded by remember { mutableStateOf(false) }
    var wargaExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Ajukan Surat Pengantar" else "Edit Surat Pengantar") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (wargaList.isNotEmpty() && initial == null) {
                    ExposedDropdownMenuBox(
                        expanded = wargaExpanded,
                        onExpandedChange = { wargaExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = "Isi otomatis dari Database Warga...",
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = { Icon(Icons.Filled.PersonSearch, contentDescription = null) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = wargaExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = wargaExpanded, onDismissRequest = { wargaExpanded = false }) {
                            wargaList.forEach { w ->
                                DropdownMenuItem(
                                    text = { Text("${w.namaLengkap} (${w.blokRumah})") },
                                    onClick = {
                                        nama = w.namaLengkap
                                        nik = w.nik
                                        noKk = w.noKk
                                        tempatLahir = w.tempatLahir
                                        tglLahir = w.tanggalLahir
                                        jk = w.jenisKelamin
                                        agama = w.agama
                                        pekerjaan = w.pekerjaan
                                        alamat = w.blokRumah
                                        noHp = w.noHp
                                        wargaExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = jenisExpanded,
                    onExpandedChange = { jenisExpanded = it }
                ) {
                    OutlinedTextField(
                        value = jenisSurat,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jenis Surat") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = jenisExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = jenisExpanded, onDismissRequest = { jenisExpanded = false }) {
                        JENIS_SURAT_OPTIONS.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt) },
                                onClick = {
                                    jenisSurat = opt
                                    jenisExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nik, onValueChange = { nik = it }, label = { Text("NIK (16 Digit) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = noKk, onValueChange = { noKk = it }, label = { Text("Nomor KK") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tempatLahir, onValueChange = { tempatLahir = it }, label = { Text("Tempat Lahir") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = tglLahir, onValueChange = { tglLahir = it }, label = { Text("Tgl Lahir") }, placeholder = { Text("DD-MM-YYYY") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = jk, onValueChange = { jk = it }, label = { Text("Jenis Kelamin") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = agama, onValueChange = { agama = it }, label = { Text("Agama") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = pekerjaan, onValueChange = { pekerjaan = it }, label = { Text("Pekerjaan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat / Blok Rumah *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keperluan, onValueChange = { keperluan = it }, label = { Text("Keperluan Detail *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = nama.isNotBlank() && nik.isNotBlank() && keperluan.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: SuratPengantarEntity(
                            namaPemohon = nama,
                            nik = nik,
                            noKk = noKk,
                            tempatLahir = tempatLahir,
                            tanggalLahir = tglLahir,
                            pekerjaan = pekerjaan,
                            alamat = alamat,
                            noHp = noHp,
                            jenisSurat = jenisSurat,
                            keperluan = keperluan,
                            tanggalPengajuan = Formatters.todayIso()
                        )).copy(
                            namaPemohon = nama.trim(),
                            nik = nik.trim(),
                            noKk = noKk.trim(),
                            tempatLahir = tempatLahir.trim(),
                            tanggalLahir = tglLahir.trim(),
                            jenisKelamin = jk.trim(),
                            agama = agama.trim(),
                            pekerjaan = pekerjaan.trim(),
                            alamat = alamat.trim(),
                            noHp = noHp.trim(),
                            jenisSurat = jenisSurat,
                            keperluan = keperluan.trim()
                        )
                    )
                }
            ) {
                Text("Kirim Pengajuan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ApproveSuratDialog(
    surat: SuratPengantarEntity,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onApprove: (String, String) -> Unit
) {
    var selectedSigner by remember { mutableStateOf(surat.penandatangan.ifBlank { PenandatanganSurat.KETUA_RT.name }) }
    var catatan by remember { mutableStateOf(surat.catatanAdmin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setujui & Buat PDF Ber-QR") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pilih penandatangan barcode digital untuk ${surat.jenisSurat} (${surat.namaPemohon}):",
                    style = MaterialTheme.typography.bodyMedium
                )
                PenandatanganSurat.entries.forEach { role ->
                    val detail = when (role) {
                        PenandatanganSurat.KETUA_RT -> "${role.label} (${settings.ketuaRtNama})"
                        PenandatanganSurat.KETUA_RW -> "${role.label} (${settings.ketuaRwNama})"
                        PenandatanganSurat.KEDUANYA -> "${role.label} (Tanda Tangan Ganda)"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedSigner == role.name,
                            onClick = { selectedSigner = role.name }
                        )
                        Text(detail, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan Admin (Opsional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onApprove(selectedSigner, catatan.trim()) }) {
                Text("Setujui & Cetak PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
