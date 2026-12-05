package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.InitialDataSeeder
import com.example.data.local.SettingsRepository
import com.example.data.model.AppSettings
import com.example.data.model.KasWargaEntity
import com.example.data.model.PengaduanEntity
import com.example.data.model.PengumumanEntity
import com.example.data.model.PengurusEntity
import com.example.data.model.StatusSurat
import com.example.data.model.SuratPengantarEntity
import com.example.data.model.WargaEntity
import com.example.data.remote.AuthFlowOutcome
import com.example.data.remote.DriveSpreadsheetFile
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.SpreadsheetSyncManager
import com.example.util.Formatters
import com.example.util.PdfGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class PdfPreviewState(
    val title: String,
    val file: File,
    val thumbnail: Bitmap?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val settingsRepo = SettingsRepository(application)
    private val authManager = GoogleAuthManager(application)
    private val syncManager = SpreadsheetSyncManager(application, db, settingsRepo)

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val pengumumanList: StateFlow<List<PengumumanEntity>> = db.pengumumanDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suratList: StateFlow<List<SuratPengantarEntity>> = db.suratPengantarDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kasList: StateFlow<List<KasWargaEntity>> = db.kasWargaDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wargaList: StateFlow<List<WargaEntity>> = db.wargaDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pengaduanList: StateFlow<List<PengaduanEntity>> = db.pengaduanDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pengurusList: StateFlow<List<PengurusEntity>> = db.pengurusDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _showAdminLoginDialog = MutableStateFlow(false)
    val showAdminLoginDialog: StateFlow<Boolean> = _showAdminLoginDialog.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _pdfPreview = MutableStateFlow<PdfPreviewState?>(null)
    val pdfPreview: StateFlow<PdfPreviewState?> = _pdfPreview.asStateFlow()

    private val _accessToken = MutableStateFlow<String?>(null)
    val accessToken: StateFlow<String?> = _accessToken.asStateFlow()

    private val _driveFiles = MutableStateFlow<List<DriveSpreadsheetFile>>(emptyList())
    val driveFiles: StateFlow<List<DriveSpreadsheetFile>> = _driveFiles.asStateFlow()

    private val _pendingAuthResolution = MutableStateFlow<IntentSenderRequest?>(null)
    val pendingAuthResolution: StateFlow<IntentSenderRequest?> = _pendingAuthResolution.asStateFlow()

    init {
        viewModelScope.launch {
            InitialDataSeeder.seedIfEmpty(db, settingsRepo)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun openAdminLoginDialog() {
        _showAdminLoginDialog.value = true
    }

    fun dismissAdminLoginDialog() {
        _showAdminLoginDialog.value = false
    }

    fun verifyAdminPin(pin: String): Boolean {
        val currentPin = settings.value.adminPin
        return if (pin == currentPin) {
            _isAdmin.value = true
            _showAdminLoginDialog.value = false
            showMessage("Mode Admin aktif. Anda memiliki akses penuh kelola data.")
            true
        } else {
            false
        }
    }

    fun logoutAdmin() {
        _isAdmin.value = false
        showMessage("Keluar dari Mode Admin (Mode Warga).")
    }

    fun changeAdminPin(oldPin: String, newPin: String): Boolean {
        if (oldPin != settings.value.adminPin) {
            showMessage("PIN lama tidak sesuai.")
            return false
        }
        if (newPin.length < 4) {
            showMessage("PIN baru minimal 4 digit.")
            return false
        }
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(adminPin = newPin) }
            showMessage("PIN Admin berhasil diperbarui.")
        }
        return true
    }

    // --- Pengumuman CRUD ---
    fun savePengumuman(item: PengumumanEntity) {
        viewModelScope.launch {
            db.pengumumanDao().upsert(item.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Pengumuman berhasil disimpan.")
        }
    }

    fun togglePinPengumuman(item: PengumumanEntity) {
        viewModelScope.launch {
            db.pengumumanDao().upsert(item.copy(dipin = !item.dipin, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deletePengumuman(id: String) {
        viewModelScope.launch {
            db.pengumumanDao().deleteById(id)
            showMessage("Pengumuman dihapus.")
        }
    }

    // --- Surat Pengantar CRUD + Approval + Auto PDF ---
    fun saveSurat(item: SuratPengantarEntity) {
        viewModelScope.launch {
            db.suratPengantarDao().upsert(item.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Data surat pengantar disimpan.")
        }
    }

    fun approveSuratAndGeneratePdf(
        surat: SuratPengantarEntity,
        penandatangan: String,
        catatan: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val currentSettings = settings.value
            val seqNumber = (suratList.value.count { it.status == StatusSurat.DISETUJUI.name } + 1)
                .toString().padStart(3, '0')
            val nomorResmi = surat.nomorSurat.ifBlank {
                "$seqNumber/RT.${currentSettings.rtNumber}/RW.${currentSettings.rwNumber}/${Formatters.romanMonthNow()}/${Formatters.currentYear()}"
            }
            val verifyCode = surat.kodeVerifikasi.ifBlank {
                "DW-${Formatters.currentYear()}-${UUID.randomUUID().toString().take(6).uppercase()}"
            }
            val approved = surat.copy(
                status = StatusSurat.DISETUJUI.name,
                nomorSurat = nomorResmi,
                penandatangan = penandatangan,
                catatanAdmin = catatan,
                kodeVerifikasi = verifyCode,
                tanggalDisetujui = Formatters.todayIso(),
                updatedAt = System.currentTimeMillis()
            )
            db.suratPengantarDao().upsert(approved)

            runCatching {
                val file = PdfGenerator.generateSuratPengantarPdf(getApplication(), approved, currentSettings)
                val thumb = PdfGenerator.renderPdfFirstPageThumbnail(file)
                _pdfPreview.value = PdfPreviewState(
                    title = "PDF Resmi: ${approved.nomorSurat}",
                    file = file,
                    thumbnail = thumb
                )
            }.onFailure {
                showMessage("Surat disetujui, namun gagal merender PDF: ${it.localizedMessage}")
            }
            _isBusy.value = false
            showMessage("Surat disetujui & PDF ber-QR Code siap!")
        }
    }

    fun updateSuratStatus(surat: SuratPengantarEntity, status: StatusSurat, catatan: String) {
        viewModelScope.launch {
            db.suratPengantarDao().upsert(
                surat.copy(
                    status = status.name,
                    catatanAdmin = catatan,
                    updatedAt = System.currentTimeMillis()
                )
            )
            showMessage("Status surat diperbarui ke ${status.label}.")
        }
    }

    fun deleteSurat(id: String) {
        viewModelScope.launch {
            db.suratPengantarDao().deleteById(id)
            showMessage("Data surat dihapus.")
        }
    }

    fun generateAndPreviewSuratPdf(surat: SuratPengantarEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val file = PdfGenerator.generateSuratPengantarPdf(getApplication(), surat, settings.value)
                val thumb = PdfGenerator.renderPdfFirstPageThumbnail(file)
                _pdfPreview.value = PdfPreviewState(
                    title = surat.nomorSurat.ifBlank { surat.jenisSurat },
                    file = file,
                    thumbnail = thumb
                )
            }.onFailure {
                showMessage("Gagal membuat PDF: ${it.localizedMessage}")
            }
            _isBusy.value = false
        }
    }

    fun generateAndPreviewKasPdf(items: List<KasWargaEntity>, periodeLabel: String) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val file = PdfGenerator.generateLaporanKasPdf(getApplication(), items, settings.value, periodeLabel)
                val thumb = PdfGenerator.renderPdfFirstPageThumbnail(file)
                _pdfPreview.value = PdfPreviewState(
                    title = "Laporan Kas Warga ($periodeLabel)",
                    file = file,
                    thumbnail = thumb
                )
            }.onFailure {
                showMessage("Gagal membuat PDF Kas: ${it.localizedMessage}")
            }
            _isBusy.value = false
        }
    }

    fun dismissPdfPreview() {
        _pdfPreview.value = null
    }

    // --- Kas Warga CRUD ---
    fun saveKas(item: KasWargaEntity) {
        viewModelScope.launch {
            db.kasWargaDao().upsert(item.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Transaksi kas tersimpan.")
        }
    }

    fun deleteKas(id: String) {
        viewModelScope.launch {
            db.kasWargaDao().deleteById(id)
            showMessage("Transaksi kas dihapus.")
        }
    }

    // --- Database Warga CRUD ---
    fun saveWarga(item: WargaEntity) {
        viewModelScope.launch {
            db.wargaDao().upsert(item.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Data warga berhasil disimpan.")
        }
    }

    fun deleteWarga(id: String) {
        viewModelScope.launch {
            db.wargaDao().deleteById(id)
            showMessage("Data warga dihapus.")
        }
    }

    // --- Pengaduan & Aspirasi CRUD ---
    fun savePengaduan(item: PengaduanEntity) {
        viewModelScope.launch {
            db.pengaduanDao().upsert(item.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Laporan pengaduan/aspirasi tersimpan.")
        }
    }

    fun pickAndSavePengaduanImage(uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val path = settingsRepo.savePickedImageToInternal(uri, folder = "pengaduan", prefix = "adu")
            if (path != null) onSaved(path)
            else showMessage("Gagal memuat foto.")
        }
    }

    fun deletePengaduan(id: String) {
        viewModelScope.launch {
            db.pengaduanDao().deleteById(id)
            showMessage("Pengaduan dihapus.")
        }
    }

    // --- Kepengurusan CRUD ---
    fun savePengurus(item: PengurusEntity) {
        viewModelScope.launch {
            db.pengurusDao().upsert(item.copy(updatedAt = System.currentTimeMillis()))
            showMessage("Data pengurus berhasil disimpan.")
        }
    }

    fun pickAndSavePengurusImage(uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val path = settingsRepo.savePickedImageToInternal(uri, folder = "pengurus", prefix = "pgr")
            if (path != null) onSaved(path)
            else showMessage("Gagal memuat foto pengurus.")
        }
    }

    fun deletePengurus(id: String) {
        viewModelScope.launch {
            db.pengurusDao().deleteById(id)
            showMessage("Data pengurus dihapus.")
        }
    }

    // --- Settings & Branding ---
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepo.updateSettings(transform)
            showMessage("Pengaturan berhasil disimpan.")
        }
    }

    fun updateAppLogo(uri: Uri) {
        viewModelScope.launch {
            val path = settingsRepo.savePickedImageToInternal(uri, folder = "logos", prefix = "app_logo")
            if (path != null) {
                settingsRepo.updateSettings { it.copy(appLogoPath = path) }
                showMessage("Logo aplikasi berhasil diperbarui.")
            } else {
                showMessage("Gagal memproses gambar logo.")
            }
        }
    }

    fun resetAppLogo() {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(appLogoPath = "") }
            showMessage("Logo aplikasi dikembalikan ke default.")
        }
    }

    fun updateInstansiLogo(uri: Uri) {
        viewModelScope.launch {
            val path = settingsRepo.savePickedImageToInternal(uri, folder = "logos", prefix = "instansi_logo")
            if (path != null) {
                settingsRepo.updateSettings { it.copy(instansiLogoPath = path) }
                showMessage("Logo instansi kop surat berhasil diunggah.")
            } else {
                showMessage("Gagal memproses logo instansi.")
            }
        }
    }

    fun resetInstansiLogo() {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(instansiLogoPath = "") }
            showMessage("Logo kop surat dikembalikan ke default.")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            InitialDataSeeder.clearAllDatabaseData(db)
            showMessage("Seluruh data contoh telah dikosongkan.")
        }
    }

    fun restoreSampleData() {
        viewModelScope.launch {
            InitialDataSeeder.restoreSampleData(db)
            showMessage("Data template awal RT/RW dimuat kembali.")
        }
    }

    // --- Google OAuth, Sheets & Drive Sync ---
    fun connectGoogleAccount(activity: Activity) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val outcome = authManager.signInAndAuthorize(activity)) {
                is AuthFlowOutcome.Authorized -> {
                    _accessToken.value = outcome.accessToken
                    if (!outcome.email.isNullOrBlank()) {
                        settingsRepo.updateSettings { it.copy(googleAccountEmail = outcome.email) }
                    }
                    refreshDriveSpreadsheets(outcome.accessToken)
                    showMessage("Akun Google terhubung ke Google Sheets & Drive.")
                }
                is AuthFlowOutcome.NeedsResolution -> {
                    _pendingAuthResolution.value = outcome.intentSenderRequest
                }
                is AuthFlowOutcome.Error -> {
                    showMessage(outcome.message)
                }
            }
            _isBusy.value = false
        }
    }

    fun clearPendingAuthResolution() {
        _pendingAuthResolution.value = null
    }

    fun onAuthorizationIntentCompleted(data: Intent?) {
        viewModelScope.launch {
            when (val outcome = authManager.handleAuthorizationIntentResult(data)) {
                is AuthFlowOutcome.Authorized -> {
                    _accessToken.value = outcome.accessToken
                    refreshDriveSpreadsheets(outcome.accessToken)
                    showMessage("Izin Google Sheets & Drive aktif.")
                }
                is AuthFlowOutcome.Error -> showMessage(outcome.message)
                else -> Unit
            }
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            authManager.signOut()
            _accessToken.value = null
            _driveFiles.value = emptyList()
            settingsRepo.updateSettings { it.copy(googleAccountEmail = "") }
            showMessage("Sesi Google Drive diputuskan.")
        }
    }

    private suspend fun refreshDriveSpreadsheets(token: String) {
        syncManager.listSpreadsheets(token).onSuccess { files ->
            _driveFiles.value = files
        }
    }

    fun fetchDriveSpreadsheets() {
        val token = _accessToken.value ?: run {
            showMessage("Hubungkan akun Google terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            syncManager.listSpreadsheets(token)
                .onSuccess { _driveFiles.value = it }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal memuat daftar spreadsheet.") }
            _isBusy.value = false
        }
    }

    fun createNewSpreadsheet() {
        val token = _accessToken.value ?: run {
            showMessage("Hubungkan akun Google terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            syncManager.createNewDigitalWargaSpreadsheet(token)
                .onSuccess { info ->
                    refreshDriveSpreadsheets(token)
                    showMessage("Spreadsheet '${info.title}' berhasil dibuat & disinkronkan!")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal membuat spreadsheet.") }
            _isBusy.value = false
        }
    }

    fun connectExistingSpreadsheet(idOrUrl: String, name: String) {
        val token = _accessToken.value ?: run {
            showMessage("Hubungkan akun Google terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            syncManager.connectExistingSpreadsheet(token, idOrUrl, name)
                .onSuccess { showMessage("Spreadsheet berhasil ditautkan.") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menautkan spreadsheet.") }
            _isBusy.value = false
        }
    }

    fun pushSyncToSheets() {
        val token = _accessToken.value ?: run {
            showMessage("Hubungkan akun Google terlebih dahulu.")
            return
        }
        val sheetId = settings.value.spreadsheetId
        if (sheetId.isBlank()) {
            showMessage("Buat atau pilih Spreadsheet terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            syncManager.pushAllToSpreadsheet(token, sheetId)
                .onSuccess { showMessage("Seluruh data berhasil dikirim ke Google Sheets!") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal sinkronisasi ke Sheets.") }
            _isBusy.value = false
        }
    }

    fun pullSyncFromSheets() {
        val token = _accessToken.value ?: run {
            showMessage("Hubungkan akun Google terlebih dahulu.")
            return
        }
        val sheetId = settings.value.spreadsheetId
        if (sheetId.isBlank()) {
            showMessage("Buat atau pilih Spreadsheet terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            syncManager.pullAllFromSpreadsheet(token, sheetId)
                .onSuccess { showMessage("Data terbaru berhasil ditarik dari Google Sheets!") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal menarik data dari Sheets.") }
            _isBusy.value = false
        }
    }

    fun uploadPdfToDrive(pdfFile: File) {
        val token = _accessToken.value ?: run {
            showMessage("Hubungkan akun Google terlebih dahulu di menu Sinkronisasi Drive.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            syncManager.uploadPdfArchive(token, pdfFile)
                .onSuccess { showMessage("PDF berhasil diunggah ke folder Arsip Google Drive!") }
                .onFailure { showMessage(it.localizedMessage ?: "Gagal mengunggah PDF ke Drive.") }
            _isBusy.value = false
        }
    }

    fun exportCsvAndShare(sheetName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val csvFile = syncManager.exportTabAsCsv(sheetName)
                PdfGenerator.shareFile(
                    getApplication(),
                    csvFile,
                    "text/csv",
                    "Ekspor Spreadsheet $sheetName"
                )
            }.onFailure {
                showMessage("Gagal mengekspor CSV: ${it.localizedMessage}")
            }
            _isBusy.value = false
        }
    }
}
