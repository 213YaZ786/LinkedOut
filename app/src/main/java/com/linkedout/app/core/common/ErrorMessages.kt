package com.linkedout.app.core.common

/**
 * Turns an AppError into something a human reads, plus the action that
 * actually helps. Kept out of the UI so it can be unit tested and localised.
 * The explanation is one short fact, or empty when the headline says it all (then nothing is drawn for it).
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/common/ErrorMessages.kt#ErrorPresentation
 */
data class ErrorPresentation(
    val headline: String,
    val explanation: String,
    val action: ErrorAction
)

/**
 * Try again, the activity log, or nothing to do but wait. OPEN_LOG is drawn as Try again on a page (ErrorPanel): the
 * log is for reporting a problem and stays in Settings.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/common/ErrorMessages.kt#ErrorAction
 */
enum class ErrorAction { RETRY, OPEN_LOG, NONE }

/**
 * A vanity name fit to print, or null. Blank when a post page hit the wall and
 * no profile was involved, and a host name when the mapper had nothing better
 * to pass, which is why the dot is tested.
 */
private fun named(handle: String): String? =
    handle.takeIf { it.isNotBlank() && !it.contains('.') }

/**
 * No status code, host, number of seconds, selector set, exception text or pointer to the activity log in what a
 * reader sees (the user, 2026-12-02, "ban, remove, everywhere"): the headline alone, or a line only when it is
 * something the reader can do. LinkedIn's own reasons (a sign in wall, an empty page) go to the activity log.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/core/common/ErrorMessages.kt#present
 * not ported: PageNotFound and PageUnavailable (LinkedOut's mapper keeps AccountNotFound(host) for a call with no
 * handle, which FeedRepository reads to retry a person as a company: [named] tells the page from the profile instead).
 */
fun AppError.present(): ErrorPresentation = when (this) {
    AppError.Offline -> ErrorPresentation(
        headline = "You are offline",
        explanation = "",
        action = ErrorAction.RETRY
    )

    is AppError.DnsFailure -> ErrorPresentation(
        headline = "Can't reach LinkedIn",
        explanation = "",
        action = ErrorAction.RETRY
    )

    is AppError.TlsFailure -> ErrorPresentation(
        headline = "The connection is not secure",
        explanation = "",
        action = ErrorAction.OPEN_LOG
    )

    is AppError.Timeout -> ErrorPresentation(
        headline = "LinkedIn is slow to answer",
        explanation = "",
        action = ErrorAction.RETRY
    )

    is AppError.ClientRefused -> if (status == 999) {
        // LinkedIn's denial code. It is aimed at the address you are reading
        // from, not at this profile, and asking again is what makes it last
        // longer, which is why this offers nothing to tap.
        ErrorPresentation(
            headline = "LinkedIn is blocking guests",
            explanation = "Try again in a few minutes",
            action = ErrorAction.NONE
        )
    } else {
        ErrorPresentation(
            headline = if (status == 200) "LinkedIn's page couldn't be read" else "LinkedIn refused the request",
            explanation = "",
            action = ErrorAction.OPEN_LOG
        )
    }

    is AppError.ChallengeRequired -> when (kind) {
        ChallengeKind.WAF_BLOCK -> ErrorPresentation(
            headline = "LinkedIn is blocking the app",
            explanation = "Try again later",
            action = ErrorAction.NONE
        )
        else -> ErrorPresentation(
            headline = "LinkedIn asked for a sign in",
            explanation = "",
            action = ErrorAction.RETRY
        )
    }

    // No automatic retry exists, so this must not promise one: the throttle
    // sends nothing until the cooldown is over.
    is AppError.RateLimited -> ErrorPresentation(
        headline = "Asked to slow down",
        explanation = "Try again in a few minutes",
        action = ErrorAction.NONE
    )

    is AppError.ServerError -> ErrorPresentation(
        headline = "LinkedIn is having trouble",
        explanation = "",
        action = ErrorAction.RETRY
    )

    // The mapper falls back to the host when a 404 arrives with no handle in
    // hand: the page is named then, never the host.
    is AppError.AccountNotFound -> if (named(handle) != null) ErrorPresentation(
        headline = "This profile is not there",
        explanation = "Check its address",
        action = ErrorAction.NONE
    ) else ErrorPresentation(
        headline = "This page is not there",
        explanation = "",
        action = ErrorAction.NONE
    )

    is AppError.AccountUnavailable -> ErrorPresentation(
        headline = if (named(handle) != null) "This profile is not public" else "This page is not available",
        explanation = "",
        action = ErrorAction.NONE
    )

    is AppError.PostUnavailable -> ErrorPresentation(
        headline = "This post can't be shown",
        explanation = "",
        action = ErrorAction.NONE
    )

    is AppError.ParseFailure -> ErrorPresentation(
        headline = "This page can't be read",
        explanation = "",
        action = ErrorAction.OPEN_LOG
    )

    is AppError.StorageFailure -> ErrorPresentation(
        headline = "Saved posts couldn't be used",
        explanation = "Check the phone's free space",
        action = ErrorAction.RETRY
    )

    is AppError.Unknown -> ErrorPresentation(
        headline = "Something unexpected happened",
        explanation = "",
        action = ErrorAction.OPEN_LOG
    )
}
