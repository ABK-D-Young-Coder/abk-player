package com.example

import com.example.common.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class AbkFormattersUnitTest {

    @Test
    fun `formatDuration handles minutes and hours`() {
        assertEquals("00:00", Formatters.formatDuration(0L))
        assertEquals("03:45", Formatters.formatDuration(225_000L))
        assertEquals("1:05:09", Formatters.formatDuration(3_909_000L))
    }

    @Test
    fun `formatFileSize formats KB MB GB cleanly`() {
        assertEquals("0 B", Formatters.formatFileSize(0L))
        assertEquals("512 B", Formatters.formatFileSize(512L))
        assertEquals("2.5 MB", Formatters.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun `formatResolution maps standard video heights`() {
        assertEquals("4K", Formatters.formatResolution(3840, 2160))
        assertEquals("1080p", Formatters.formatResolution(1920, 1080))
        assertEquals("720p", Formatters.formatResolution(1280, 720))
        assertEquals("", Formatters.formatResolution(0, 0))
    }
}
