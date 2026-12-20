package com.anasgdxj.princekeyboard.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ShortcutFileCodecTest {
    @Test
    fun parsesHeadersQuotedCommasAndEmbeddedNewlines() {
        val csv = "key,value\r\nhello,\"Hello, world\"\r\nmultiline,\"first line\nsecond line\"\r\n"
        val entries = ShortcutFileCodec.parseCsv(csv)

        assertEquals(2, entries.size)
        assertEquals(KeyboardShortcut("hello", "Hello, world"), entries[0])
        assertEquals(KeyboardShortcut("multiline", "first line\nsecond line"), entries[1])
    }

    @Test
    fun exportsAndParsesCsvWithoutLosingEscapedQuotes() {
        val original = listOf(
            KeyboardShortcut("quote", "Say \"hello\""),
            KeyboardShortcut("comma", "one,two")
        )

        assertEquals(original, ShortcutFileCodec.parseCsv(ShortcutFileCodec.encodeCsv(original)))
    }

    @Test
    fun duplicateKeysAreMergedCaseInsensitively() {
        val entries = ShortcutFileCodec.parseCsv("key,value\nHi,first\nhi,second\n")

        assertEquals(1, entries.size)
        assertEquals(KeyboardShortcut("hi", "second"), entries.single())
    }

    @Test
    fun rejectsMalformedQuotedCsv() {
        assertThrows(IllegalArgumentException::class.java) {
            ShortcutFileCodec.parseCsv("key,value\nshort,\"unfinished")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ShortcutFileCodec.parseCsv("key,value\nshort,\"quoted\"tail")
        }
    }

    @Test
    fun rejectsOversizedEntries() {
        val tooLong = "x".repeat(129)
        assertThrows(IllegalArgumentException::class.java) {
            ShortcutFileCodec.normalize(listOf(KeyboardShortcut(tooLong, "value")))
        }
    }
}
