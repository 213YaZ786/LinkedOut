package com.linkedout.app.data.linkedin

import com.linkedout.app.core.common.Outcome
import com.linkedout.app.core.debug.RequestLog
import com.linkedout.app.core.network.ErrorMapper
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs the read of a server page, parse included: a Throwable out of it is logged and answered as a failure,
 * so a page LinkedIn changes, or a hostile one, never reaches the screen as a crash.
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/data/html/HtmlSource.kt#fetchTimeline
 * not ported: fetchTimeline's throttle, request, status mapping and logging of a good page (LinkedInSource and
 * JobsSource do them before the parse, each in its own way); only its catch is taken
 */
internal inline fun <T> readPage(
    log: RequestLog,
    kind: RequestLog.Kind,
    url: String,
    read: () -> Outcome<T>
): Outcome<T> {
    val startedAt = System.nanoTime()
    return try {
        read()
    } catch (t: Throwable) {
        // Leaving the screen cancels the read. That is not a failure of
        // the host and must not be logged or recorded as one.
        if (t is CancellationException) throw t
        log.record(
            kind = kind,
            url = url,
            outcome = "parse failure",
            durationMillis = (System.nanoTime() - startedAt) / 1_000_000,
            detail = "${t::class.java.simpleName}: ${t.message}"
        )
        Outcome.Failure(ErrorMapper.fromThrowable(LinkedInHost.HOST, t))
    }
}
