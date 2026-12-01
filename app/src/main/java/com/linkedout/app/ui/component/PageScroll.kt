package com.linkedout.app.ui.component

import androidx.compose.foundation.gestures.ScrollableState

/**
 * The canScroll of Material 3's top bar scroll behavior (its connection ignores a scroll when this
 * answers false): a page that fits stays still under a drag, so the top row is not folded away over
 * nothing. [state] is the scroll state the page really scrolls with, read at each drag, never captured.
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/ui/component/PageScroll.kt#pageCanScroll
 * not ported: enterAlwaysScrollBehavior (Material's own function, the screens call it with this canScroll)
 */
internal fun pageCanScroll(state: ScrollableState): Boolean = state.canScrollForward || state.canScrollBackward
