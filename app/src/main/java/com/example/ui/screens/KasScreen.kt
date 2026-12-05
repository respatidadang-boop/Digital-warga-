package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.JenisKas
import com.example.data.model.KasWargaEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusGreenText
import com.example.ui.theme.StatusRedText
import com.example.util.Formatters
import java.util.UUID

private val KATEGORI_MASUK = listOf("Iuran Bulanan Warga", "Iuran Keamanan & Kebersihan", "Donasi / Sumbangan", "Kas Sosial", "Lainnya")
private val KATEGORI_KELUAR = listOf("Kebersihan & Sampah", "Keamanan / Siskamling", "Listrik & Fasum", "Perbaikan Infrastruktur", "Kegiatan Warga", "Administrasi", "Lainnya")

@Composable
fun KasScreen(
    kasList: List<KasWargaEntity>,
    isAdmin: Boolean,
    onSave: (KasWargaEntity) -> Unit,
    onDelete: (String) -> Unit,
    onPrintPdf: (List<KasWargaEntity>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var filterJenis by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<KasWargaEntity?>(null) }
    var deleting by remember { mutableStateOf<KasWargaEntity?>(null) }

    val filtered = remember(kasList, search, filterJenis) {
        kasList.filter { k ->
            val matchJenis = filterJenis == null || k.jenis == filterJenis
            val matchSearch = search.isBlank() ||
                k.uraian.contains(search, true) ||
                k.kategori.contains(search, true) ||
                k.tanggal.contains(search, true)
            matchJenis && matchSearch
        }
    }

    val totalMasuk = remember(kasList) { kasList.filter { it.jenis == JenisKas.PEMASUKAN.name }.sumOf { it.nominal } }
    val totalKeluar = remember(kasList) { kasList.filter { it.jenis == JenisKas.PENGELUARAN.name }.sumOf { it.nominal } }
    val saldoAkhir = totalMasuk - totalKeluar

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text("Saldo Kas Warga Saat Ini", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    Formatters.rupiah(saldoAkhir),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            FilledTonalButton(onClick = { onPrintPdf(filtered, "Semua Periode") }) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF Kas")
                            }
                        }

                        // Canvas Proportion Chart
                        val maxVal = maxOf(totalMasuk, totalKeluar, 1L).toFloat()
                        val masukFraction = (totalMasuk / maxVal).coerceIn(0f, 1f)
                        val keluarFraction = (totalKeluar / maxVal).coerceIn(0f, 1f)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        ) {
                            val barH = 10.dp.toPx()
                            drawRoundRect(
                                color = Color(0xFFD1E7DD),
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, barH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                            drawRoundRect(
                                color = Color(0xFF0B6E4F),
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width * masukFraction, barH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                            drawRoundRect(
                                color = Color(0xFFFADBD8),
                                topLeft = Offset(0f, barH + 6.dp.toPx()),
                                size = Size(size.width, barH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                            drawRoundRect(
                                color = Color(0xFFB91C1C),
                                topLeft = Offset(0f, barH + 6.dp.toPx()),
                                size = Size(size.width * keluarFraction, barH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Total Pemasukan", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    Formatters.rupiah(totalMasuk),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = StatusGreenText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Total Pengeluaran", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    Formatters.rupiah(totalKeluar),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = StatusRedText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Cari uraian atau kategori kas...") },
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
                        FilterChip(selected = filterJenis == null, onClick = { filterJenis = null }, label = { Text("Semua") })
                    }
                    items(JenisKas.entries) { j ->
                        FilterChip(
                            selected = filterJenis == j.name,
                            onClick = { filterJenis = if (filterJenis == j.name) null else j.name },
                            label = { Text(j.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Belum Ada Transaksi Kas",
                        subtitle = "Catat iuran warga, sumbangan, atau pengeluaran operasional RT/RW untuk transparansi.",
                        actionLabel = if (isAdmin) "Catat Transaksi" else null,
                        onAction = if (isAdmin) {
                            {
                                editing = null
                                showForm = true
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val isMasuk = item.jenis == JenisKas.PEMASUKAN.name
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
                            Surface(
                                color = if (isMasuk) Color(0xFFD8F5E5) else Color(0xFFFEE2E2),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isMasuk) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (isMasuk) StatusGreenText else StatusRedText
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(item.kategori, if (isMasuk) StatusTone.GREEN else StatusTone.RED)
                                    Text(item.tanggal, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(item.uraian, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "PJ: ${item.penanggungJawab}${if (item.nomorBukti.isNotBlank()) " • ${item.nomorBukti}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (isMasuk) "+" else "-"}${Formatters.rupiah(item.nominal)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMasuk) StatusGreenText else StatusRedText
                                )
                                if (isAdmin) {
                                    Row {
                                        IconButton(onClick = {
                                            editing = item
                                            showForm = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Kas", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleting = item }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Kas", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
                    .testTag("fab_add_kas")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Transaksi Kas")
            }
        }
    }

    if (showForm) {
        KasFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = {
                onSave(it)
                showForm = false
            }
        )
    }

    deleting?.let { item ->
        ConfirmDeleteDialog(
            title = "Hapus Transaksi Kas?",
            message = "Transaksi '${item.uraian}' senilai ${Formatters.rupiah(item.nominal)} akan dihapus.",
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
private fun KasFormDialog(
    initial: KasWargaEntity?,
    onDismiss: () -> Unit,
    onSave: (KasWargaEntity) -> Unit
) {
    var jenis by remember { mutableStateOf(initial?.jenis ?: JenisKas.PEMASUKAN.name) }
    var kategori by remember { mutableStateOf(initial?.kategori ?: KATEGORI_MASUK[0]) }
    var uraian by remember { mutableStateOf(initial?.uraian ?: "") }
    var nominalText by remember { mutableStateOf(initial?.nominal?.toString() ?: "") }
    var tanggal by remember { mutableStateOf(initial?.tanggal ?: Formatters.todayIso()) }
    var pj by remember { mutableStateOf(initial?.penanggungJawab ?: "Bendahara RT") }
    var noBukti by remember { mutableStateOf(initial?.nomorBukti ?: "") }
    var katExpanded by remember { mutableStateOf(false) }

    val katOptions = if (jenis == JenisKas.PEMASUKAN.name) KATEGORI_MASUK else KATEGORI_KELUAR

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Catat Transaksi Kas" else "Edit Transaksi Kas") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    JenisKas.entries.forEach { j ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            RadioButton(
                                selected = jenis == j.name,
                                onClick = {
                                    jenis = j.name
                                    kategori = if (j == JenisKas.PEMASUKAN) KATEGORI_MASUK[0] else KATEGORI_KELUAR[0]
                                }
                            )
                            Text(j.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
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
                        katOptions.forEach { opt ->
                            DropdownMenuItem(text = { Text(opt) }, onClick = {
                                kategori = opt
                                katExpanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(value = uraian, onValueChange = { uraian = it }, label = { Text("Uraian Transaksi *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { if (it.all { c -> c.isDigit() }) nominalText = it },
                    label = { Text("Nominal (Rp) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = tanggal, onValueChange = { tanggal = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pj, onValueChange = { pj = it }, label = { Text("Penanggung Jawab") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = noBukti, onValueChange = { noBukti = it }, label = { Text("Nomor Bukti / Kwitansi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val nominalVal = nominalText.toLongOrNull() ?: 0L
            Button(
                enabled = uraian.isNotBlank() && nominalVal > 0L,
                onClick = {
                    onSave(
                        KasWargaEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            tanggal = tanggal.trim().ifBlank { Formatters.todayIso() },
                            jenis = jenis,
                            kategori = kategori,
                            uraian = uraian.trim(),
                            nominal = nominalVal,
                            penanggungJawab = pj.trim().ifBlank { "Bendahara" },
                            nomorBukti = noBukti.trim()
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
