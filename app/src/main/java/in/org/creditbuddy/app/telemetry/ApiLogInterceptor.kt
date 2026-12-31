package `in`.org.creditbuddy.app.telemetry

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Add to your OkHttpClient:  .addInterceptor(ApiLogInterceptor())
 * Logs failures (4xx/5xx/timeouts/no network) always, successes sampled.
 * URLs are logged as templates (/users/{id}) with no query string, so the
 * dashboard can group by endpoint and no tokens/PII leak through query params.
 */
class ApiLogInterceptor : Interceptor {
    private val idSegment = Regex("^(\\d+|[0-9a-fA-F]{8}-[0-9a-fA-F-]{27}|[0-9a-fA-F]{24,})$")

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val url = template(req.url)
        val start = System.nanoTime()
        try {
            val res = chain.proceed(req)
            val ms = (System.nanoTime() - start) / 1_000_000
            Telemetry.apiCall(req.method, url, res.code, ms, null, res.body?.contentLength())
            return res
        } catch (e: Exception) {
            val ms = (System.nanoTime() - start) / 1_000_000
            Telemetry.apiCall(req.method, url, null, ms, e, null)
            throw e
        }
    }

    private fun template(u: HttpUrl): String {
        val path = u.pathSegments.joinToString("/") { if (idSegment.matches(it)) "{id}" else it }
        return "${u.host}/$path"
    }
}
