package com.example

import com.example.data.remote.BanglaSubtitleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local unit tests for core utility & Bangla subtitle engine logic.
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun parseSubtitleCues_supportsSrtAndAssFormats() {
        val srt = """
            1
            00:00:01,500 --> 00:00:04,000
            <i>Long live, long live.</i>

            2
            00:00:05,000 --> 00:00:07,200
            Where are you going?
        """.trimIndent()

        val srtCues = BanglaSubtitleEngine.parseSubtitleCues(srt)
        assertEquals(2, srtCues.size)
        assertEquals("00:00:01.500", srtCues[0].startVtt)
        assertEquals("Long live, long live.", srtCues[0].text)

        val ass = """
            [Script Info]
            Title: Test
            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:02.10,0:00:05.30,Default,,0,0,0,,{\i1}Merhaba\Nnasilsin?
        """.trimIndent()

        val assCues = BanglaSubtitleEngine.parseSubtitleCues(ass)
        assertEquals(1, assCues.size)
        assertEquals("00:00:02.100", assCues[0].startVtt)
        assertEquals("Merhaba\nnasilsin?", assCues[0].text)

        val paddedBlankSrt = "1\n00:00:01,000 --> 00:00:02,000\nFirst line\n   \n2\n00:00:03,000 --> 00:00:04,000\nSecond line"
        val paddedCues = BanglaSubtitleEngine.parseSubtitleCues(paddedBlankSrt)
        assertEquals(2, paddedCues.size)
        assertEquals("First line", paddedCues[0].text)
        assertEquals("Second line", paddedCues[1].text)
    }

    @Test
    fun isActuallyBengaliSubtitle_rejectsMixedEnglishWithSingleBanglaCredit() {
        val mixedSrt = """
            1
            00:00:00,500 --> 00:00:02,000
            অনুবাদ: টেস্ট ক্রেডিট

            2
            00:00:02,500 --> 00:00:04,000
            Long live, long live.

            3
            00:00:04,500 --> 00:00:06,000
            Who is at the door?

            4
            00:00:06,500 --> 00:00:08,000
            Don't open it!

            5
            00:00:08,500 --> 00:00:10,000
            Run away now.
        """.trimIndent()

        val mixedCues = BanglaSubtitleEngine.parseSubtitleCues(mixedSrt)
        assertFalse(BanglaSubtitleEngine.isActuallyBengaliSubtitle(mixedCues))

        val genuineBnSrt = """
            1
            00:00:01,000 --> 00:00:03,000
            কে ওখানে দাঁড়িয়ে আছে?

            2
            00:00:03,500 --> 00:00:05,500
            দরজাটা একদম খুলবে না!

            3
            00:00:06,000 --> 00:00:08,000
            তাড়াতাড়ি এখান থেকে পালাও।
        """.trimIndent()

        val bnCues = BanglaSubtitleEngine.parseSubtitleCues(genuineBnSrt)
        assertTrue(BanglaSubtitleEngine.isActuallyBengaliSubtitle(bnCues))
    }

    @Test
    fun parseMarkedBatch_handlesAsciiAndBengaliDigits() {
        val raw = "@@0@@ দীর্ঘজীবী হোন।\n@@ ১ @@ তুমি কোথায় যাচ্ছ?"
        val parsed = BanglaSubtitleEngine.parseMarkedBatch(raw)
        assertEquals("দীর্ঘজীবী হোন।", parsed[0])
        assertEquals("তুমি কোথায় যাচ্ছ?", parsed[1])
    }
}

