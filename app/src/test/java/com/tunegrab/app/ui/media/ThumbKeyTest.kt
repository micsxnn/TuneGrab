package com.tunegrab.app.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbKeyTest {

    @Test
    fun `mesma uri e mesmo mtime dao a mesma chave`() {
        val a = ThumbKey.of("content://media/1", 1_700_000_000_000L)
        val b = ThumbKey.of("content://media/1", 1_700_000_000_000L)
        assertEquals(a, b)
    }

    @Test
    fun `uri diferente muda a chave`() {
        assertNotEquals(ThumbKey.of("content://media/1"), ThumbKey.of("content://media/2"))
    }

    @Test
    fun `arquivo regravado muda a chave`() {
        assertNotEquals(ThumbKey.of("file:///a.mp4", 10), ThumbKey.of("file:///a.mp4", 11))
    }

    @Test
    fun `uri em branco nao gera chave`() {
        assertEquals("", ThumbKey.of(""))
        assertEquals("", ThumbKey.of("   "))
    }

    @Test
    fun `chave tem 40 hex`() {
        val key = ThumbKey.of("content://media/1")
        assertEquals(40, key.length)
        assertTrue(key.all { it in '0'..'9' || it in 'a'..'f' })
    }
}
