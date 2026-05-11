package com.example.mycarstats

import com.example.mycarstats.data.can.GemmaModel
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalModelTest {

    @Test
    fun `test GemmaModel filenames`() {
        assertEquals("gemma-4-e2b.litertlm", GemmaModel.E2B.fileName)
        assertEquals("gemma-4-e4b.litertlm", GemmaModel.E4B.fileName)
    }

    @Test
    fun `test GemmaModel display names`() {
        assertEquals("Gemma 4 E2B IT", GemmaModel.E2B.displayName)
        assertEquals("Gemma 4 E4B IT", GemmaModel.E4B.displayName)
    }
}
