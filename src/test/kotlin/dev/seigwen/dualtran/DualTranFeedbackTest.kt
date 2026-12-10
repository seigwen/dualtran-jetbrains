package dev.seigwen.dualtran

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.util.Properties

/**
 * FEEDBACK SPEC 1.0.0 (rules F1–F4).
 *
 * The URL builders are pure; the settings form cannot be constructed without a
 * running IDE, so its wiring is asserted from the shipped source (the same file
 * the plugin compiles). The resource-bundle check covers all 38 locales.
 */
class DualTranFeedbackTest {

    private fun query(url: String): Map<String, String> {
        val raw = url.substringAfter('?', "")
        require(raw.isNotEmpty()) { "no query in $url" }
        return raw.split("&").associate {
            val (key, value) = it.split("=", limit = 2)
            key to URLDecoder.decode(value, "UTF-8")
        }
    }

    @Test
    fun `issue url points at this repository and carries diagnostics`() {
        val url = DualTranFeedback.issueUrl(version = "0.2.0", platform = "Linux 6.8")
        assertTrue(url.startsWith("https://github.com/${DualTranFeedback.REPO}/issues/new?"))
        val params = query(url)
        val body = params.getValue("body")
        assertTrue(params.getValue("title").contains("JetBrains"))
        assertTrue(body.contains(DualTranFeedback.HOST))
        assertTrue(body.contains("0.2.0"))
        assertTrue(body.contains("Platform: Linux 6.8"))
        assertTrue(url.length <= 1800)
    }

    @Test
    fun `mailto fallback addresses the published support mailbox`() {
        val url = DualTranFeedback.mailtoUrl(version = "0.2.0", platform = "Linux")
        assertTrue(url.startsWith("mailto:${DualTranFeedback.EMAIL}?"))
        val params = query(url)
        assertTrue(params.getValue("subject").contains("0.2.0"))
        assertTrue(params.getValue("body").contains(DualTranFeedback.HOST))
    }

    @Test
    fun `prefill never carries a key or an endpoint`() {
        val issue = DualTranFeedback.issueUrl()
        val mailto = DualTranFeedback.mailtoUrl()
        for (needle in listOf("apiKey", "api_key", "Bearer ", "sk-live-abcdef123456")) {
            assertFalse(issue.contains(needle))
            assertFalse(mailto.contains(needle))
        }
        assertFalse(DualTranFeedback.diagnostics(platform = "Linux sk-live-abcdef123456").contains("http://"))
        assertFalse(DualTranFeedback.diagnostics(platform = "Linux sk-live-abcdef123456").contains("https://"))
    }

    @Test
    fun `version stamp equals the gradle version`() {
        val build = File("build.gradle.kts").readText()
        val declared = Regex("""^version\s*=\s*"([^"]+)"""", RegexOption.MULTILINE).find(build)?.groupValues?.get(1)
        assertEquals("build.gradle.kts version changed without DualTranFeedback.VERSION", declared, DualTranFeedback.VERSION)
    }

    @Test
    fun `every locale bundle carries the four feedback keys`() {
        val keys = listOf("btnFeedback", "feedbackIntro", "feedbackOpenIssue", "feedbackSendEmail")
        val locales = listOf(
            "af", "ar", "ca", "cs", "da", "de", "el", "en", "es", "fa", "fi", "fr", "he", "hi", "hr",
            "hu", "is", "it", "ja", "ko", "lv", "nl", "no", "pl", "pt_BR", "pt_PT", "ro", "ru", "sl",
            "sr", "sv", "th", "tr", "ug", "uk", "vi", "zh_CN", "zh_TW",
        )
        for (code in locales) {
            val resource = if (code == "en") "messages/DualTranBundle.properties" else "messages/DualTranBundle_$code.properties"
            val stream = javaClass.classLoader.getResourceAsStream(resource)
            assertTrue("missing bundle $resource", stream != null)
            val properties = Properties()
            stream!!.use { properties.load(java.io.InputStreamReader(it, Charsets.UTF_8)) }
            for (key in keys) {
                val value = properties.getProperty(key)
                assertTrue("$code: $key is blank", !value.isNullOrBlank())
            }
            if (!code.startsWith("zh") && !code.startsWith("ja")) {
                val text = keys.joinToString(" ") { properties.getProperty(it) ?: "" }
                assertFalse("$code contains CJK", Regex("[\\u4e00-\\u9fff]").containsMatchIn(text))
            }
        }
        assertEquals("反馈问题", Properties().also {
            javaClass.classLoader.getResourceAsStream("messages/DualTranBundle_zh_CN.properties")!!
                .use { stream -> it.load(java.io.InputStreamReader(stream, Charsets.UTF_8)) }
        }.getProperty("btnFeedback"))
    }

    @Test
    fun `the settings form renders and wires both feedback buttons`() {
        val source = File("src/main/kotlin/dev/seigwen/dualtran/DualTranConfigurable.kt").readText()
        assertTrue("the form does not add the feedback row", source.contains(".addComponent(feedbackPanel())"))
        assertTrue("the issue button is not wired", source.contains("BrowserUtil.browse(DualTranFeedback.issueUrl())"))
        assertTrue("the email button is not wired", source.contains("BrowserUtil.browse(DualTranFeedback.mailtoUrl())"))
    }
}
