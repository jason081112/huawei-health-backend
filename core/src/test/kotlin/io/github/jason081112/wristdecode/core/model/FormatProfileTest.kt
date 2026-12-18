package io.github.jason081112.wristdecode.core.model

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatProfileTest {

    private fun profile(json: String, type: Int? = null): FormatProfile =
        FormatProfileDetector.detect(JsonParser.parseString(json).asJsonObject, type)

    @Test
    fun `motion 2025 single attribute`() {
        assertEquals(FormatProfile.HUAWEI_2025_ATTRIBUTE,
            profile("""{"attribute":"someBase64LikeString"}"""))
    }

    @Test
    fun `detail plus summary is 2026`() {
        assertEquals(FormatProfile.HUAWEI_2026_DETAIL_SUMMARY,
            profile("""{"detailData":"00FF","summaryData":{"count":10}}"""))
    }

    @Test
    fun `sample sequence detailData without summary at blob type`() {
        assertEquals(FormatProfile.SAMPLE_SEQUENCE,
            profile("""{"detailData":"AA","type":700004}""", 700004))
        assertEquals(FormatProfile.SAMPLE_SEQUENCE,
            profile("""{"detailData":"AA"}""", 700013))
    }

    @Test
    fun `health detail has samplePoints`() {
        assertEquals(FormatProfile.HEALTH_DETAIL,
            profile("""{"samplePoints":[{"key":"K","value":"1"}]}"""))
    }

    @Test
    fun `unknown otherwise`() {
        assertEquals(FormatProfile.UNKNOWN, profile("""{"foo":"bar"}"""))
    }
}
