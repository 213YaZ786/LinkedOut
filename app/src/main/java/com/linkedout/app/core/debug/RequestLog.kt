package com.linkedout.app.core.debug

import com.linkedout.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * An in memory record of every request LinkedOut makes and what came back.
 *
 * Exists so a failure can be reported with evidence instead of a description.
 * Bounded to [CAPACITY] entries, kept in memory only, never written anywhere
 * unless you explicitly export it, and it stores no identifiers beyond the URLs
 * the app itself requested.
 */
class RequestLog {

    data class Entry(
        val atMillis: Long,
        val kind: Kind,
        val url: String,
        val httpStatus: Int? = null,
        val bodyBytes: Int? = null,
        val durationMillis: Long? = null,
        val outcome: String,
        val detail: String? = null,
        /**
         * Its own id, the next number, as https://raw.githubusercontent.com/ChuckerTeam/chucker/main/library/src/main/kotlin/com/chuckerteam/chucker/internal/data/entity/HttpTransaction.kt#HttpTransaction
         * not ported: Status, setRequestHeaders, setGraphQlOperationName, getParsedRequestHeaders, getParsedResponseHeaders,
         * getRequestHeadersString, setResponseHeaders, getResponseHeadersString, toHttpHeaderList, formatBody, spanBody,
         * formatBytes, getFormattedRequestBody, getSpannedRequestBody, getFormattedResponseBody, getSpannedResponseBody,
         * populateUrl, getFormattedUrl, getFormattedPath, getRequestTotalSize, getResponseTotalSize, getHarResponseBodySize,
         * hasTheSameContent, copyForUpdate (platform: no Room database, no HTTP headers or bodies kept here)
         */
        val id: Long = nextId.incrementAndGet()
    )

    /** SESSION is the guest cookie warm up, which is not a read of a page. */
    enum class Kind { PROBE, PROFILE, PAGE, RSS, PARSE, THREAD, LIST, MEDIA, SESSION }

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    /**
     * The last page body the app actually received, and the address it came
     * from. One at a time, replaced on every fetch, never written to disk
     * unless you press Save.
     *
     * It exists because every parser so far was written against a page saved
     * by a browser, and a browser runs the page's script while this app does
     * not. When a selector finds nothing, the first question is whether the
     * markup is absent from what arrived or whether the reader is looking in
     * the wrong place, and nothing else can answer it.
     */
    private val _lastBody = MutableStateFlow<Body?>(null)
    val lastBody: StateFlow<Body?> = _lastBody.asStateFlow()

    data class Body(val url: String, val text: String)

    fun keepBody(url: String, text: String) {
        _lastBody.value = Body(url, text)
    }

    fun record(entry: Entry) {
        _entries.value = (_entries.value + entry).takeLast(CAPACITY)
        // Debug builds only: lets a session on an emulator be followed live.
        if (BuildConfig.DEBUG) {
            android.util.Log.d("LinkedOut", "${entry.kind} ${entry.outcome} | ${entry.url}" +
                (entry.httpStatus?.let { " | http $it" } ?: "") + (entry.durationMillis?.let { " | ${it}ms" } ?: "") +
                (entry.detail?.let { " | $it" } ?: ""))
        }
    }

    fun record(
        kind: Kind,
        url: String,
        outcome: String,
        httpStatus: Int? = null,
        bodyBytes: Int? = null,
        durationMillis: Long? = null,
        detail: String? = null
    ) = record(
        Entry(
            atMillis = System.currentTimeMillis(),
            kind = kind,
            url = url,
            httpStatus = httpStatus,
            bodyBytes = bodyBytes,
            durationMillis = durationMillis,
            outcome = outcome,
            detail = detail
        )
    )

    fun clear() {
        _entries.value = emptyList()
        _lastBody.value = null
    }

    /** Plain text, newest last, suitable for pasting anywhere. */
    fun render(): String {
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return buildString {
            appendLine("LinkedOut request log")
            appendLine("entries: ${_entries.value.size}")
            appendLine("=".repeat(60))
            _entries.value.forEach { e ->
                appendLine("[${stamp.format(Date(e.atMillis))}] ${e.kind}  ${e.outcome}")
                appendLine("  url: ${e.url}")
                val meta = buildList {
                    e.httpStatus?.let { add("http $it") }
                    e.durationMillis?.let { add("${it}ms") }
                    e.bodyBytes?.let { add("$it bytes") }
                }
                if (meta.isNotEmpty()) appendLine("  ${meta.joinToString("  ")}")
                e.detail?.let { appendLine("  $it") }
                appendLine()
            }
        }
    }

    private companion object {
        val nextId = AtomicLong()
        const val CAPACITY = 300
    }
}
