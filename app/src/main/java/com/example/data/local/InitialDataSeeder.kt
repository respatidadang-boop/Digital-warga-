package com.example.data.local

import com.example.data.model.JenisKas
import com.example.data.model.KasWargaEntity
import com.example.data.model.KategoriPengumuman
import com.example.data.model.PenandatanganSurat
import com.example.data.model.PengaduanEntity
import com.example.data.model.PengumumanEntity
import com.example.data.model.PengurusEntity
import com.example.data.model.StatusHunian
import com.example.data.model.StatusPengaduan
import com.example.data.model.StatusSurat
import com.example.data.model.StatusWarga
import com.example.data.model.SuratPengantarEntity
import com.example.data.model.WargaEntity

object InitialDataSeeder {

    suspend fun seedIfEmpty(db: AppDatabase, settingsRepository: SettingsRepository) {
        if (settingsRepository.isSeeded()) return

        if (db.pengumumanDao().getAll().isEmpty()) {
            db.pengumumanDao().upsertAll(samplePengumuman())
        }
        if (db.suratPengantarDao().getAll().isEmpty()) {
            db.suratPengantarDao().upsertAll(sampleSurat())
        }
        if (db.kasWargaDao().getAll().isEmpty()) {
            db.kasWargaDao().upsertAll(sampleKas())
        }
        if (db.wargaDao().getAll().isEmpty()) {
            db.wargaDao().upsertAll(sampleWarga())
        }
        if (db.pengaduanDao().getAll().isEmpty()) {
            db.pengaduanDao().upsertAll(samplePengaduan())
        }
        if (db.pengurusDao().getAll().isEmpty()) {
            db.pengurusDao().upsertAll(samplePengurus())
        }
        settingsRepository.markSeeded()
    }

    suspend fun clearAllDatabaseData(db: AppDatabase) {
        db.pengumumanDao().deleteAll()
        db.suratPengantarDao().deleteAll()
        db.kasWargaDao().deleteAll()
        db.wargaDao().deleteAll()
        db.pengaduanDao().deleteAll()
        db.pengurusDao().deleteAll()
    }

    suspend fun restoreSampleData(db: AppDatabase) {
        db.pengumumanDao().upsertAll(samplePengumuman())
        db.suratPengantarDao().upsertAll(sampleSurat())
        db.kasWargaDao().upsertAll(sampleKas())
        db.wargaDao().upsertAll(sampleWarga())
        db.pengaduanDao().upsertAll(samplePengaduan())
        db.pengurusDao().upsertAll(samplePengurus())
    }

    private fun samplePengumuman(): List<PengumumanEntity> = listOf(
        PengumumanEntity(
            id = "ann-001",
            judul = "Kerja Bakti Bersih Saluran & Taman Lingkungan",
            isi = "Diberitahukan kepada seluruh warga RT 003 / RW 005 untuk hadir pada kegiatan kerja bakti rutin hari Minggu pukul 07.00 WIB. Fokus kegiatan adalah pembersihan drainase Blok A–C dan perapihan taman balai warga. Diharapkan membawa peralatan kebersihan masing-masing.",
            kategori = KategoriPengumuman.KERJA_BAKTI.name,
            penulis = "H. Ahmad Fauzi (Ketua RT 003)",
            tanggal = "2026-12-06",
            dipin = true,
            updatedAt = 1796400000000L
        ),
        PengumumanEntity(
            id = "ann-002",
            judul = "Jadwal Posyandu Balita & Lansia Bulan Desember",
            isi = "Pelayanan Posyandu Melati RW 005 akan dilaksanakan pada hari Rabu, 10 Desember 2026 pukul 08.30 - 11.30 WIB di Balai Warga. Tersedia pemeriksaan tumbuh kembang balita, vitamin, serta cek tekanan darah dan gula darah gratis untuk lansia.",
            kategori = KategoriPengumuman.KESEHATAN.name,
            penulis = "Ibu Hj. Siti Aminah (Seksi PKK)",
            tanggal = "2026-12-04",
            dipin = false,
            updatedAt = 1796300000000L
        ),
        PengumumanEntity(
            id = "ann-003",
            judul = "Rapat Musyawarah Program Keamanan & Portal Malam",
            isi = "Mengundang seluruh Kepala Keluarga untuk menghadiri musyawarah evaluasi jadwal ronda dan pemeliharaan portal malam pada Jumat malam pukul 19.30 WIB di Balai Warga.",
            kategori = KategoriPengumuman.RAPAT_WARGA.name,
            penulis = "Pengurus RT 003 / RW 005",
            tanggal = "2026-12-02",
            dipin = false,
            updatedAt = 1796200000000L
        )
    )

