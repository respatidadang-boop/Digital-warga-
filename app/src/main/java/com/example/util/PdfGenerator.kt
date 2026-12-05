package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.JenisKas
import com.example.data.model.KasWargaEntity
import com.example.data.model.PenandatanganSurat
import com.example.data.model.SuratPengantarEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 44f

    suspend fun generateSuratPengantarPdf(
        context: Context,
        surat: SuratPengantarEntity,
        settings: AppSettings
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val safeNo = surat.nomorSurat.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { surat.id }
        val outFile = File(dir, "Surat_${safeNo}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawKopSurat(context, canvas, settings)

        // Document title
        y += 18f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val docTitle = surat.jenisSurat.uppercase()
        canvas.drawText(docTitle, PAGE_WIDTH / 2f, y, titlePaint)
        val titleWidth = titlePaint.measureText(docTitle)
        val underlinePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 1f
        }
        canvas.drawLine(
            (PAGE_WIDTH - titleWidth) / 2f,
            y + 3f,
            (PAGE_WIDTH + titleWidth) / 2f,
            y + 3f,
            underlinePaint
        )

        y += 16f
        val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Nomor: ${surat.nomorSurat.ifBlank { "- / DRAFT" }}", PAGE_WIDTH / 2f, y, numberPaint)

        // Opening paragraph
        y += 24f
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val intro = "Yang bertanda tangan di bawah ini, Pengurus Rukun Tetangga ${settings.rtNumber} / Rukun Warga ${settings.rwNumber} " +
            "${settings.namaLingkungan}, Kelurahan ${settings.kelurahan}, Kecamatan ${settings.kecamatan}, ${settings.kotaKabupaten}, " +
            "dengan ini menerangkan bahwa:"
        y = drawWrappedText(canvas, intro, MARGIN_H, y, PAGE_WIDTH - MARGIN_H * 2, bodyPaint) + 12f

        // Applicant details table
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }

        val rows = listOf(
            "Nama Lengkap" to surat.namaPemohon,
            "NIK" to surat.nik,
            "Nomor KK" to surat.noKk,
            "Tempat / Tgl Lahir" to "${surat.tempatLahir}, ${surat.tanggalLahir}",
            "Jenis Kelamin" to surat.jenisKelamin,
            "Agama" to surat.agama,
            "Pekerjaan" to surat.pekerjaan,
            "Alamat" to surat.alamat,
            "Keperluan" to surat.keperluan
        )
        val labelX = MARGIN_H + 12f
        val colonX = MARGIN_H + 130f
        val valueX = MARGIN_H + 142f
        val valueWidth = PAGE_WIDTH - MARGIN_H - valueX

        rows.forEach { (label, value) ->
            canvas.drawText(label, labelX, y + 10f, labelPaint)
            canvas.drawText(":", colonX, y + 10f, labelPaint)
            val nextY = drawWrappedText(canvas, value.ifBlank { "-" }, valueX, y, valueWidth, valuePaint)
            y = nextY + 5f
        }

        y += 12f
        val closing = "Demikian surat pengantar/keterangan ini dibuat dengan sebenarnya berdasarkan data kependudukan " +
            "di lingkungan RT ${settings.rtNumber} / RW ${settings.rwNumber}, agar dapat dipergunakan sebagaimana mestinya."
        y = drawWrappedText(canvas, closing, MARGIN_H, y, PAGE_WIDTH - MARGIN_H * 2, bodyPaint) + 18f

        // Signatures Area (RT and/or RW with QR Barcode Signature)
        val datePlace = "${settings.kotaKabupaten}, ${surat.tanggalDisetujui.ifBlank { Formatters.todayIso() }}"
        val signerRole = runCatching { PenandatanganSurat.valueOf(surat.penandatangan) }
            .getOrDefault(PenandatanganSurat.KETUA_RT)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(datePlace, PAGE_WIDTH - MARGIN_H, y, datePaint)
        y += 18f

        val sigY = y
        when (signerRole) {
            PenandatanganSurat.KETUA_RT -> {
                drawSignatureBlock(
                    canvas = canvas,
                    centerX = PAGE_WIDTH - MARGIN_H - 95f,
                    topY = sigY,
                    jabatan = "Ketua RT ${settings.rtNumber}",
                    nama = settings.ketuaRtNama,
                    nip = settings.ketuaRtNip,
                    sigCode = settings.ketuaRtSignatureCode,
                    qrActive = settings.ketuaRtSignatureActive,
                    settings = settings
                )
            }
            PenandatanganSurat.KETUA_RW -> {
                drawSignatureBlock(
                    canvas = canvas,
                    centerX = PAGE_WIDTH - MARGIN_H - 95f,
                    topY = sigY,
                    jabatan = "Ketua RW ${settings.rwNumber}",
                    nama = settings.ketuaRwNama,
                    nip = settings.ketuaRwNip,
                    sigCode = settings.ketuaRwSignatureCode,
                    qrActive = settings.ketuaRwSignatureActive,
                    settings = settings
                )
            }
            PenandatanganSurat.KEDUANYA -> {
                drawSignatureBlock(
                    canvas = canvas,
                    centerX = MARGIN_H + 95f,
                    topY = sigY,
                    jabatan = "Mengetahui, Ketua RW ${settings.rwNumber}",
                    nama = settings.ketuaRwNama,
                    nip = settings.ketuaRwNip,
                    sigCode = settings.ketuaRwSignatureCode,
                    qrActive = settings.ketuaRwSignatureActive,
                    settings = settings
                )
                drawSignatureBlock(
                    canvas = canvas,
                    centerX = PAGE_WIDTH - MARGIN_H - 95f,
                    topY = sigY,
                    jabatan = "Ketua RT ${settings.rtNumber}",
                    nama = settings.ketuaRtNama,
                    nip = settings.ketuaRtNip,
                    sigCode = settings.ketuaRtSignatureCode,
                    qrActive = settings.ketuaRtSignatureActive,
                    settings = settings
                )
            }
        }

        // Verification QR Code Box at Footer
        val footerTop = PAGE_HEIGHT - 122f
        val boxPaint = Paint().apply {
            color = Color.parseColor("#EEF5F1")
            style = Paint.Style.FILL
        }
        val boxBorder = Paint().apply {
            color = Color.parseColor("#0B6E4F")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(MARGIN_H, footerTop, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 36f, 6f, 6f, boxPaint)
        canvas.drawRoundRect(MARGIN_H, footerTop, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 36f, 6f, 6f, boxBorder)

        val verifyPayload = QrBarcodeGenerator.buildSuratVerificationPayload(surat, settings)
        val qrBitmap = QrBarcodeGenerator.generateQrBitmap(verifyPayload, 220)
        val qrDest = Rect((MARGIN_H + 10).toInt(), (footerTop + 10).toInt(), (MARGIN_H + 74).toInt(), (footerTop + 74).toInt())
        canvas.drawBitmap(qrBitmap, null, qrDest, null)

        val footerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B6E4F")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val textLeft = MARGIN_H + 84f
        canvas.drawText("VERIFIKASI DOKUMEN RESMI • ${settings.appName}", textLeft, footerTop + 20f, footerTitlePaint)
        canvas.drawText("Kode Verifikasi: ${surat.kodeVerifikasi.ifBlank { surat.id.take(10).uppercase() }}", textLeft, footerTop + 33f, footerTextPaint)
        drawWrappedText(
            canvas,
            settings.kopCatatanKaki,
            textLeft,
            footerTop + 40f,
            PAGE_WIDTH - MARGIN_H - textLeft - 10f,
            footerTextPaint
        )

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        outFile
    }

    suspend fun generateLaporanKasPdf(
        context: Context,
        transaksi: List<KasWargaEntity>,
        settings: AppSettings,
        periodeLabel: String
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val outFile = File(dir, "Laporan_Kas_${System.currentTimeMillis()}.pdf")

        val totalMasuk = transaksi.filter { it.jenis == JenisKas.PEMASUKAN.name }.sumOf { it.nominal }
        val totalKeluar = transaksi.filter { it.jenis == JenisKas.PENGELUARAN.name }.sumOf { it.nominal }
        val saldo = totalMasuk - totalKeluar

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawKopSurat(context, canvas, settings) + 18f

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("LAPORAN TRANSPARANSI KAS WARGA", PAGE_WIDTH / 2f, y, headingPaint)
        y += 15f
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Periode: $periodeLabel • RT ${settings.rtNumber} / RW ${settings.rwNumber}", PAGE_WIDTH / 2f, y, subPaint)
        y += 20f

        // Summary Bar
        val boxBg = Paint().apply { color = Color.parseColor("#ECF3EE") }
        canvas.drawRoundRect(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 48f, 6f, 6f, boxBg)
        val sumLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8.5f
        }
        val sumValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B6E4F")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val colW = (PAGE_WIDTH - MARGIN_H * 2) / 3f
        canvas.drawText("Total Pemasukan", MARGIN_H + 12f, y + 18f, sumLabelPaint)
        canvas.drawText(Formatters.rupiah(totalMasuk), MARGIN_H + 12f, y + 36f, sumValPaint)

        canvas.drawText("Total Pengeluaran", MARGIN_H + colW + 12f, y + 18f, sumLabelPaint)
        sumValPaint.color = Color.parseColor("#B91C1C")
        canvas.drawText(Formatters.rupiah(totalKeluar), MARGIN_H + colW + 12f, y + 36f, sumValPaint)

        canvas.drawText("Saldo Akhir Kas", MARGIN_H + colW * 2 + 12f, y + 18f, sumLabelPaint)
        sumValPaint.color = Color.BLACK
        canvas.drawText(Formatters.rupiah(saldo), MARGIN_H + colW * 2 + 12f, y + 36f, sumValPaint)

        y += 64f

        // Table Header
        fun drawTableHeader(c: Canvas, top: Float): Float {
            val hdrBg = Paint().apply { color = Color.parseColor("#0B6E4F") }
            c.drawRect(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, top + 22f, hdrBg)
            val hdrTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            c.drawText("Tanggal", MARGIN_H + 6f, top + 14f, hdrTxt)
            c.drawText("Jenis", MARGIN_H + 74f, top + 14f, hdrTxt)
            c.drawText("Uraian / Kategori", MARGIN_H + 138f, top + 14f, hdrTxt)
            hdrTxt.textAlign = Paint.Align.RIGHT
            c.drawText("Nominal", PAGE_WIDTH - MARGIN_H - 6f, top + 14f, hdrTxt)
            return top + 24f
        }

        y = drawTableHeader(canvas, y)
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.5f
        }
        val rowBorder = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.6f
        }

        transaksi.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 160f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = 44f
                y = drawTableHeader(canvas, y)
            }
            if (idx % 2 == 1) {
                val zebra = Paint().apply { color = Color.parseColor("#F7FAF8") }
                canvas.drawRect(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 22f, zebra)
            }
            rowPaint.color = Color.BLACK
            rowPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(item.tanggal, MARGIN_H + 6f, y + 14f, rowPaint)
            val isMasuk = item.jenis == JenisKas.PEMASUKAN.name
            rowPaint.color = if (isMasuk) Color.parseColor("#0B6E4F") else Color.parseColor("#B91C1C")
            canvas.drawText(if (isMasuk) "Masuk" else "Keluar", MARGIN_H + 74f, y + 14f, rowPaint)
            rowPaint.color = Color.BLACK
            val desc = "${item.kategori}: ${item.uraian}".take(44)
            canvas.drawText(desc, MARGIN_H + 138f, y + 14f, rowPaint)
            rowPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(Formatters.rupiah(item.nominal), PAGE_WIDTH - MARGIN_H - 6f, y + 14f, rowPaint)
            canvas.drawLine(MARGIN_H, y + 22f, PAGE_WIDTH - MARGIN_H, y + 22f, rowBorder)
            y += 22f
        }

        if (y > PAGE_HEIGHT - 160f) {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = 54f
        } else {
            y += 24f
        }

        drawSignatureBlock(
            canvas = canvas,
            centerX = PAGE_WIDTH - MARGIN_H - 95f,
            topY = y,
            jabatan = "Ketua RT ${settings.rtNumber}",
            nama = settings.ketuaRtNama,
            nip = settings.ketuaRtNip,
            sigCode = settings.ketuaRtSignatureCode,
            qrActive = settings.ketuaRtSignatureActive,
            settings = settings
        )

        val qrPayload = "LAPORAN-KAS|${settings.appName}|RT${settings.rtNumber}-RW${settings.rwNumber}|Saldo:${saldo}|${Formatters.todayIso()}"
        val qrBmp = QrBarcodeGenerator.generateQrBitmap(qrPayload, 200)
        canvas.drawBitmap(qrBmp, null, Rect(MARGIN_H.toInt(), y.toInt(), (MARGIN_H + 64).toInt(), (y + 64).toInt()), null)
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8f
        }
        canvas.drawText("Verifikasi Laporan Kas • ${settings.appName}", MARGIN_H, y + 76f, notePaint)

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        outFile
    }

    private fun drawKopSurat(context: Context, canvas: Canvas, settings: AppSettings): Float {
        val logoBitmap = loadKopLogoBitmap(context, settings)
        val logoSize = 56
        val logoTop = 36
        if (logoBitmap != null) {
            val dest = Rect(MARGIN_H.toInt(), logoTop, (MARGIN_H + logoSize).toInt(), logoTop + logoSize)
            canvas.drawBitmap(logoBitmap, null, dest, null)
        }

        val textCenterX = if (logoBitmap != null) (PAGE_WIDTH + logoSize) / 2f else PAGE_WIDTH / 2f
        val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val p3 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B6E4F")
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pAddr = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        var ty = 46f
        canvas.drawText(settings.effectiveKopBaris1(), textCenterX, ty, p1)
        ty += 14f
        canvas.drawText(settings.effectiveKopBaris2(), textCenterX, ty, p2)
        ty += 15f
        canvas.drawText(settings.effectiveKopBaris3(), textCenterX, ty, p3)
        ty += 13f
        canvas.drawText(settings.effectiveKopAlamat(), textCenterX, ty, pAddr)

        val lineY = maxOf(ty + 10f, (logoTop + logoSize + 8).toFloat())
        val thick = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2.2f
        }
        val thin = Paint().apply {
            color = Color.BLACK
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_H, lineY, PAGE_WIDTH - MARGIN_H, lineY, thick)
        canvas.drawLine(MARGIN_H, lineY + 3.2f, PAGE_WIDTH - MARGIN_H, lineY + 3.2f, thin)
        return lineY + 8f
    }

    private fun drawSignatureBlock(
        canvas: Canvas,
        centerX: Float,
        topY: Float,
        jabatan: String,
        nama: String,
        nip: String,
        sigCode: String,
        qrActive: Boolean,
        settings: AppSettings
    ) {
        val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(jabatan, centerX, topY, rolePaint)

        if (qrActive) {
            val payload = QrBarcodeGenerator.buildSignatureBarcodePayload(jabatan, nama, nip, sigCode, settings)
            val qrBmp = QrBarcodeGenerator.generateQrBitmap(payload, 200)
            val qrSize = 62
            val left = (centerX - qrSize / 2f).toInt()
            val top = (topY + 8f).toInt()
            canvas.drawBitmap(qrBmp, null, Rect(left, top, left + qrSize, top + qrSize), null)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B6E4F")
                textSize = 7f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Ditandatangani Digital", centerX, topY + 78f, badgePaint)
        }

        val nameY = topY + 94f
        canvas.drawText(nama, centerX, nameY, namePaint)
        val w = namePaint.measureText(nama)
        canvas.drawLine(centerX - w / 2f, nameY + 2f, centerX + w / 2f, nameY + 2f, Paint().apply {
            color = Color.BLACK
            strokeWidth = 0.8f
        })
        if (nip.isNotBlank()) {
            canvas.drawText(nip, centerX, nameY + 13f, subPaint)
        }
    }

    private fun loadKopLogoBitmap(context: Context, settings: AppSettings): Bitmap? {
        val customPath = settings.instansiLogoPath.ifBlank { settings.appLogoPath }
        if (customPath.isNotBlank()) {
            val f = File(customPath)
            if (f.exists()) {
                BitmapFactory.decodeFile(f.absolutePath)?.let { return it }
            }
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_default_logo)
        }.getOrNull()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    suspend fun renderPdfFirstPageThumbnail(pdfFile: File): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    renderer.openPage(0).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun openPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Buka Dokumen PDF"))
        }.onFailure {
            shareFile(context, file, "application/pdf", "Bagikan Dokumen PDF")
        }
    }
}
