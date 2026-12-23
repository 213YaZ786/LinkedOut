package com.linkedout.app.feature.accounts

import com.linkedout.app.ui.component.GlassSearchField
import androidx.compose.ui.res.pluralStringResource
import com.linkedout.app.R
import com.linkedout.app.core.link.LinkCleaner
import com.linkedout.app.ui.component.CleanLinkEffect
import com.linkedout.app.ui.component.rememberHaptics
import com.linkedout.app.ui.component.statusBarTop
import com.linkedout.app.ui.component.EmptyZone
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.theme.zone
import androidx.compose.foundation.layout.Box
import com.linkedout.app.navigation.LocalReadableInset
import android.content.ClipboardManager
import com.linkedout.app.core.link.PastedText
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.ui.component.LocalDockPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.linkedout.app.ui.component.Avatar
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.linkedout.app.ui.component.DropdownMenuGroup
import com.linkedout.app.ui.component.DropdownMenuItem
import com.linkedout.app.ui.component.CapsuleMenuOffset
import com.linkedout.app.ui.component.GlassMenu
import com.linkedout.app.ui.component.AppBarWithSearch
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.component.FolderSwitch
import com.linkedout.app.ui.component.SearchCapsuleField
import com.linkedout.app.ui.component.SelectableDropdownMenuItem
import com.linkedout.app.ui.component.FolderDialog
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.HoldAction
import com.linkedout.app.ui.component.HoldMenu
import com.linkedout.app.ui.component.QuietButton
import com.linkedout.app.ui.component.ZoneAlertDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import com.linkedout.app.ui.component.relativeTime
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.androidx.compose.koinViewModel

/**
 * Accounts and search merged. One pill search bar on top: it filters the
 * accounts you follow, and when the text names a profile you do not follow
 * yet, a card offers to open it or follow it. Typing never follows anyone.
 * Unfollowing happens on the profile, which keeps it away from a stray tap.
 *
 * LinkedIn has no @handle and no guest search by name, so the field takes the
 * vanity name out of linkedin.com/in/<vanity> or a whole address pasted in.
 * A line under the field says so, because nothing else in the app can.
 *
 * Since the address has to come from somewhere else, the field carries a paste
 * button: copy the page in the browser, tap it once, the profile opens. The
 * button is always there and reads the clipboard only when tapped. Reading it
 * to decide whether to show the button would be a read as well, and Android
 * raises its own notice on every one of them.
 */
