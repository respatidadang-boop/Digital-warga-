package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.KategoriPengumuman
import com.example.data.model.PengumumanEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.util.Formatters
import java.util.UUID

@Composable
fun PengumumanScreen(
    pengumumanList: List<PengumumanEntity>,
    isAdmin: Boolean,
    onSave: (PengumumanEntity) -> Unit,
    onTogglePin: (PengumumanEntity) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<PengumumanEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var detailItem by remember { mutableStateOf<PengumumanEntity?>(null) }
    var deletingItem by remember { mutableStateOf<PengumumanEntity?>(null) }

    val filtered = remember(pengumumanList, searchQuery, selectedCategory) {
        pengumumanList.filter { item ->
            val matchCat = selectedCategory == null || item.kategori == selectedCategory
            val matchSearch = searchQuery.isBlank() ||
                item.judul.contains(searchQuery, ignoreCase = true) ||
                item.isi.contains(searchQuery, ignoreCase = true)
            matchCat && matchSearch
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
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Cari pengumuman warga...") },
                    singleLine = true,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("search_pengumuman")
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
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Semua") }
                        )
                    }
                    items(KategoriPengumuman.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = if (selectedCategory == cat.name) null else cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Belum Ada Pengumuman",
                        subtitle = if (isAdmin) "Tambahkan info kegiatan atau pemberitahuan resmi untuk warga." else "Belum ada pengumuman pada kategori ini.",
                        actionLabel = if (isAdmin) "Buat Pengumuman" else null,
                        onAction = if (isAdmin) {
                            {
                                editingItem = null
                                showFormDialog = true
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val catLabel = runCatching { KategoriPengumuman.valueOf(item.kategori).label }.getOrDefault(item.kategori)
                    Card(
                        onClick = { detailItem = item },
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.dipin)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.surface
                        ),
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
                                StatusPill(catLabel, if (item.dipin) StatusTone.GREEN else StatusTone.BLUE)
                                Text(
                                    item.tanggal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(item.judul, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                item.isi,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Oleh: ${item.penulis}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (isAdmin) {
                                    Row {
                                        IconButton(onClick = { onTogglePin(item) }) {
                                            Icon(
                                                imageVector = if (item.dipin) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = "Sematkan Pengumuman",
                                                tint = if (item.dipin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingItem = item
                                            showFormDialog = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Pengumuman")
                                        }
                                        IconButton(onClick = { deletingItem = item }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Pengumuman", tint = MaterialTheme.colorScheme.error)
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
                    editingItem = null
                    showFormDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("fab_add_pengumuman")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Pengumuman")
            }
        }
    }

    detailItem?.let { item ->
        AlertDialog(
            onDismissRequest = { detailItem = null },
            title = { Text(item.judul) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "${item.tanggal} • ${item.penulis}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(item.isi, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailItem = null }) { Text("Tutup") }
            }
        )
    }

    if (showFormDialog) {
        PengumumanFormDialog(
            initial = editingItem,
            onDismiss = { showFormDialog = false },
            onSave = {
                onSave(it)
                showFormDialog = false
            }
        )
    }

    deletingItem?.let { item ->
        ConfirmDeleteDialog(
            title = "Hapus Pengumuman?",
            message = "Pengumuman '${item.judul}' akan dihapus permanen.",
            onDismiss = { deletingItem = null },
            onConfirm = {
                onDelete(item.id)
                deletingItem = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PengumumanFormDialog(
    initial: PengumumanEntity?,
    onDismiss: () -> Unit,
    onSave: (PengumumanEntity) -> Unit
) {
    var judul by remember { mutableStateOf(initial?.judul ?: "") }
    var isi by remember { mutableStateOf(initial?.isi ?: "") }
    var kategori by remember { mutableStateOf(initial?.kategori ?: KategoriPengumuman.UMUM.name) }
    var penulis by remember { mutableStateOf(initial?.penulis ?: "Pengurus RT/RW") }
    var tanggal by remember { mutableStateOf(initial?.tanggal ?: Formatters.todayIso()) }
    var dipin by remember { mutableStateOf(initial?.dipin ?: false) }
    var catExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Buat Pengumuman" else "Edit Pengumuman") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Pengumuman *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    val label = runCatching { KategoriPengumuman.valueOf(kategori).label }.getOrDefault(kategori)
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        KategoriPengumuman.entries.forEach { entry ->
                            DropdownMenuItem(
                                text = { Text(entry.label) },
                                onClick = {
                                    kategori = entry.name
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = isi,
                    onValueChange = { isi = it },
                    label = { Text("Isi Pengumuman *") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = penulis,
                    onValueChange = { penulis = it },
                    label = { Text("Penulis / Sumber") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tanggal,
                    onValueChange = { tanggal = it },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = dipin, onCheckedChange = { dipin = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Sematkan di paling atas", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = judul.isNotBlank() && isi.isNotBlank(),
                onClick = {
                    onSave(
                        PengumumanEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            judul = judul.trim(),
                            isi = isi.trim(),
                            kategori = kategori,
                            penulis = penulis.trim().ifBlank { "Pengurus RT/RW" },
                            tanggal = tanggal.trim().ifBlank { Formatters.todayIso() },
                            dipin = dipin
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
