package com.example.data.remote

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.AppSettings
import com.example.data.model.KasWargaEntity
import com.example.data.model.PengaduanEntity
import com.example.data.model.PengumumanEntity
import com.example.data.model.PengurusEntity
import com.example.data.model.SuratPengantarEntity
import com.example.data.model.WargaEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SheetSchemaSpec(
    val sheetName: String,
    val description: String,
    val columns: List<String>
)

class SpreadsheetSyncManager(
    private val context: Context,
    private val db: AppDatabase,
    private val settingsRepository: SettingsRepository,
    private val api: GoogleWorkspaceApi = GoogleWorkspaceApi()
) {

    companion object {
        const val TAB_PENGUMUMAN = "Pengumuman"
        const val TAB_SURAT = "Surat_Pengantar"
        const val TAB_KAS = "Kas_Warga"
        const val TAB_WARGA = "Data_Warga"
        const val TAB_PENGADUAN = "Pengaduan_Aspirasi"
        const val TAB_PENGURUS = "Kepengurusan"
        const val TAB_PENGATURAN = "Pengaturan"

        val ALL_SCHEMAS = listOf(
            SheetSchemaSpec(
                sheetName = TAB_PENGUMUMAN,
                description = "Informasi & pengumuman resmi untuk warga",
                columns = listOf("id", "judul", "isi", "kategori", "penulis", "tanggal", "dipin", "updated_at")
            ),
            SheetSchemaSpec(
                sheetName = TAB_SURAT,
                description = "Permohonan & arsip surat pengantar RT/RW beserta kode verifikasi QR",
                columns = listOf(
                    "id", "nomor_surat", "nama_pemohon", "nik", "no_kk", "tempat_lahir",
                    "tanggal_lahir", "jenis_kelamin", "agama", "pekerjaan", "alamat", "no_hp",
                    "jenis_surat", "keperluan", "status", "catatan_admin", "penandatangan",
                    "kode_verifikasi", "tanggal_pengajuan", "tanggal_disetujui", "updated_at"
                )
            ),
            SheetSchemaSpec(
                sheetName = TAB_KAS,
                description = "Buku kas pemasukan dan pengeluaran keuangan warga",
                columns = listOf("id", "tanggal", "jenis", "kategori", "uraian", "nominal", "penanggung_jawab", "nomor_bukti", "updated_at")
            ),
            SheetSchemaSpec(
                sheetName = TAB_WARGA,
                description = "Database kependudukan warga & kepala keluarga",
                columns = listOf(
                    "id", "nik", "no_kk", "nama_lengkap", "blok_rumah", "status_keluarga",
                    "status_hunian", "jenis_kelamin", "tempat_lahir", "tanggal_lahir",
                    "agama", "pekerjaan", "no_hp", "status_aktif", "updated_at"
                )
            ),
            SheetSchemaSpec(
                sheetName = TAB_PENGADUAN,
                description = "Laporan keluhan, pengaduan, dan aspirasi warga",
                columns = listOf(
                    "id", "judul", "kategori", "lokasi", "deskripsi", "nama_pelapor",
                    "anonim", "foto_path", "status", "tanggapan_admin", "tanggal", "updated_at"
                )
            ),
            SheetSchemaSpec(
                sheetName = TAB_PENGURUS,
                description = "Struktur kepengurusan RT/RW & penandatangan resmi",
                columns = listOf("id", "nama", "jabatan", "periode", "no_hp", "alamat", "bisa_tanda_tangan", "urutan", "updated_at")
            ),
            SheetSchemaSpec(
                sheetName = TAB_PENGATURAN,
                description = "Identitas wilayah, kop surat, nama aplikasi, dan tanda tangan barcode RT/RW",
                columns = listOf("key", "value")
            )
        )
    }

    suspend fun createNewDigitalWargaSpreadsheet(accessToken: String): Result<CreatedSpreadsheetInfo> =
        runCatching {
            val settings = settingsRepository.getSettings()
            val title = "${settings.appName} - Database RT ${settings.rtNumber} RW ${settings.rwNumber}"
            val created = api.createSpreadsheetWithTabs(
                accessToken = accessToken,
                title = title,
                tabNames = ALL_SCHEMAS.map { it.sheetName }
            ).getOrThrow()

            api.styleHeaderRows(accessToken, created.spreadsheetId, created.sheetIds)
            val email = api.fetchUserEmail(accessToken).orEmpty()
            val folderId = api.ensureDriveFolder(accessToken, "${settings.appName} - Arsip").getOrNull().orEmpty()

            settingsRepository.updateSettings {
                it.copy(
                    spreadsheetId = created.spreadsheetId,
                    spreadsheetName = created.title,
                    spreadsheetUrl = created.spreadsheetUrl,
                    driveFolderId = folderId,
                    googleAccountEmail = email.ifBlank { it.googleAccountEmail }
                )
            }

            pushAllToSpreadsheet(accessToken, created.spreadsheetId).getOrThrow()
            created
        }

    suspend fun connectExistingSpreadsheet(
        accessToken: String,
        spreadsheetIdOrUrl: String,
        name: String = "Spreadsheet Terhubung"
    ): Result<Unit> = runCatching {
        val extractedId = extractSpreadsheetId(spreadsheetIdOrUrl)
        require(extractedId.isNotBlank()) { "ID atau URL Google Spreadsheet tidak valid." }
        val email = api.fetchUserEmail(accessToken).orEmpty()
        settingsRepository.updateSettings {
            it.copy(
                spreadsheetId = extractedId,
                spreadsheetName = name,
                spreadsheetUrl = "https://docs.google.com/spreadsheets/d/$extractedId",
                googleAccountEmail = email.ifBlank { it.googleAccountEmail }
            )
        }
    }

    suspend fun pushAllToSpreadsheet(accessToken: String, spreadsheetId: String): Result<Unit> =
        runCatching {
            val pengumuman = db.pengumumanDao().getAll()
            val surat = db.suratPengantarDao().getAll()
            val kas = db.kasWargaDao().getAll()
            val warga = db.wargaDao().getAll()
            val pengaduan = db.pengaduanDao().getAll()
            val pengurus = db.pengurusDao().getAll()
            val settings = settingsRepository.getSettings()

            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_PENGUMUMAN, buildPengumumanRows(pengumuman)).getOrThrow()
            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_SURAT, buildSuratRows(surat)).getOrThrow()
            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_KAS, buildKasRows(kas)).getOrThrow()
            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_WARGA, buildWargaRows(warga)).getOrThrow()
            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_PENGADUAN, buildPengaduanRows(pengaduan)).getOrThrow()
            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_PENGURUS, buildPengurusRows(pengurus)).getOrThrow()
            api.clearAndWriteSheet(accessToken, spreadsheetId, TAB_PENGATURAN, buildPengaturanRows(settings)).getOrThrow()

            settingsRepository.updateSettings { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
        }

    suspend fun pullAllFromSpreadsheet(accessToken: String, spreadsheetId: String): Result<Unit> =
        runCatching {
            val pRows = api.readSheetRows(accessToken, spreadsheetId, TAB_PENGUMUMAN).getOrDefault(emptyList())
            if (pRows.size > 1) {
                val list = pRows.drop(1).mapNotNull { r ->
                    val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    PengumumanEntity(
                        id = id,
                        judul = r.getOrElse(1) { "" },
                        isi = r.getOrElse(2) { "" },
                        kategori = r.getOrElse(3) { "UMUM" },
                        penulis = r.getOrElse(4) { "Pengurus" },
                        tanggal = r.getOrElse(5) { "" },
                        dipin = r.getOrElse(6) { "false" }.equals("true", ignoreCase = true),
                        updatedAt = r.getOrElse(7) { "0" }.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    db.pengumumanDao().deleteAll()
                    db.pengumumanDao().upsertAll(list)
                }
            }

            val sRows = api.readSheetRows(accessToken, spreadsheetId, TAB_SURAT).getOrDefault(emptyList())
            if (sRows.size > 1) {
                val list = sRows.drop(1).mapNotNull { r ->
                    val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    SuratPengantarEntity(
                        id = id,
                        nomorSurat = r.getOrElse(1) { "" },
                        namaPemohon = r.getOrElse(2) { "" },
                        nik = r.getOrElse(3) { "" },
                        noKk = r.getOrElse(4) { "" },
                        tempatLahir = r.getOrElse(5) { "" },
                        tanggalLahir = r.getOrElse(6) { "" },
                        jenisKelamin = r.getOrElse(7) { "Laki-laki" },
                        agama = r.getOrElse(8) { "Islam" },
                        pekerjaan = r.getOrElse(9) { "" },
                        alamat = r.getOrElse(10) { "" },
                        noHp = r.getOrElse(11) { "" },
                        jenisSurat = r.getOrElse(12) { "" },
                        keperluan = r.getOrElse(13) { "" },
                        status = r.getOrElse(14) { "MENUNGGU" },
                        catatanAdmin = r.getOrElse(15) { "" },
                        penandatangan = r.getOrElse(16) { "KETUA_RT" },
                        kodeVerifikasi = r.getOrElse(17) { "" },
                        tanggalPengajuan = r.getOrElse(18) { "" },
                        tanggalDisetujui = r.getOrElse(19) { "" },
                        updatedAt = r.getOrElse(20) { "0" }.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    db.suratPengantarDao().deleteAll()
                    db.suratPengantarDao().upsertAll(list)
                }
            }

            val kRows = api.readSheetRows(accessToken, spreadsheetId, TAB_KAS).getOrDefault(emptyList())
            if (kRows.size > 1) {
                val list = kRows.drop(1).mapNotNull { r ->
                    val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    KasWargaEntity(
                        id = id,
                        tanggal = r.getOrElse(1) { "" },
                        jenis = r.getOrElse(2) { "PEMASUKAN" },
                        kategori = r.getOrElse(3) { "" },
                        uraian = r.getOrElse(4) { "" },
                        nominal = r.getOrElse(5) { "0" }.toLongOrNull() ?: 0L,
                        penanggungJawab = r.getOrElse(6) { "" },
                        nomorBukti = r.getOrElse(7) { "" },
                        updatedAt = r.getOrElse(8) { "0" }.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    db.kasWargaDao().deleteAll()
                    db.kasWargaDao().upsertAll(list)
                }
            }

            val wRows = api.readSheetRows(accessToken, spreadsheetId, TAB_WARGA).getOrDefault(emptyList())
            if (wRows.size > 1) {
                val list = wRows.drop(1).mapNotNull { r ->
                    val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    WargaEntity(
                        id = id,
                        nik = r.getOrElse(1) { "" },
                        noKk = r.getOrElse(2) { "" },
                        namaLengkap = r.getOrElse(3) { "" },
                        blokRumah = r.getOrElse(4) { "" },
                        statusKeluarga = r.getOrElse(5) { "Kepala Keluarga" },
                        statusHunian = r.getOrElse(6) { "PEMILIK" },
                        jenisKelamin = r.getOrElse(7) { "Laki-laki" },
                        tempatLahir = r.getOrElse(8) { "" },
                        tanggalLahir = r.getOrElse(9) { "" },
                        agama = r.getOrElse(10) { "Islam" },
                        pekerjaan = r.getOrElse(11) { "" },
                        noHp = r.getOrElse(12) { "" },
                        statusAktif = r.getOrElse(13) { "AKTIF" },
                        updatedAt = r.getOrElse(14) { "0" }.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    db.wargaDao().deleteAll()
                    db.wargaDao().upsertAll(list)
                }
            }

            val pgRows = api.readSheetRows(accessToken, spreadsheetId, TAB_PENGADUAN).getOrDefault(emptyList())
            if (pgRows.size > 1) {
                val list = pgRows.drop(1).mapNotNull { r ->
                    val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    PengaduanEntity(
                        id = id,
                        judul = r.getOrElse(1) { "" },
                        kategori = r.getOrElse(2) { "" },
                        lokasi = r.getOrElse(3) { "" },
                        deskripsi = r.getOrElse(4) { "" },
                        namaPelapor = r.getOrElse(5) { "" },
                        anonim = r.getOrElse(6) { "false" }.equals("true", ignoreCase = true),
                        fotoPath = r.getOrElse(7) { "" },
                        status = r.getOrElse(8) { "DITERIMA" },
                        tanggapanAdmin = r.getOrElse(9) { "" },
                        tanggal = r.getOrElse(10) { "" },
                        updatedAt = r.getOrElse(11) { "0" }.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    db.pengaduanDao().deleteAll()
                    db.pengaduanDao().upsertAll(list)
                }
            }

            val prRows = api.readSheetRows(accessToken, spreadsheetId, TAB_PENGURUS).getOrDefault(emptyList())
            if (prRows.size > 1) {
                val list = prRows.drop(1).mapNotNull { r ->
                    val id = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    PengurusEntity(
                        id = id,
                        nama = r.getOrElse(1) { "" },
                        jabatan = r.getOrElse(2) { "" },
                        periode = r.getOrElse(3) { "" },
                        noHp = r.getOrElse(4) { "" },
                        alamat = r.getOrElse(5) { "" },
                        bisaTandaTangan = r.getOrElse(6) { "false" }.equals("true", ignoreCase = true),
                        urutan = r.getOrElse(7) { "1" }.toIntOrNull() ?: 1,
                        updatedAt = r.getOrElse(8) { "0" }.toLongOrNull() ?: System.currentTimeMillis()
                    )
                }
                if (list.isNotEmpty()) {
                    db.pengurusDao().deleteAll()
                    db.pengurusDao().upsertAll(list)
                }
            }

            val cfgRows = api.readSheetRows(accessToken, spreadsheetId, TAB_PENGATURAN).getOrDefault(emptyList())
            if (cfgRows.size > 1) {
                val map = cfgRows.drop(1).mapNotNull { r ->
                    val k = r.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    k to r.getOrElse(1) { "" }
                }.toMap()
                if (map.isNotEmpty()) {
                    settingsRepository.updateSettings { current ->
                        current.copy(
                            appName = map["app_name"]?.ifBlank { current.appName } ?: current.appName,
                            rtNumber = map["rt_number"] ?: current.rtNumber,
                            rwNumber = map["rw_number"] ?: current.rwNumber,
                            namaLingkungan = map["nama_lingkungan"] ?: current.namaLingkungan,
                            kelurahan = map["kelurahan"] ?: current.kelurahan,
                            kecamatan = map["kecamatan"] ?: current.kecamatan,
                            kotaKabupaten = map["kota_kabupaten"] ?: current.kotaKabupaten,
                            provinsi = map["provinsi"] ?: current.provinsi,
                            kodePos = map["kode_pos"] ?: current.kodePos,
                            alamatSekretariat = map["alamat_sekretariat"] ?: current.alamatSekretariat,
                            teleponSekretariat = map["telepon_sekretariat"] ?: current.teleponSekretariat,
                            emailSekretariat = map["email_sekretariat"] ?: current.emailSekretariat,
                            ketuaRtNama = map["ketua_rt_nama"] ?: current.ketuaRtNama,
                            ketuaRtNip = map["ketua_rt_nip"] ?: current.ketuaRtNip,
                            ketuaRwNama = map["ketua_rw_nama"] ?: current.ketuaRwNama,
                            ketuaRwNip = map["ketua_rw_nip"] ?: current.ketuaRwNip,
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    }
                }
            } else {
                settingsRepository.updateSettings { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
            }
        }

    suspend fun listSpreadsheets(accessToken: String): Result<List<DriveSpreadsheetFile>> =
        api.listSpreadsheetsInDrive(accessToken)

    suspend fun uploadPdfArchive(accessToken: String, pdfFile: File): Result<String> = runCatching {
        val settings = settingsRepository.getSettings()
        val folderId = settings.driveFolderId.ifBlank {
            val newId = api.ensureDriveFolder(accessToken, "${settings.appName} - Arsip").getOrThrow()
            settingsRepository.updateSettings { it.copy(driveFolderId = newId) }
            newId
        }
        api.uploadPdfToDrive(accessToken, pdfFile, folderId).getOrThrow()
    }

    suspend fun exportTabAsCsv(sheetName: String): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "DIGITAL_WARGA_${sheetName}.csv")
        val rows: List<List<String>> = when (sheetName) {
            TAB_PENGUMUMAN -> buildPengumumanRows(db.pengumumanDao().getAll())
            TAB_SURAT -> buildSuratRows(db.suratPengantarDao().getAll())
            TAB_KAS -> buildKasRows(db.kasWargaDao().getAll())
            TAB_WARGA -> buildWargaRows(db.wargaDao().getAll())
            TAB_PENGADUAN -> buildPengaduanRows(db.pengaduanDao().getAll())
            TAB_PENGURUS -> buildPengurusRows(db.pengurusDao().getAll())
            else -> buildPengaturanRows(settingsRepository.getSettings())
        }
        val csv = rows.joinToString("\n") { row ->
            row.joinToString(",") { cell ->
                "\"${cell.replace("\"", "\"\"")}\""
            }
        }
        file.writeText(csv, Charsets.UTF_8)
        file
    }

    private fun extractSpreadsheetId(input: String): String {
        val trimmed = input.trim()
        val regex = Regex("/spreadsheets/d/([a-zA-Z0-9-_]+)")
        val match = regex.find(trimmed)
        return match?.groupValues?.getOrNull(1) ?: trimmed
    }

    private fun buildPengumumanRows(items: List<PengumumanEntity>): List<List<String>> =
        listOf(ALL_SCHEMAS[0].columns) + items.map {
            listOf(it.id, it.judul, it.isi, it.kategori, it.penulis, it.tanggal, it.dipin.toString(), it.updatedAt.toString())
        }

    private fun buildSuratRows(items: List<SuratPengantarEntity>): List<List<String>> =
        listOf(ALL_SCHEMAS[1].columns) + items.map {
            listOf(
                it.id, it.nomorSurat, it.namaPemohon, it.nik, it.noKk, it.tempatLahir,
                it.tanggalLahir, it.jenisKelamin, it.agama, it.pekerjaan, it.alamat, it.noHp,
                it.jenisSurat, it.keperluan, it.status, it.catatanAdmin, it.penandatangan,
                it.kodeVerifikasi, it.tanggalPengajuan, it.tanggalDisetujui, it.updatedAt.toString()
            )
        }

    private fun buildKasRows(items: List<KasWargaEntity>): List<List<String>> =
        listOf(ALL_SCHEMAS[2].columns) + items.map {
            listOf(it.id, it.tanggal, it.jenis, it.kategori, it.uraian, it.nominal.toString(), it.penanggungJawab, it.nomorBukti, it.updatedAt.toString())
        }

    private fun buildWargaRows(items: List<WargaEntity>): List<List<String>> =
        listOf(ALL_SCHEMAS[3].columns) + items.map {
            listOf(
                it.id, it.nik, it.noKk, it.namaLengkap, it.blokRumah, it.statusKeluarga,
                it.statusHunian, it.jenisKelamin, it.tempatLahir, it.tanggalLahir,
                it.agama, it.pekerjaan, it.noHp, it.statusAktif, it.updatedAt.toString()
            )
        }

    private fun buildPengaduanRows(items: List<PengaduanEntity>): List<List<String>> =
        listOf(ALL_SCHEMAS[4].columns) + items.map {
            listOf(it.id, it.judul, it.kategori, it.lokasi, it.deskripsi, it.namaPelapor, it.anonim.toString(), it.fotoPath, it.status, it.tanggapanAdmin, it.tanggal, it.updatedAt.toString())
        }

    private fun buildPengurusRows(items: List<PengurusEntity>): List<List<String>> =
        listOf(ALL_SCHEMAS[5].columns) + items.map {
            listOf(it.id, it.nama, it.jabatan, it.periode, it.noHp, it.alamat, it.bisaTandaTangan.toString(), it.urutan.toString(), it.updatedAt.toString())
        }

    private fun buildPengaturanRows(s: AppSettings): List<List<String>> =
        listOf(ALL_SCHEMAS[6].columns) + listOf(
            listOf("app_name", s.appName),
            listOf("rt_number", s.rtNumber),
            listOf("rw_number", s.rwNumber),
            listOf("nama_lingkungan", s.namaLingkungan),
            listOf("kelurahan", s.kelurahan),
            listOf("kecamatan", s.kecamatan),
            listOf("kota_kabupaten", s.kotaKabupaten),
            listOf("provinsi", s.provinsi),
            listOf("kode_pos", s.kodePos),
            listOf("alamat_sekretariat", s.alamatSekretariat),
            listOf("telepon_sekretariat", s.teleponSekretariat),
            listOf("email_sekretariat", s.emailSekretariat),
            listOf("use_manual_kop", s.useManualKop.toString()),
            listOf("kop_baris_1", s.effectiveKopBaris1()),
            listOf("kop_baris_2", s.effectiveKopBaris2()),
            listOf("kop_baris_3", s.effectiveKopBaris3()),
            listOf("kop_alamat", s.effectiveKopAlamat()),
            listOf("ketua_rt_nama", s.ketuaRtNama),
            listOf("ketua_rt_nip", s.ketuaRtNip),
            listOf("ketua_rt_signature_code", s.ketuaRtSignatureCode),
            listOf("ketua_rw_nama", s.ketuaRwNama),
            listOf("ketua_rw_nip", s.ketuaRwNip),
            listOf("ketua_rw_signature_code", s.ketuaRwSignatureCode)
        )
}