    private fun sampleSurat(): List<SuratPengantarEntity> = listOf(
        SuratPengantarEntity(
            id = "srt-001",
            nomorSurat = "001/RT.003/RW.005/XII/2026",
            namaPemohon = "Budi Santoso",
            nik = "3273011504880002",
            noKk = "3273011002150009",
            tempatLahir = "Bandung",
            tanggalLahir = "15-04-1988",
            jenisKelamin = "Laki-laki",
            agama = "Islam",
            pekerjaan = "Karyawan Swasta",
            alamat = "Blok A2 No. 08, RT 003 / RW 005, Graha Asri Nusantara",
            noHp = "081320001122",
            jenisSurat = "Surat Keterangan Domisili",
            keperluan = "Persyaratan administrasi perbankan dan pembukaan rekening usaha",
            status = StatusSurat.DISETUJUI.name,
            catatanAdmin = "Data warga valid dan sesuai database kependudukan RT 003.",
            penandatangan = PenandatanganSurat.KEDUANYA.name,
            kodeVerifikasi = "DW-VRF-2026-001A",
            tanggalPengajuan = "2026-12-03",
            tanggalDisetujui = "2026-12-04",
            updatedAt = 1796350000000L
        ),
        SuratPengantarEntity(
            id = "srt-002",
            nomorSurat = "",
            namaPemohon = "Rina Kusuma Wardani",
            nik = "3273015208920004",
            noKk = "3273011206190011",
            tempatLahir = "Yogyakarta",
            tanggalLahir = "12-08-1992",
            jenisKelamin = "Perempuan",
            agama = "Islam",
            pekerjaan = "Wiraswasta",
            alamat = "Blok B1 No. 04, RT 003 / RW 005, Graha Asri Nusantara",
            noHp = "081299887766",
            jenisSurat = "Surat Keterangan Usaha (SKU)",
            keperluan = "Pengajuan izin NIB OSS untuk usaha katering rumahan",
            status = StatusSurat.MENUNGGU.name,
            catatanAdmin = "",
            penandatangan = PenandatanganSurat.KETUA_RT.name,
            kodeVerifikasi = "",
            tanggalPengajuan = "2026-12-05",
            tanggalDisetujui = "",
            updatedAt = 1796450000000L
        )
    )

    private fun sampleKas(): List<KasWargaEntity> = listOf(
        KasWargaEntity(
            id = "kas-001",
            tanggal = "2026-12-01",
            jenis = JenisKas.PEMASUKAN.name,
            kategori = "Iuran Bulanan Warga",
            uraian = "Penerimaan Iuran Kebersihan & Keamanan Blok A (24 KK)",
            nominal = 2400000L,
            penanggungJawab = "Siti Rahmawati (Bendahara)",
            nomorBukti = "BKM-1201",
            updatedAt = 1796100000000L
        ),
        KasWargaEntity(
            id = "kas-002",
            tanggal = "2026-12-02",
            jenis = JenisKas.PEMASUKAN.name,
            kategori = "Iuran Bulanan Warga",
            uraian = "Penerimaan Iuran Kebersihan & Keamanan Blok B (18 KK)",
            nominal = 1800000L,
            penanggungJawab = "Siti Rahmawati (Bendahara)",
            nomorBukti = "BKM-1202",
            updatedAt = 1796150000000L
        ),
        KasWargaEntity(
            id = "kas-003",
            tanggal = "2026-12-03",
            jenis = JenisKas.PENGELUARAN.name,
            kategori = "Kebersihan & Sampah",
            uraian = "Honor Petugas Angkut Sampah & Operasional Gerobak Bulan Desember",
            nominal = 1150000L,
            penanggungJawab = "Siti Rahmawati (Bendahara)",
            nomorBukti = "BKK-1201",
            updatedAt = 1796250000000L
        ),
        KasWargaEntity(
            id = "kas-004",
            tanggal = "2026-12-04",
            jenis = JenisKas.PENGELUARAN.name,
            kategori = "Listrik & Fasum",
            uraian = "Token Listrik Pos Ronda, Penerangan Jalan Gang & Balai Warga",
            nominal = 450000L,
            penanggungJawab = "Hendra Wijaya (Seksi Keamanan)",
            nomorBukti = "BKK-1202",
            updatedAt = 1796320000000L
        )
    )

