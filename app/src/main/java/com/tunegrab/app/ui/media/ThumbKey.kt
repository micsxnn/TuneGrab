package com.tunegrab.app.ui.media

import java.security.MessageDigest

/**
 * Chave de cache da miniatura de vídeo (v0.25.0). Pura de propósito: sem
 * Android aqui, dá pra testar na JVM. Mesma uri + mesmo mtime devolve sempre
 * a mesma chave; uri em branco devolve vazio (não há o que cachear).
 */
object ThumbKey {

    private const val SEPARATOR = "@"

    fun of(uri: String, lastModifiedMs: Long = 0L): String {
        if (uri.isBlank()) return ""
        return sha1(uri + SEPARATOR + lastModifiedMs)
    }

    private fun sha1(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray())
        val out = StringBuilder(digest.size * 2)
        for (byte in digest) {
            val value = byte.toInt() and 0xFF
            out.append(HEX[value ushr 4]).append(HEX[value and 0x0F])
        }
        return out.toString()
    }

    private val HEX = "0123456789abcdef".toCharArray()
}
