package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PengaduanEntity
import com.example.data.model.StatusPengaduan
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.util.Formatters
import java.io.File
import java.util.UUID

private val KATEGORI_PENGADUAN = listOf("Infrastruktur & Jalan", "Kebersihan & Sampah", "Keamanan", "Penerangan Jalan", "Sosial & Lingkungan", "Aspirasi Warga")

@Composable
fun PengaduanScreen(
    pengaduanList: List<PengaduanEntity>,
    isAdmin: Boolean,
    onSave: (PengaduanEntity) -> Unit,
    onDelete: (String) -> Unit,
    onPickImage: (Uri, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterStatus by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PengaduanEntity?>(null) }
    var responding by remember { mutableStateOf<PengaduanEntity?>(null) }
    var deleting by remember { mutableStateOf<PengaduanEntity?>(null) }

    val filtered = remember(pengaduanList, filterStatus) {
        if (filterStatus == null) pengaduanList else pengaduanList.filter { it.status == filterStatus }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    item {
                        FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text("Semua") })
                    }
                    items(StatusPengaduan.entries) { st ->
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
                        title = "Belum Ada Pengaduan / Aspirasi",
                        subtitle = "Sampaikan laporan kendala lingkungan atau usulan perbaikan kepada pengurus RT/RW.",
                        actionLabel = "Kirim Pengaduan / Aspirasi",
                        onAction = {
                            editing = null
                            showForm = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val statusEnum = runCatching { StatusPengaduan.valueOf(item.status) }.getOrDefault(StatusPengaduan.DITERIMA)
                    val tone = when (statusEnum) {
                        StatusPengaduan.SELESAI -> StatusTone.GREEN
                        StatusPengaduan.DIKERJAKAN -> StatusTone.BLUE
                        StatusPengaduan.DITINJAU -> StatusTone.AMBER
                        StatusPengaduan.DITERIMA -> StatusTone.AMBER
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
                                Text(item.tanggal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(item.judul, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${item.kategori} • ${item.lokasi}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(item.deskripsi, style = MaterialTheme.typography.bodyMedium)

                            val photoFile = remember(item.fotoPath) { item.fotoPath.takeIf { it.isNotBlank() }?.let { File(it) } }
                            if (photoFile != null && photoFile.exists()) {
                                AsyncImage(
                                    model = photoFile,
                                    contentDescription = "Foto Pengaduan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Text(
                                "Pelapor: ${if (item.anonim) "Warga (Anonim)" else item.namaPelapor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (item.tanggapanAdmin.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Tanggapan Pengurus:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(item.tanggapanAdmin, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (isAdmin) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { responding = item },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Tanggapi & Status")
                                    }
                                    IconButton(onClick = {
                                        editing = item
                                        showForm = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Pengaduan")
                                    }
                                    IconButton(onClick = { deleting = item }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus Pengaduan", tint = MaterialTheme.colorScheme.error)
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
                editing = null
                showForm = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_add_pengaduan")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Kirim Pengaduan")
        }
    }

    if (showForm) {
        PengaduanFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onPickImage = onPickImage,
            onSave = {
                onSave(it)
                showForm = false
            }
        )
    }

    responding?.let { item ->
        RespondPengaduanDialog(
            item = item,
            onDismiss = { responding = null },
            onSave = { updated ->
                onSave(updated)
                responding = null
            }
        )
    }

    deleting?.let { item ->
        ConfirmDeleteDialog(
            title = "Hapus Laporan?",
            message = "Pengaduan '${item.judul}' akan dihapus.",
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(item.id)
                deleting = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PengaduanFormDialog(
    initial: PengaduanEntity?,
    onDismiss: () -> Unit,
    onPickImage: (Uri, (String) -> Unit) -> Unit,
    onSave: (PengaduanEntity) -> Unit
) {
    var judul by remember { mutableStateOf(initial?.judul ?: "") }
    var kategori by remember { mutableStateOf(initial?.kategori ?: KATEGORI_PENGADUAN[0]) }
    var lokasi by remember { mutableStateOf(initial?.lokasi ?: "") }
    var deskripsi by remember { mutableStateOf(initial?.deskripsi ?: "") }
    var pelapor by remember { mutableStateOf(initial?.namaPelapor ?: "") }
    var anonim by remember { mutableStateOf(initial?.anonim ?: false) }
    var fotoPath by remember { mutableStateOf(initial?.fotoPath ?: "") }
    var katExpanded by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri) { saved -> fotoPath = saved }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Kirim Pengaduan / Aspirasi" else "Edit Pengaduan") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = judul, onValueChange = { judul = it }, label = { Text("Judul Laporan *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ExposedDropdownMenuBox(expanded = katExpanded, onExpandedChange = { katExpanded = it }) {
                    OutlinedTextField(
                        value = kategori,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = katExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = katExpanded, onDismissRequest = { katExpanded = false }) {
                        KATEGORI_PENGADUAN.forEach { opt ->
                            DropdownMenuItem(text = { Text(opt) }, onClick = {
                                kategori = opt
                                katExpanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(value = lokasi, onValueChange = { lokasi = it }, label = { Text("Lokasi Kejadian *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deskripsi, onValueChange = { deskripsi = it }, label = { Text("Deskripsi / Aspirasi Detail *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                if (!anonim) {
                    OutlinedTextField(value = pelapor, onValueChange = { pelapor = it }, label = { Text("Nama Pelapor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = anonim, onCheckedChange = { anonim = it })
                    Text("Kirim sebagai Anonim", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (fotoPath.isBlank()) "Lampirkan Foto (Opsional)" else "Foto Terlampir (Ubah)")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = judul.isNotBlank() && lokasi.isNotBlank() && deskripsi.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: PengaduanEntity(
                            judul = judul,
                            kategori = kategori,
                            lokasi = lokasi,
                            deskripsi = deskripsi,
                            namaPelapor = pelapor,
                            tanggal = Formatters.todayIso()
                        )).copy(
                            judul = judul.trim(),
                            kategori = kategori,
                            lokasi = lokasi.trim(),
                            deskripsi = deskripsi.trim(),
                            namaPelapor = if (anonim) "Warga Anonim" else pelapor.trim().ifBlank { "Warga" },
                            anonim = anonim,
                            fotoPath = fotoPath
                        )
                    )
                }
            ) {
                Text("Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RespondPengaduanDialog(
    item: PengaduanEntity,
    onDismiss: () -> Unit,
    onSave: (PengaduanEntity) -> Unit
) {
    var status by remember { mutableStateOf(item.status) }
    var tanggapan by remember { mutableStateOf(item.tanggapanAdmin) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tindak Lanjut Pengaduan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    val label = runCatching { StatusPengaduan.valueOf(status).label }.getOrDefault(status)
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status Penanganan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        StatusPengaduan.entries.forEach { st ->
                            DropdownMenuItem(text = { Text(st.label) }, onClick = {
                                status = st.name
                                expanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(
                    value = tanggapan,
                    onValueChange = { tanggapan = it },
                    label = { Text("Tanggapan Resmi Pengurus") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(item.copy(status = status, tanggapanAdmin = tanggapan.trim())) }) {
                Text("Simpan Tanggapan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
