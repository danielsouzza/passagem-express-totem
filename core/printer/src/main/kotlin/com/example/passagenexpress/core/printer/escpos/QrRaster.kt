package com.example.passagenexpress.core.printer.escpos

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Gera um QR code como raster ESC/POS (`GS v 0`). O QR é desenhado no app (ZXing) em vez do
 * comando nativo `GS ( k`, que nem toda 58mm genérica suporta. Cada módulo vira um bloco
 * inteiro de dots (sem reamostragem), então o código sai nítido.
 */
internal object QrRaster {

    /**
     * @param maxWidth largura máxima em dots (o QR fica centralizado nessa caixa pelo `align`).
     * @return bytes prontos, ou null se o conteúdo estiver vazio ou não couber num QR.
     */
    fun toRaster(content: String?, maxWidth: Int): ByteArray? {
        if (content.isNullOrBlank()) return null
        val matrix = runCatching {
            QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                0,
                0,
                mapOf(
                    EncodeHintType.MARGIN to 1,
                    EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                    EncodeHintType.CHARACTER_SET to "UTF-8",
                ),
            )
        }.getOrNull() ?: return null

        val modules = matrix.width
        val scale = (maxWidth / modules).coerceIn(1, MAX_SCALE)
        val size = modules * scale
        val bytesPerRow = (size + 7) / 8
        val data = ByteArray(bytesPerRow * size)
        for (y in 0 until size) {
            val my = y / scale
            for (x in 0 until size) {
                if (matrix.get(x / scale, my)) {
                    val i = y * bytesPerRow + (x / 8)
                    data[i] = (data[i].toInt() or (0x80 ushr (x % 8))).toByte()
                }
            }
        }
        val header = byteArrayOf(
            0x1D, 0x76, 0x30, 0x00,
            (bytesPerRow and 0xFF).toByte(), ((bytesPerRow ushr 8) and 0xFF).toByte(),
            (size and 0xFF).toByte(), ((size ushr 8) and 0xFF).toByte(),
        )
        return header + data
    }

    /** Módulos maiores que isso só desperdiçam papel. */
    private const val MAX_SCALE = 8
}
