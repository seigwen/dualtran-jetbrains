package dev.seigwen.dualtran

/**
 * Feedback channel (FEEDBACK SPEC 1.0.0, rules F1–F4).
 *
 * Pure builders — no IntelliJ import — so the URLs, the diagnostics block and
 * the version stamp are unit-testable. The Configurable renders a labelled
 * button that calls [issueUrl] / [mailtoUrl] through BrowserUtil.
 *
 * Red line (asserted negatively in DualTranFeedbackTest): the artifacts NEVER
 * carry an API key, a custom endpoint, editor text or a project path. Only the
 * host, the plugin version and the platform reach the form.
 */
object DualTranFeedback {

    const val EMAIL = "seigwen@gmail.com"
    const val REPO = "seigwen/dualtran-jetbrains"
    const val HOST = "JetBrains IDEs"

    /** Kept equal to `version` in build.gradle.kts; the test fails when the two drift. */
    const val VERSION = "0.2.0"

    private const val MAX_URL = 1800

    /** The diagnostics block the user sees in the form / email body. */
    fun diagnostics(
        version: String = VERSION,
        platform: String = platformLabel(),
        hostVersion: String? = null,
    ): String {
        val host = if (hostVersion.isNullOrBlank()) HOST else "$HOST $hostVersion"
        return listOf(
            "### What happened",
            "<!-- Describe the problem here -->",
            "",
            "### Diagnostics",
            "- Host: ${host.take(120)}",
            "- DualTran: ${version.take(40)}",
            "- Platform: ${platform.take(120)}",
        ).joinToString("\n")
    }

    fun issueUrl(version: String = VERSION, platform: String = platformLabel()): String {
        val body = diagnostics(version = version, platform = platform)
        return fit(
            "https://github.com/$REPO/issues/new" +
                "?title=" + encode("[JetBrains IDEs] Bug report") +
                "&body=" + encode(body),
        )
    }

    fun mailtoUrl(version: String = VERSION, platform: String = platformLabel()): String {
        val subject = "[DualTran for $HOST $version] Feedback"
        val body = diagnostics(version = version, platform = platform)
        return fit("mailto:$EMAIL?subject=${encode(subject)}&body=${encode(body)}")
    }

    /** "Linux 6.8", "Windows 11", … — best effort, never throws. */
    fun platformLabel(): String {
        val os = System.getProperty("os.name") ?: return "unknown"
        val version = System.getProperty("os.version") ?: ""
        return if (version.isBlank()) os else "$os $version"
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

    private fun fit(url: String): String {
        if (url.length <= MAX_URL) return url
        val marker = "%0A%0A###%20Diagnostics"
        val cut = url.lastIndexOf(marker)
        return if (cut > 0) url.substring(0, cut) else url.substring(0, MAX_URL)
    }
}