@Composable
fun AccountsScreen(
    onOpenFeed: (String, AccountKind) -> Unit,
    onOpenFolders: () -> Unit,
    /** Raised by a tap on this tab while it is shown: the list goes back to its top (LinkedOutApp's go, point 70). */
    scrollToTop: Int = 0,
    viewModel: AccountsViewModel = koinViewModel()
) {
    val listState = rememberLazyListState()
    // Jerboa's lazyListState.animateScrollToItem(0) on its tab tapped again, as Frontr's AccountsScreen
    // (https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/AccountsScreen.kt#AccountsScreen);
    // LinkedOutApp's go cites Jerboa's BottomNavScreen. not ported: the rest of Frontr's AccountsScreen (this screen is
    // LinkedOut's own, only the count is added).
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) listState.animateScrollToItem(0) }
    val rows by viewModel.rows.collectAsState()
    val folders by viewModel.folders.collectAsState()
    var filing by remember { mutableStateOf<AccountRow?>(null) }
    val haptics = rememberHaptics()

    filing?.let { row ->
        FolderDialog(
            title = row.name ?: row.handle,
            folders = folders,
            selected = row.folder,
            everything = null,
            onSelect = { name ->
                viewModel.setFolder(row.handle, name.orEmpty())
                filing = null
            },
            onDismiss = { filing = null }
        )
    }
    // Unfollowing asks first, as the profile's button does, a held row must not drop an account by a stray tap:
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#L113-L127
    var confirmUnfollow by remember { mutableStateOf<AccountRow?>(null) }
    confirmUnfollow?.let { row ->
        ZoneAlertDialog(
            onDismissRequest = { confirmUnfollow = null },
            refuseObscuredTaps = true,
            title = { Text("Unfollow ${row.name ?: row.handle}?") },
            confirmButton = {
                QuietButton(onClick = {
                    confirmUnfollow = null
                    haptics.done()
                    viewModel.unfollow(row.handle)
                }) { Text("Unfollow") }
            },
            dismissButton = { QuietButton(onClick = { confirmUnfollow = null }) { Text("Cancel") } }
        )
    }
    var query by rememberSaveable { mutableStateOf("") }
    // The folder chip chosen under the field, null for All. A folder deleted since is All again.
    var chosenFolder by rememberSaveable { mutableStateOf<String?>(null) }
    val folder = chosenFolder?.takeIf { it in folders }
    var foldersOpen by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val context = LocalContext.current

    // Coming back from a profile may have brought new posts or an avatar.
    LaunchedEffect(Unit) { viewModel.refresh() }

    val trimmed = query.trim().removePrefix("@")
    val queryKind = AccountsViewModel.classify(query)
    val asProfile = queryKind as? QueryKind.Profile
    val candidate = asProfile?.handle
    val candidateKind = asProfile?.kind ?: AccountKind.PERSON
    val alreadyFollowed = candidate != null &&
        rows.any { it.handle.equals(candidate, ignoreCase = true) }
    // A pasted address is matched on the vanity it resolves to, otherwise
    // someone you already follow would vanish from the list the moment you
    // paste their link.
    val needle = candidate ?: trimmed
    val inFolder = if (folder == null) rows else rows.filter { it.folder == folder }
    val visible = if (trimmed.isEmpty()) {
        inFolder
    } else {
        inFolder.filter {
            it.handle.contains(needle, ignoreCase = true) ||
                it.name?.contains(trimmed, ignoreCase = true) == true
        }
    }

    fun open(handle: String, kind: AccountKind) {
        focus.clearFocus()
        onOpenFeed(handle, kind)
    }

    // A detour link in the field, from a search engine or another site,
    // becomes the address it stands for; a pasted one then opens like any
    // other paste.
    var openWhenClean by remember { mutableStateOf(false) }
    CleanLinkEffect(
        text = query,
        onClean = { clean ->
            query = clean
            if (openWhenClean) {
                openWhenClean = false
                (AccountsViewModel.classify(clean) as? QueryKind.Profile)?.let { open(it.handle, it.kind) }
            }
        },
        onUnreadable = {
            openWhenClean = false
            haptics.reject()
            notice = "Can't tell where this link leads"
        }
    )

    /**
     * One tap: read the clipboard, put what it holds in the field, and open
     * the account it names. The clipboard often holds a sentence with the
     * address inside it rather than the address alone, which is why the text
     * goes through PastedText first. Anything that is not an account is left
     * in the field, where the line underneath already explains why.
     */
    fun paste() {
        val clip = context.getSystemService(ClipboardManager::class.java)
            ?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            .orEmpty()
        val text = PastedText.query(clip) { "linkedin.com/" in it || "lnkd.in/" in it }
        if (text.isEmpty()) {
            haptics.reject()
            notice = "Nothing to paste"
            return
        }
        notice = null
        query = text
        if (LinkCleaner.needsResolving(text)) {
            // Opened once Google has said where it leads, see CleanLinkEffect.
            openWhenClean = true
            focus.clearFocus()
            return
        }
        val found = AccountsViewModel.classify(text) as? QueryKind.Profile
        if (found != null) {
            open(found.handle, found.kind)
        } else {
            focus.clearFocus()
        }
    }

    // The field's keyboard action and its two buttons, shared by the capsule's field and the lone field.
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/AccountsScreen.kt#AccountsScreen
    // not ported: AccountsScreen (the screen is this file; only the field's pieces are gathered here)
    // not ported: paste, open (above, unchanged: the buttons call them)
    val searchActions = KeyboardActions(onSearch = {
        when {
            candidate != null && !alreadyFollowed -> open(candidate, candidateKind)
            visible.size == 1 -> open(visible.first().handle, visible.first().kind)
            else -> focus.clearFocus()
        }
    })
    // The Clear icon grows in and out with the field's end, so the field does not jump when the first letter is typed.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
    // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver's clickable Box toggling `visible`, its Alignment.Center
    // and its corner radius animated by `transition.animateDp` (the Clear icon is shown by the query, and has no corner)
    val fieldActions: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            // The fade on the theme's default effects spring, the width on its default spatial spring (Suite U19).
            // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                shrinkHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec())
        ) {
            BoldIconButton(onClick = {
                query = ""
                notice = null
            }) {
                Icon(LinkedOutIcons.Close, contentDescription = "Clear")
            }
        }
        // Always there, and the clipboard is read only on a tap: reading it to decide whether to show the button would be
        // a read too, and Android raises its notice on every one.
        BoldIconButton(onClick = { paste() }) {
            Icon(LinkedOutIcons.Paste, contentDescription = "Paste a profile address")
        }
    }

    val motion = MaterialTheme.motionScheme
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PageGutter + LocalReadableInset.current,
                top = statusBarTop(),
                end = PageGutter + LocalReadableInset.current,
                bottom = 16.dp + LocalDockPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // The capsule is the first row of the list, so the whole screen scrolls, under the status bar too. Nobody
            // followed: the field alone is the first row, 8 dp under the status bar as the capsule is.
            // The folder choice is the capsule's navigation icon: a menu under it with the folders and their counts, then
            // Manage folders last (Gmail's Manage labels), the shown folder checked; the real search field in its middle.
            // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/AccountsScreen.kt#AccountsScreen
            // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/SearchBar.kt#AppBarWithSearch
            // not ported: AccountsScreen (the screen itself is this file's, only its capsule with the folder switch and menu is rebuilt here)
            // not ported: paste (MTGA's reads the clipboard for X handles; this file's own paste() above reads LinkedIn addresses and stays)
            // not ported: open (MTGA's takes a handle only, X has one kind of account; this file's open() takes a kind too)
            // not ported: AppBarWithSearch (the app's AppBarWithSearch in ui/component/FeedBanner.kt is its port, used as it is)
            // not ported: DropdownMenuGroup (the app's ui/component/GlassMenu.kt is its port, used as it is)
            if (rows.isNotEmpty()) item(key = "header") {
                Box(Modifier.padding(top = 8.dp)) {
                    AppBarWithSearch(
                        inputField = {
                            SearchCapsuleField(
                                searchIcon = LinkedOutIcons.Search,
                                value = query,
                                onValueChange = {
                                    query = it
                                    notice = null
                                },
                                // The folder shown is what is counted; an empty one never says "Search 0 accounts".
                                hints = if (inFolder.isEmpty()) listOf("Address", "Name") else listOf(
                                    pluralStringResource(R.plurals.search_accounts_or_address, inFolder.size, inFolder.size),
                                    pluralStringResource(R.plurals.search_accounts, inFolder.size, inFolder.size)
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = searchActions
                            )
                        },
                        actions = { fieldActions() },
                        navigationIcon = {
                            // The wrapper is the screen's heading for TalkBack, the switch inside stays its own button.
                            Box(Modifier.semantics { heading(); contentDescription = "Accounts" }) {
                                Box {
                                    FolderSwitch(
                                        icon = LinkedOutIcons.Folder,
                                        trailingIcon = LinkedOutIcons.ExpandMore,
                                        label = folder ?: "All",
                                        expanded = foldersOpen,
                                        onClick = { foldersOpen = true }
                                    )
                                    GlassMenu(expanded = foldersOpen, onDismissRequest = { foldersOpen = false }, contentOffset = CapsuleMenuOffset) {
                                        DropdownMenuGroup(index = 0, count = 2) {
                                            SelectableDropdownMenuItem(
                                                selected = folder == null,
                                                onClick = { chosenFolder = null; foldersOpen = false },
                                                text = "All",
                                                count = rows.size
                                            )
                                            folders.forEach { name ->
                                                SelectableDropdownMenuItem(
                                                    selected = folder == name,
                                                    onClick = { chosenFolder = name; foldersOpen = false },
                                                    text = name,
                                                    count = rows.count { it.folder == name }
                                                )
                                            }
                                        }
                                        DropdownMenuGroup(index = 1, count = 2) {
                                            DropdownMenuItem(
                                                text = "Manage folders",
                                                onClick = { foldersOpen = false; onOpenFolders() },
                                                leadingIcon = {
                                                    Icon(LinkedOutIcons.Tune, contentDescription = null, modifier = Modifier.size(24.dp))
                                                },
                                                trailingIcon = {
                                                    Icon(
                                                        LinkedOutIcons.ChevronRight,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
            // The capsule and the bare field are two items with two keys: one leaves while the other arrives at the same
            // place, so neither takes animateItem (the two would overlap and the rows below jump twice). Left as it is.
            if (rows.isEmpty()) item(key = "search") {
                // Nothing to see, but TalkBack still finds the screen's name (the old empty banner row's Box).
                // Port of AccountsScreen's heading Box: 1 dp here, 7 dp of padding below, so the field stays 8 dp down.
                Box(Modifier.size(1.dp).semantics { heading(); contentDescription = "Accounts" })
                GlassSearchField(
                    value = query,
                    onValueChange = {
                        query = it
                        notice = null
                    },
                    placeholder = "Profile address",
                    onCard = false,
                    leadingIcon = { Icon(LinkedOutIcons.Search, contentDescription = null) },
                    trailingIcon = { Row(verticalAlignment = Alignment.CenterVertically) { fieldActions() } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = searchActions,
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp)
                )
            }
            // Each row and each single-purpose line has a stable key and animateItem: it fades in and out, and the rows
            // around glide into their new places instead of snapping.
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
            // not ported: AnimateItemSample (its "Add new item" and "Shuffle" Buttons, the list of strings and Column, the
            // rows here are the accounts and the filter moves them)
            notice?.let { message ->
                item(key = "notice") { Hint(message, Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) }
            }

            if (candidate != null && !alreadyFollowed) {
                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                item(key = "candidate") {
                    CandidateCard(
                        modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()),
                        handle = candidate,
                        kind = candidateKind,
                        onOpen = { open(candidate, candidateKind) },
                        onFollow = { haptics.done(); viewModel.follow(candidate, candidateKind) }
                    )
                }
            } else if (visible.isEmpty()) {
                // Each reason gets its own line. "No match" alone would leave
                // the reader guessing at a field that has no guessable rule.
                explain(queryKind)?.let { message ->
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    item(key = "explain") { Hint(message, Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) }
                }
            }

            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
            items(visible, key = { it.handle }) { row ->
                AccountCard(
                    modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()),
                    row = row,
                    onClick = { open(row.handle, row.kind) },
                    onFile = { filing = row },
                    onUnfollow = { confirmUnfollow = row }
                )
            }

            if (rows.isEmpty() && trimmed.isEmpty()) {
                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                item(key = "empty") { EmptyState(Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).fillParentMaxHeight(0.7f)) }
            } else if (folder != null && inFolder.isEmpty() && trimmed.isEmpty()) {
                // Each state says its own words (requests.md point 58): nobody followed, or a folder with no profile.
                // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/accounts/AccountsScreen.kt#AccountsScreen
                // not ported: AccountsScreen (the screen is this file's own, only the folder's empty item is added)
                item(key = "folder-empty") {
                    EmptyZone(
                        title = "Nothing in $folder",
                        // One short line, as Frontr's: https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/AccountsScreen.kt#AccountsScreen
                        message = "File profiles here",
                        actionLabel = "Open Folders",
                        onAction = onOpenFolders,
                        modifier = Modifier.fillParentMaxHeight(0.7f)
                    )
                }
            }
        }
    }
}

/**
 * One followed account: the avatar, the name with its headline under it, and at the end the age of its last post
 * with the unread count under it. The folder label is gone, the chips under the field stand for it. A tap opens
 * the account, a long press the suite's HoldMenu (Open, File, Unfollow), the zone drawn twice and the menu opened
 * as the post card does, no swipe because the tabs swipe sideways. This card as it was, then the post card's
 * zone and menu:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/accounts/AccountsScreen.kt#AccountCard
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/ui/component/PostCard.kt#L146-L159
 */
@Composable
internal fun AccountCard(
    row: AccountRow,
    onClick: () -> Unit,
    onFile: () -> Unit,
    onUnfollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    // The badge's number kept while it fades out: the row's count is already 0 then.
    val lastUnread = remember { intArrayOf(row.unread) }
    if (row.unread > 0) lastUnread[0] = row.unread
    var menuOpen by remember { mutableStateOf(false) }
    // The zone's place in its window, which HoldMenu lifts the copy from.
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val zone: @Composable (Modifier, Modifier) -> Unit = { outer, clicks ->
        Zone(
            color = MaterialTheme.colorScheme.zone,
            modifier = outer.fillMaxWidth()
        ) {
            Row(
                modifier = clicks.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Avatar(url = row.avatarUrl, name = row.name ?: row.handle, size = 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        row.name ?: row.handle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // The headline when a page gave one, else where the account lives on LinkedIn.
                    val line = row.headline ?: row.name?.let { "${row.kind.segment}/${row.handle}" }
                    if (line != null) {
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // The age and the number change through AnimatedContent (fade through), the badge fades and scales in
                // and out; its 4 dp gap lives inside it so a row without a badge keeps its age where it was.
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
                // not ported: Foo (a sample box; the contents here are the age text and the number)
                // not ported: Bar (a sample box; the contents here are the age text and the number)
                // not ported: Baz (a sample box; the contents here are the age text and the number)
                // not ported: ContentState (the sample's enum; the targets are the age string and the count)
                // not ported: SimpleAnimatedContentSample (the sample itself; its AnimatedContent call is used above)
                // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's clickable Box and corner radius; the badge shows by row.unread)
                Column(horizontalAlignment = Alignment.End) {
                    // The swap's specs are the scheme's tokens (fadeThrough below).
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                    AnimatedContent(
                        targetState = row.lastPostMillis?.let(::relativeTime) ?: "Not read yet",
                        transitionSpec = fadeThrough(),
                        label = "accountAge"
                    ) { age ->
                        Text(
                            age,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                    AnimatedVisibility(
                        visible = row.unread > 0,
                        // The fade on the theme's default effects spring, the scale on its default spatial spring (Suite U19).
                        // The scale at Menu.kt's ClosedScaleTarget:
                        // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Menu.kt#DropdownMenuContent
                        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                            scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.8f),
                        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                            scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec(), targetScale = 0.8f)
                    ) {
                        Box(Modifier.padding(top = 4.dp)) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 28.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                                AnimatedContent(
                                    targetState = lastUnread[0],
                                    transitionSpec = fadeThrough(),
                                    label = "accountUnread"
                                ) { unread ->
                                    Text(
                                        unread.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    Box(modifier) {
        zone(
            Modifier
                .onGloballyPositioned { bounds = it.boundsInWindow() }
                .graphicsLayer { alpha = if (menuOpen) 0f else 1f },
            Modifier.combinedClickable(
                onClick = { haptics.tick(); onClick() },
                onLongClick = { haptics.firm(); menuOpen = true }
            )
        )
        if (menuOpen) {
            HoldMenu(
                bounds = bounds,
                actions = listOf(
                    HoldAction(LinkedOutIcons.Person, "Open", run = onClick),
                    HoldAction(LinkedOutIcons.Folder, "File", run = onFile),
                    HoldAction(LinkedOutIcons.Delete, "Unfollow", danger = true, run = onUnfollow)
                ),
                onDismiss = { menuOpen = false }
            ) { zone(Modifier, Modifier) }
        }
    }
}

// The fade through of a small piece that swaps: the old one out on the theme's fast effects spring, the new one in on
// its default effects spring (Suite U19, 2026-12-03), the size of the piece glides and nothing is clipped.
// https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
@Composable
private fun <S> fadeThrough(): AnimatedContentTransitionScope<S>.() -> ContentTransform {
    val motionScheme = MaterialTheme.motionScheme
    return {
        (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
            .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() }))
    }
}

@Composable
private fun CandidateCard(
    handle: String,
    kind: AccountKind,
    onOpen: () -> Unit,
    onFollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Zone(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Avatar(url = null, name = handle, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    handle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "linkedin.com/${kind.segment}/$handle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            BoldButton(onClick = onFollow, filled = true) { Text("Follow") }
        }
    }
}

/**
 * The line under an empty result. Null when there is nothing useful to say,
 * which is the case for a filter that simply matched none of the accounts.
 */
private fun explain(kind: QueryKind): String? = when (kind) {
    is QueryKind.Profile -> null
    QueryKind.Blank -> null
    // One line each, as Frontr's "Not a subreddit name":
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/accounts/AccountsScreen.kt#AccountsScreen
    QueryKind.PostLink -> "A post link, not a profile"
    QueryKind.ShortLink -> "Paste the address this link opens"
    QueryKind.Unusable -> "Not a LinkedIn profile link"
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(24.dp)
    )
}

/**
 * The round mark and one line, nothing else: the field above already says what to paste. MTGA's EmptyState, its
 * EmptyZone with the title and the message cut to the one line, the mark on a circle as EmptyZone holds its icon:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/AccountsScreen.kt#EmptyState
 */
@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    EmptyZone(
        title = "Nobody followed yet",
        message = "Paste a profile link above",
        modifier = modifier
    )
}

