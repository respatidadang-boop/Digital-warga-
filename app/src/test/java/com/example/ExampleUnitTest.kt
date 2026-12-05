package com.example

import com.example.data.model.AppSettings
import com.example.data.model.PenandatanganSurat
import com.example.data.model.StatusSurat
import com.example.data.model.SuratPengantarEntity
import com.example.data.remote.SpreadsheetSyncManager
import com.example.util.Formatters
import com.example.util.QrBarcodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun kopSurat_autoAndManual_behaveCorrectly() {
        val autoSettings = AppSettings(rtNumber = "007", rwNumber = "012", kelurahan = "Cibeunying")
        assertTrue(autoSettings.effectiveKopBaris3().contains("007"))
        assertTrue(autoSettings.effectiveKopBaris2().contains("CIBEUNYING"))

        val manualSettings = autoSettings.copy(useManualKop = true, kopBaris3 = "KOP MANUAL RT 007")
        assertEquals("KOP MANUAL RT 007", manualSettings.effectiveKopBaris3())
    }

    @Test
    fun spreadsheetSchema_containsAllSevenRequiredTabs() {
        val names = SpreadsheetSyncManager.ALL_SCHEMAS.map { it.sheetName }
        assertEquals(7, names.size)
        assertTrue(names.contains("Pengumuman"))
        assertTrue(names.contains("Surat_Pengantar"))
        assertTrue(names.contains("Kas_Warga"))
        assertTrue(names.contains("Data_Warga"))
        assertTrue(names.contains("Pengaduan_Aspirasi"))
        assertTrue(names.contains("Kepengurusan"))
        assertTrue(names.contains("Pengaturan"))
    }

    @Test
    fun verificationAndSignaturePayloads_includeIdentifiers() {
        val settings = AppSettings(appName = "DIGITAL WARGA", rtNumber = "003", rwNumber = "005")
        val surat = SuratPengantarEntity(
            id = "s-1",
            nomorSurat = "001/RT.003/RW.005/XII/2026",
            namaPemohon = "Budi Santoso",
            nik = "3273011504880002",
            noKk = "3273011002150009",
            tempatLahir = "Bandung",
            tanggalLahir = "15-04-1988",
            pekerjaan = "Karyawan",
            alamat = "Blok A2",
            noHp = "08123456789",
            jenisSurat = "Surat Keterangan Domisili",
            keperluan = "Bank",
            status = StatusSurat.DISETUJUI.name,
            penandatangan = PenandatanganSurat.KEDUANYA.name,
            kodeVerifikasi = "DW-2026-XYZ",
            tanggalPengajuan = "2026-12-05",
            tanggalDisetujui = "2026-12-05"
        )
        val verifyPayload = QrBarcodeGenerator.buildSuratVerificationPayload(surat, settings)
        assertTrue(verifyPayload.contains("DW-2026-XYZ"))
        assertTrue(verifyPayload.contains("001/RT.003/RW.005/XII/2026"))

        val sigPayload = QrBarcodeGenerator.buildSignatureBarcodePayload(
            jabatan = "Ketua RT 003",
            namaPejabat = settings.ketuaRtNama,
            nip = settings.ketuaRtNip,
            signatureCode = settings.ketuaRtSignatureCode,
            settings = settings
        )
        assertTrue(sigPayload.contains(settings.ketuaRtSignatureCode))
        assertTrue(Formatters.rupiah(1500000L).contains("1.500.000"))
    }
}
