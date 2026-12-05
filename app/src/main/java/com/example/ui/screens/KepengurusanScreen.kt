package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PengurusEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import java.io.File
import java.util.UUID

@Composable
fun KepengurusanScreen(
    pengurusList: List<PengurusEntity>,
    isAdmin: Boolean,
    onSave: (PengurusEntity) -> Unit,
    onDelete: (String) -> Unit,
    onPickImage: (Uri, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PengurusEntity?>(null) }
    var deleting by remember { mutableStateOf<PengurusEntity?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            if (pengurusList.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Struktur Pengurus Kosong",
                        subtitle = "Tambahkan Ketua RW, Ketua RT, Sekretaris, Bendahara, dan seksi-seksi lingkungan.",
                        actionLabel = if (isAdmin) "Tambah Pengurus" else null,
                        onAction = if (isAdmin) {
                            {
                                editing = null
                                showForm = true
                            }
                        } else null
                    )
                }
            } else {
                items(pengurusList, key = { it.id }) { p ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            val fotoFile = remember(p.fotoPath) { p.fotoPath.takeIf { it.isNotBlank() }?.let { File(it) } }
                            if (fotoFile != null && fotoFile.exists()) {
                                AsyncImage(
                                    model = fotoFile,
                                    contentDescription = p.nama,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Text(
                                        p.nama.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(p.jabatan, if (p.bisaTandaTangan) StatusTone.GREEN else StatusTone.BLUE)
                                    if (p.bisaTandaTangan) {
                                        StatusPill("TTD Resmi", StatusTone.AMBER)
                                    }
                                }
                                Text(p.nama, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Periode ${p.periode} • ${p.alamat}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (p.noHp.isNotBlank()) {
                                    Text(p.noHp, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (p.noHp.isNotBlank()) {
                                    IconButton(onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${p.noHp}"))
                                        runCatching { context.startActivity(intent) }
                                    }) {
                                        Icon(Icons.Filled.Call, contentDescription = "Hubungi ${p.nama}", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (isAdmin) {
                                    Row {
                                        IconButton(onClick = {
                                            editing = p
                                            showForm = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Pengurus", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleting = p }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Pengurus", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin) {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showForm = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("fab_add_pengurus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Pengurus")
            }
        }
    }

    if (showForm) {
        PengurusFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onPickImage = onPickImage,
            onSave = {
                onSave(it)
                showForm = false
            }
        )
    }

    deleting?.let { p ->
        ConfirmDeleteDialog(
            title = "Hapus Pengurus?",
            message = "Data pengurus '${p.nama}' (${p.jabatan}) akan dihapus.",
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(p.id)
                deleting = null
            }
        )
    }
}

@Composable
private fun PengurusFormDialog(
    initial: PengurusEntity?,
    onDismiss: () -> Unit,
    onPickImage: (Uri, (String) -> Unit) -> Unit,
    onSave: (PengurusEntity) -> Unit
) {
    var nama by remember { mutableStateOf(initial?.nama ?: "") }
    var jabatan by remember { mutableStateOf(initial?.jabatan ?: "") }
    var periode by remember { mutableStateOf(initial?.periode ?: "2024 - 2029") }
    var noHp by remember { mutableStateOf(initial?.noHp ?: "") }
    var alamat by remember { mutableStateOf(initial?.alamat ?: "") }
    var urutanText by remember { mutableStateOf((initial?.urutan ?: 1).toString()) }
    var bisaTtd by remember { mutableStateOf(initial?.bisaTandaTangan ?: false) }
    var fotoPath by remember { mutableStateOf(initial?.fotoPath ?: "") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri) { saved -> fotoPath = saved }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Pengurus" else "Edit Pengurus") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = jabatan, onValueChange = { jabatan = it }, label = { Text("Jabatan (mis. Ketua RT 003) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = periode, onValueChange = { periode = it }, label = { Text("Periode Jabatan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text("Alamat / Blok") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = urutanText,
                    onValueChange = { if (it.all { c -> c.isDigit() }) urutanText = it },
                    label = { Text("Urutan Tampil") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bisaTtd, onCheckedChange = { bisaTtd = it })
                    Text("Penandatangan Surat Resmi RT/RW", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (fotoPath.isBlank()) "Pilih Foto Profil" else "Foto Dipilih (Ubah)")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = nama.isNotBlank() && jabatan.isNotBlank(),
                onClick = {
                    onSave(
                        PengurusEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            nama = nama.trim(),
                            jabatan = jabatan.trim(),
                            periode = periode.trim().ifBlank { "2024 - 2029" },
                            noHp = noHp.trim(),
                            alamat = alamat.trim(),
                            fotoPath = fotoPath,
                            bisaTandaTangan = bisaTtd,
                            urutan = urutanText.toIntOrNull() ?: 1
                        )
                    )
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
