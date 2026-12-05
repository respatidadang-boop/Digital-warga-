package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.AppSettings
import com.example.data.model.SuratPengantarEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrBarcodeGenerator {

    fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
        )
        val matrix = QRCodeWriter().encode(content.ifBlank { "DIGITAL WARGA" }, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    fun generateCode128Bitmap(content: String, widthPx: Int = 480, heightPx: Int = 100): Bitmap {
        val sanitized = content.replace(Regex("[^A-Za-z0-9\\-_.]"), "").ifBlank { "DIGITAL-WARGA" }
        val matrix = MultiFormatWriter().encode(sanitized, BarcodeFormat.CODE_128, widthPx, heightPx)
        val pixels = IntArray(widthPx * heightPx)
        for (y in 0 until heightPx) {
            val offset = y * widthPx
            for (x in 0 until widthPx) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
        }
    }

    fun buildSuratVerificationPayload(surat: SuratPengantarEntity, settings: AppSettings): String {
        return buildString {
            appendLine("VERIFIKASI SURAT RESMI - ${settings.appName}")
            appendLine("Nomor: ${surat.nomorSurat}")
            appendLine("Jenis: ${surat.jenisSurat}")
            appendLine("Pemohon: ${surat.namaPemohon}")
            appendLine("NIK: ${surat.nik}")
            appendLine("Wilayah: RT ${settings.rtNumber}/RW ${settings.rwNumber}, ${settings.kelurahan}")
            appendLine("Disetujui: ${surat.tanggalDisetujui}")
            appendLine("Penandatangan: ${surat.penandatangan}")
            append("Kode Validasi: ${surat.kodeVerifikasi}")
        }
    }

    fun buildSignatureBarcodePayload(
        jabatan: String,
        namaPejabat: String,
        nip: String,
        signatureCode: String,
        settings: AppSettings
    ): String {
        return "TTD-DIGITAL|$jabatan|${namaPejabat}|$nip|$signatureCode|RT${settings.rtNumber}-RW${settings.rwNumber}|${settings.appName}"
    }
}
