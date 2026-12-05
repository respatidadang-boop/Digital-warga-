package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

enum class KategoriPengumuman(val label: String) {
    KERJA_BAKTI("Kerja Bakti"),
    RAPAT_WARGA("Rapat Warga"),
    IURAN_KAS("Iuran & Kas"),
    KEAMANAN("Keamanan"),
    KESEHATAN("Posyandu & Kesehatan"),
    UMUM("Umum")
}

enum class StatusSurat(val label: String) {
    MENUNGGU("Menunggu"),
    DIPROSES("Diproses"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak")
}

enum class PenandatanganSurat(val label: String) {
    KETUA_RT("Ketua RT"),
    KETUA_RW("Ketua RW"),
    KEDUANYA("Ketua RT & Ketua RW")
}

enum class JenisKas(val label: String) {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran")
}

enum class StatusHunian(val label: String) {
    PEMILIK("Pemilik"),
    KONTRAK("Kontrak / Kos"),
    SEMENTARA("Warga Sementara")
}

enum class StatusWarga(val label: String) {
    AKTIF("Aktif"),
    PINDAH("Pindah"),
    MENINGGAL("Meninggal")
}

enum class StatusPengaduan(val label: String) {
    DITERIMA("Diterima"),
    DITINJAU("Ditinjau"),
    DIKERJAKAN("Dikerjakan"),
    SELESAI("Selesai")
}

@Entity(tableName = "pengumuman")
data class PengumumanEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val judul: String,
    val isi: String,
    val kategori: String = KategoriPengumuman.UMUM.name,
    val penulis: String = "Pengurus RT/RW",
    val tanggal: String,
    val dipin: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "surat_pengantar")
data class SuratPengantarEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nomorSurat: String = "",
    val namaPemohon: String,
    val nik: String,
    val noKk: String,
    val tempatLahir: String,
    val tanggalLahir: String,
    val jenisKelamin: String = "Laki-laki",
    val agama: String = "Islam",
    val pekerjaan: String,
    val alamat: String,
    val noHp: String,
    val jenisSurat: String,
    val keperluan: String,
    val status: String = StatusSurat.MENUNGGU.name,
    val catatanAdmin: String = "",
    val penandatangan: String = PenandatanganSurat.KETUA_RT.name,
    val kodeVerifikasi: String = "",
    val tanggalPengajuan: String,
    val tanggalDisetujui: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kas_warga")
data class KasWargaEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tanggal: String,
    val jenis: String = JenisKas.PEMASUKAN.name,
    val kategori: String,
    val uraian: String,
    val nominal: Long,
    val penanggungJawab: String = "Bendahara",
    val nomorBukti: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "warga")
data class WargaEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nik: String,
    val noKk: String,
    val namaLengkap: String,
    val blokRumah: String,
    val statusKeluarga: String = "Kepala Keluarga",
    val statusHunian: String = StatusHunian.PEMILIK.name,
    val jenisKelamin: String = "Laki-laki",
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val agama: String = "Islam",
    val pekerjaan: String = "",
    val noHp: String = "",
    val statusAktif: String = StatusWarga.AKTIF.name,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pengaduan")
data class PengaduanEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val judul: String,
    val kategori: String = "Infrastruktur",
    val lokasi: String,
    val deskripsi: String,
    val namaPelapor: String,
    val anonim: Boolean = false,
    val fotoPath: String = "",
    val status: String = StatusPengaduan.DITERIMA.name,
    val tanggapanAdmin: String = "",
    val tanggal: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pengurus")
data class PengurusEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nama: String,
    val jabatan: String,
    val periode: String = "2024 - 2029",
    val noHp: String,
    val alamat: String,
    val fotoPath: String = "",
    val bisaTandaTangan: Boolean = false,
    val urutan: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val appName: String = "DIGITAL WARGA",
    val appLogoPath: String = "",
    val instansiLogoPath: String = "",
    val rtNumber: String = "003",
    val rwNumber: String = "005",
    val namaLingkungan: String = "Graha Asri Nusantara",
    val kelurahan: String = "Sukamaju",
    val kecamatan: String = "Sukasari",
    val kotaKabupaten: String = "Kota Bandung",
    val provinsi: String = "Jawa Barat",
    val kodePos: String = "40153",
    val alamatSekretariat: String = "Jl. Melati Raya Blok A1 No. 1, Graha Asri Nusantara",
    val teleponSekretariat: String = "0812-3456-7890",
    val emailSekretariat: String = "sekretariat.rt03rw05@gmail.com",
    val useManualKop: Boolean = false,
    val kopBaris1: String = "PEMERINTAH KOTA BANDUNG",
    val kopBaris2: String = "KECAMATAN SUKASARI • KELURAHAN SUKAMAJU",
    val kopBaris3: String = "PENGURUS RUKUN TETANGGA 003 / RUKUN WARGA 005",
    val kopAlamatManual: String = "Sekretariat: Jl. Melati Raya Blok A1 No. 1 | Telp: 0812-3456-7890",
    val kopCatatanKaki: String = "Dokumen ini diterbitkan secara resmi dan terverifikasi digital melalui aplikasi DIGITAL WARGA.",
    val ketuaRtNama: String = "H. Ahmad Fauzi, S.T.",
    val ketuaRtNip: String = "REG-RT003-2026",
    val ketuaRtSignatureCode: String = "TTD-DIGITAL-RT003-2026",
    val ketuaRtSignatureActive: Boolean = true,
    val ketuaRwNama: String = "Drs. Bambang Sutrisno",
    val ketuaRwNip: String = "REG-RW005-2026",
    val ketuaRwSignatureCode: String = "TTD-DIGITAL-RW005-2026",
    val ketuaRwSignatureActive: Boolean = true,
    val adminPin: String = "123456",
    val spreadsheetId: String = "",
    val spreadsheetName: String = "",
    val spreadsheetUrl: String = "",
    val driveFolderId: String = "",
    val googleAccountEmail: String = "",
    val lastSyncTimestamp: Long = 0L
) {
    fun effectiveKopBaris1(): String =
        if (useManualKop && kopBaris1.isNotBlank()) kopBaris1
        else "PEMERINTAH ${kotaKabupaten.uppercase()}"

    fun effectiveKopBaris2(): String =
        if (useManualKop && kopBaris2.isNotBlank()) kopBaris2
        else "KECAMATAN ${kecamatan.uppercase()} • KELURAHAN ${kelurahan.uppercase()}"

    fun effectiveKopBaris3(): String =
        if (useManualKop && kopBaris3.isNotBlank()) kopBaris3
        else "PENGURUS RUKUN TETANGGA $rtNumber / RUKUN WARGA $rwNumber (${namaLingkungan.uppercase()})"

    fun effectiveKopAlamat(): String =
        if (useManualKop && kopAlamatManual.isNotBlank()) kopAlamatManual
        else "Sekretariat: $alamatSekretariat | Kode Pos $kodePos | Telp: $teleponSekretariat"
}
