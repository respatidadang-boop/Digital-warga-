package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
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
import com.example.data.model.StatusHunian
import com.example.data.model.StatusWarga
import com.example.data.model.WargaEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.UUID

@Composable
fun WargaScreen(
    wargaList: List<WargaEntity>,
    isAdmin: Boolean,
    onSave: (WargaEntity) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var filterHunian by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WargaEntity?>(null) }
    var detail by remember { mutableStateOf<WargaEntity?>(null) }
    var deleting by remember { mutableStateOf<WargaEntity?>(null) }

    val filtered = remember(wargaList, search, filterHunian) {
        wargaList.filter { w ->
            val matchH = filterHunian == null || w.statusHunian == filterHunian
            val matchQ = search.isBlank() ||
                w.namaLengkap.contains(search, true) ||
                w.blokRumah.contains(search, true) ||
                w.nik.contains(search, true) ||
                w.noKk.contains(search, true)
            matchH && matchQ
        }
    }

    val totalKk = remember(wargaList) { wargaList.map { it.noKk }.filter { it.isNotBlank() }.distinct().size }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    StatBox("Total Jiwa", "${wargaList.size}", Modifier.weight(1f))
                    StatBox("Total KK", "$totalKk", Modifier.weight(1f))
                    StatBox("Aktif", "${wargaList.count { it.statusAktif == StatusWarga.AKTIF.name }}", Modifier.weight(1f))
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Cari nama, blok rumah, NIK, atau KK...") },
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
                        FilterChip(selected = filterHunian == null, onClick = { filterHunian = null }, label = { Text("Semua") })
                    }
                    items(StatusHunian.entries) { st ->
                        FilterChip(
                            selected = filterHunian == st.name,
                            onClick = { filterHunian = if (filterHunian == st.name) null else st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Data Warga Kosong",
                        subtitle = "Tambahkan data warga & kepala keluarga agar administrasi surat pengantar dan iuran lebih cepat.",
                        actionLabel = if (isAdmin) "Tambah Warga" else null,
                        onAction = if (isAdmin) {
                            {
                                editing = null
                                showForm = true
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { w ->
                    val hunianLabel = runCatching { StatusHunian.valueOf(w.statusHunian).label }.getOrDefault(w.statusHunian)
                    Card(
                        onClick = { detail = w },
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(w.namaLengkap, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                StatusPill(
                                    label = hunianLabel,
                                    tone = if (w.statusHunian == StatusHunian.PEMILIK.name) StatusTone.GREEN else StatusTone.AMBER
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${w.blokRumah} • ${w.statusKeluarga}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "NIK: ${if (isAdmin) w.nik else maskNik(w.nik)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (w.noHp.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(w.noHp, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (isAdmin) {
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = {
                                        editing = w
                                        showForm = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Warga")
                                    }
                                    IconButton(onClick = { deleting = w }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus Warga", tint = MaterialTheme.colorScheme.error)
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
                    .testTag("fab_add_warga")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Data Warga")
            }
        }
    }

    detail?.let { w ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(w.namaLengkap) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("NIK: ${if (isAdmin) w.nik else maskNik(w.nik)}", style = MaterialTheme.typography.bodyMedium)
                    Text("No. KK: ${if (isAdmin) w.noKk else maskNik(w.noKk)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Blok / Alamat: ${w.blokRumah}", style = MaterialTheme.typography.bodyMedium)
                    Text("Status Keluarga: ${w.statusKeluarga}", style = MaterialTheme.typography.bodyMedium)
                    Text("Tempat / Tgl Lahir: ${w.tempatLahir}, ${w.tanggalLahir}", style = MaterialTheme.typography.bodyMedium)
                    Text("Jenis Kelamin / Agama: ${w.jenisKelamin} / ${w.agama}", style = MaterialTheme.typography.bodyMedium)
                    Text("Pekerjaan: ${w.pekerjaan}", style = MaterialTheme.typography.bodyMedium)
                    Text("No. HP: ${w.noHp}", style = MaterialTheme.typography.bodyMedium)
                    Text("Status Aktif: ${w.statusAktif}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { detail = null }) { Text("Tutup") }
            }
        )
    }

    if (showForm) {
        WargaFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = {
                onSave(it)
                showForm = false
            }
        )
    }

    deleting?.let { w ->
        ConfirmDeleteDialog(
            title = "Hapus Data Warga?",
            message = "Data warga atas nama '${w.namaLengkap}' akan dihapus dari database.",
            onDismiss = { deleting = null },
            onConfirm = {
                onDelete(w.id)
                deleting = null
            }
        )
    }
}

private fun maskNik(nik: String): String {
    if (nik.length <= 8) return nik
    return nik.take(6) + "******" + nik.takeLast(4)
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WargaFormDialog(
    initial: WargaEntity?,
    onDismiss: () -> Unit,
    onSave: (WargaEntity) -> Unit
) {
    var nama by remember { mutableStateOf(initial?.namaLengkap ?: "") }
    var nik by remember { mutableStateOf(initial?.nik ?: "") }
    var noKk by remember { mutableStateOf(initial?.noKk ?: "") }
    var blok by remember { mutableStateOf(initial?.blokRumah ?: "") }
    var statusKel by remember { mutableStateOf(initial?.statusKeluarga ?: "Kepala Keluarga") }
    var statusHunian by remember { mutableStateOf(initial?.statusHunian ?: StatusHunian.PEMILIK.name) }
    var jk by remember { mutableStateOf(initial?.jenisKelamin ?: "Laki-laki") }
    var tempatLahir by remember { mutableStateOf(initial?.tempatLahir ?: "") }
    var tglLahir by remember { mutableStateOf(initial?.tanggalLahir ?: "") }
    var agama by remember { mutableStateOf(initial?.agama ?: "Islam") }
    var pekerjaan by remember { mutableStateOf(initial?.pekerjaan ?: "") }
    var noHp by remember { mutableStateOf(initial?.noHp ?: "") }
    var statusAktif by remember { mutableStateOf(initial?.statusAktif ?: StatusWarga.AKTIF.name) }
    var hunianExpanded by remember { mutableStateOf(false) }
    var aktifExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Data Warga" else "Edit Data Warga") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nik, onValueChange = { nik = it }, label = { Text("NIK *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = noKk, onValueChange = { noKk = it }, label = { Text("Nomor KK") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = blok, onValueChange = { blok = it }, label = { Text("Blok / Alamat Rumah *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = statusKel, onValueChange = { statusKel = it }, label = { Text("Status Keluarga (KK/Istri/Anak)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = hunianExpanded, onExpandedChange = { hunianExpanded = it }) {
                    val label = runCatching { StatusHunian.valueOf(statusHunian).label }.getOrDefault(statusHunian)
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status Hunian") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hunianExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = hunianExpanded, onDismissRequest = { hunianExpanded = false }) {
                        StatusHunian.entries.forEach { st ->
                            DropdownMenuItem(text = { Text(st.label) }, onClick = {
                                statusHunian = st.name
                                hunianExpanded = false
                            })
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = jk, onValueChange = { jk = it }, label = { Text("Gender") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = agama, onValueChange = { agama = it }, label = { Text("Agama") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tempatLahir, onValueChange = { tempatLahir = it }, label = { Text("Tempat Lahir") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = tglLahir, onValueChange = { tglLahir = it }, label = { Text("Tgl Lahir") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = pekerjaan, onValueChange = { pekerjaan = it }, label = { Text("Pekerjaan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = noHp, onValueChange = { noHp = it }, label = { Text("No. HP / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = aktifExpanded, onExpandedChange = { aktifExpanded = it }) {
                    val label = runCatching { StatusWarga.valueOf(statusAktif).label }.getOrDefault(statusAktif)
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status Kependudukan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aktifExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = aktifExpanded, onDismissRequest = { aktifExpanded = false }) {
                        StatusWarga.entries.forEach { st ->
                            DropdownMenuItem(text = { Text(st.label) }, onClick = {
                                statusAktif = st.name
                                aktifExpanded = false
                            })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = nama.isNotBlank() && nik.isNotBlank() && blok.isNotBlank(),
                onClick = {
                    onSave(
                        WargaEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            nik = nik.trim(),
                            noKk = noKk.trim(),
                            namaLengkap = nama.trim(),
                            blokRumah = blok.trim(),
                            statusKeluarga = statusKel.trim(),
                            statusHunian = statusHunian,
                            jenisKelamin = jk.trim(),
                            tempatLahir = tempatLahir.trim(),
                            tanggalLahir = tglLahir.trim(),
                            agama = agama.trim(),
                            pekerjaan = pekerjaan.trim(),
                            noHp = noHp.trim(),
                            statusAktif = statusAktif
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
