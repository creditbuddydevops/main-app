package `in`.org.creditbuddy.app.telemetry

import java.security.MessageDigest

/** Groups the same crash together (dashboard "issues" use this as the doc id). */
object Fingerprint {
    fun of(t: Throwable): String {
        val root = generateSequence(t) { it.cause }.last()
        val frames = root.stackTrace.take(3).joinToString("|") { "${it.className}.${it.methodName}" }
        val raw = "${root.javaClass.name}|$frames"
        return MessageDigest.getInstance("SHA-1")
            .digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
    }
}

/** Strips PII/secrets before anything leaves the phone. */
object Scrubber {
    private val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val indianPhone = Regex("(?<!\\d)(\\+91[\\s-]?)?[6-9]\\d{9}(?!\\d)")
    private val bearer = Regex("(?i)bearer\\s+[A-Za-z0-9._~+/=-]+")
    private val secrets = Regex("(?i)(token|authorization|api[_-]?key|password|secret)(\"?\\s*[:=]\\s*\"?)[^\\s\"&,]+")

    fun scrub(s: String): String = s
        .replace(bearer, "Bearer [redacted]")
        .replace(secrets, "$1$2[redacted]")
        .replace(email, "[email]")
        .replace(indianPhone, "[phone]")
}
