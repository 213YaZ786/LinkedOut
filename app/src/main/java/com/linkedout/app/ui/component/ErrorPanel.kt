package com.linkedout.app.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.common.ErrorAction
import com.linkedout.app.core.common.present

/**
 * The visible half of the error taxonomy: the failure's name and, when there is one, its one line, drawn as an empty
 * state is: no zone around the words, centred on the page, Try again under them, the only thing tapped (the user,
 * 2026-12-02: a zone only for what is tapped). The caller decides the height, as for EmptyZone: fillParentMaxHeight
 * in a lazy list with nothing under it, its own height above a list.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/ErrorPanel.kt#ErrorPanel
 */
@Composable
fun ErrorPanel(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val presentation = error.present()
    // The activity log is for reporting a problem, kept in Settings; here the one thing to do is try again.
    val retry = when (presentation.action) {
        ErrorAction.RETRY, ErrorAction.OPEN_LOG -> true
        ErrorAction.NONE -> false
    }
    EmptyZone(
        title = presentation.headline,
        // An empty explanation draws nothing (EmptyZone's message): no blank line, no gap.
        message = presentation.explanation,
        modifier = modifier,
        icon = null,
        actionLabel = if (retry) "Try again" else null,
        onAction = if (retry) onRetry else null
    )
}