    private fun sampleWarga(): List<WargaEntity> = listOf(
        WargaEntity(
            id = "wrg-001",
            nik = "3273011504880002",
            noKk = "3273011002150009",
            namaLengkap = "Budi Santoso",
            blokRumah = "Blok A2 No. 08",
            statusKeluarga = "Kepala Keluarga",
            statusHunian = StatusHunian.PEMILIK.name,
            jenisKelamin = "Laki-laki",
            tempatLahir = "Bandung",
            tanggalLahir = "15-04-1988",
            agama = "Islam",
            pekerjaan = "Karyawan Swasta",
            noHp = "081320001122",
            statusAktif = StatusWarga.AKTIF.name
        ),
        WargaEntity(
            id = "wrg-002",
            nik = "3273015208920004",
            noKk = "3273011206190011",
            namaLengkap = "Rina Kusuma Wardani",
            blokRumah = "Blok B1 No. 04",
            statusKeluarga = "Kepala Keluarga",
            statusHunian = StatusHunian.PEMILIK.name,
            jenisKelamin = "Perempuan",
            tempatLahir = "Yogyakarta",
            tanggalLahir = "12-08-1992",
            agama = "Islam",
            pekerjaan = "Wiraswasta",
            noHp = "081299887766",
            statusAktif = StatusWarga.AKTIF.name
        ),
        WargaEntity(
            id = "wrg-003",
            nik = "3273010402790001",
            noKk = "3273010105100003",
            namaLengkap = "H. Ahmad Fauzi, S.T.",
            blokRumah = "Blok A1 No. 01",
            statusKeluarga = "Kepala Keluarga",
            statusHunian = StatusHunian.PEMILIK.name,
            jenisKelamin = "Laki-laki",
            tempatLahir = "Garut",
            tanggalLahir = "04-02-1979",
            agama = "Islam",
            pekerjaan = "Arsitek",
            noHp = "081234567890",
            statusAktif = StatusWarga.AKTIF.name
        ),
        WargaEntity(
            id = "wrg-004",
            nik = "3273012211950007",
            noKk = "3273012008230015",
            namaLengkap = "Dimas Pratama",
            blokRumah = "Blok C3 No. 12",
            statusKeluarga = "Kepala Keluarga",
            statusHunian = StatusHunian.KONTRAK.name,
            jenisKelamin = "Laki-laki",
            tempatLahir = "Semarang",
            tanggalLahir = "22-11-1995",
            agama = "Kristen",
            pekerjaan = "Software Engineer",
            noHp = "085711223344",
            statusAktif = StatusWarga.AKTIF.name
        )
    )

    private fun samplePengaduan(): List<PengaduanEntity> = listOf(
        PengaduanEntity(
            id = "pgd-001",
            judul = "Lampu PJU Gang Blok B2 Mati",
            kategori = "Penerangan Jalan",
            lokasi = "Pertigaan Gang Blok B2",
            deskripsi = "Lampu penerangan jalan di pertigaan Blok B2 sudah dua malam padam sehingga cukup gelap saat malam hari.",
            namaPelapor = "Rina Kusuma Wardani",
            anonim = false,
            status = StatusPengaduan.DIKERJAKAN.name,
            tanggapanAdmin = "Sudah dilaporkan ke seksi sarpras, penggantian bohlam LED dijadwalkan sore ini.",
            tanggal = "2026-12-03"
        ),
        PengaduanEntity(
            id = "pgd-002",
            judul = "Usulan Penambahan Tempat Sampah Terpilah",
            kategori = "Kebersihan & Sampah",
            lokasi = "Area Taman Balai Warga",
            deskripsi = "Mengusulkan penyediaan tempat sampah organik dan anorganik di sekitar taman bermain anak agar warga terbiasa memilah sampah.",
            namaPelapor = "Warga Anonim",
            anonim = true,
            status = StatusPengaduan.DITERIMA.name,
            tanggapanAdmin = "",
            tanggal = "2026-12-05"
        )
    )

    private fun samplePengurus(): List<PengurusEntity> = listOf(
        PengurusEntity(
            id = "pgr-001",
            nama = "Drs. Bambang Sutrisno",
            jabatan = "Ketua RW 005",
            periode = "2024 - 2029",
            noHp = "081122334455",
            alamat = "Blok A1 No. 05",
            bisaTandaTangan = true,
            urutan = 1
        ),
        PengurusEntity(
            id = "pgr-002",
            nama = "H. Ahmad Fauzi, S.T.",
            jabatan = "Ketua RT 003",
            periode = "2024 - 2029",
            noHp = "081234567890",
            alamat = "Blok A1 No. 01",
            bisaTandaTangan = true,
            urutan = 2
        ),
        PengurusEntity(
            id = "pgr-003",
            nama = "Andi Wijaya, S.Kom.",
            jabatan = "Sekretaris RT",
            periode = "2024 - 2029",
            noHp = "081355667788",
            alamat = "Blok A2 No. 03",
            bisaTandaTangan = false,
            urutan = 3
        ),
        PengurusEntity(
            id = "pgr-004",
            nama = "Siti Rahmawati",
            jabatan = "Bendahara RT",
            periode = "2024 - 2029",
            noHp = "081566778899",
            alamat = "Blok B1 No. 02",
            bisaTandaTangan = false,
            urutan = 4
        ),
        PengurusEntity(
            id = "pgr-005",
            nama = "Hendra Gunawan",
            jabatan = "Seksi Keamanan & Ketertiban",
            periode = "2024 - 2029",
            noHp = "081877889900",
            alamat = "Blok C1 No. 07",
            bisaTandaTangan = false,
            urutan = 5
        )
    )
}
