package com.noobnuby.sink.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noobnuby.sink.R
import com.noobnuby.sink.data.Link
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LinkListScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val unread by viewModel.unread.collectAsStateWithLifecycle()
    val read by viewModel.read.collectAsStateWithLifecycle()
    val unreadListState = rememberLazyListState()
    val readListState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    val showingRead = viewModel.showingRead

    val thumbnails by viewModel.thumbnails.collectAsStateWithLifecycle()

    UndoEffect(viewModel, snackbar)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = { viewModel.showingSettings = true }) {
                        Text(stringResource(R.string.ui_settings))
                    }
                },
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        val direction = LocalLayoutDirection.current
        Column(
            Modifier.padding(
                start = padding.calculateStartPadding(direction),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(direction),
            ),
        ) {
            PrimaryTabRow(selectedTabIndex = if (showingRead) 1 else 0) {
                val count = unread?.size ?: 0
                Tab(
                    selected = !showingRead,
                    onClick = { viewModel.showingRead = false },
                    text = {
                        Text(
                            if (count == 0) stringResource(R.string.ui_tab_unread)
                            else stringResource(R.string.ui_tab_unread_count, count),
                        )
                    },
                )
                Tab(
                    selected = showingRead,
                    onClick = { viewModel.showingRead = true },
                    text = { Text(stringResource(R.string.ui_tab_read)) },
                )
            }
            LinkList(
                links = if (showingRead) read else unread,
                isRead = showingRead,
                state = if (showingRead) readListState else unreadListState,
                today = viewModel.today,
                thumbnails = thumbnails,
                loadThumbnail = viewModel::loadThumbnail,
                bottomPadding = PaddingValues(bottom = padding.calculateBottomPadding()),
                onOpen = { openLink(context, it.url) },
                onToggleRead = viewModel::toggleRead,
                onDelete = viewModel::delete,
            )
        }
    }
}

@Composable
private fun UndoEffect(viewModel: MainViewModel, snackbar: SnackbarHostState) {
    val action = viewModel.undoable
    val resources = LocalResources.current
    // 이어서 다른 동작을 하면 이전 안내는 취소되고 새 안내로 바뀐다.
    LaunchedEffect(action) {
        val message = when (action) {
            null -> return@LaunchedEffect
            is Undoable.Deleted -> R.string.ui_deleted
            is Undoable.Moved -> if (action.link.isRead) R.string.ui_moved_to_unread else R.string.ui_moved_to_read
        }
        val duration = if (action is Undoable.Deleted) SnackbarDuration.Long else SnackbarDuration.Short
        val result = snackbar.showSnackbar(
            resources.getString(message), resources.getString(R.string.ui_undo), duration = duration,
        )
        when (result) {
            SnackbarResult.ActionPerformed -> viewModel.undo(action)
            SnackbarResult.Dismissed -> viewModel.forget(action)
        }
    }
}

@Composable
private fun LinkList(
    links: List<Link>?,
    isRead: Boolean,
    state: LazyListState,
    today: LocalDate,
    thumbnails: Map<Long, Long>,
    loadThumbnail: (Long) -> Bitmap?,
    bottomPadding: PaddingValues,
    onOpen: (Link) -> Unit,
    onToggleRead: (Link) -> Unit,
    onDelete: (Link) -> Unit,
) {
    if (links == null) return
    if (links.isEmpty()) {
        EmptyMessage(isRead, Modifier.padding(bottomPadding))
        return
    }
    KeepAtTop(state, links.first().id)
    LazyColumn(Modifier.fillMaxSize(), state, contentPadding = bottomPadding) {
        items(links, key = { it.id }) { link ->
            LinkRow(
                link,
                today,
                thumbnail = thumbnails[link.id]?.let { version -> { Thumbnail(link.id, version, loadThumbnail) } },
                onOpen = { onOpen(link) },
                onToggleRead = { onToggleRead(link) },
                onDelete = { onDelete(link) },
            )
            HorizontalDivider()
        }
    }
}

/** 맨 위를 보고 있었으면 새 링크가 와도 맨 위에 머문다. key 때문에 기본 동작은 새 링크를 화면 위로 숨긴다. */
@Composable
private fun KeepAtTop(state: LazyListState, firstId: Long) {
    val previous = remember(state) { longArrayOf(firstId) }
    SideEffect {
        if (previous[0] != firstId) {
            previous[0] = firstId
            if (state.firstVisibleItemIndex == 0) state.requestScrollToItem(0)
        }
    }
}

/** 제목이 바로 옆에 있어서 화면 읽기 프로그램에는 따로 알리지 않는다. */
@Composable
private fun Thumbnail(id: Long, version: Long, load: (Long) -> Bitmap?) {
    val image by produceState<ImageBitmap?>(null, id, version) {
        value = withContext(Dispatchers.IO) { load(id)?.asImageBitmap() }
    }
    val modifier = Modifier
        .size(56.dp)
        .clip(MaterialTheme.shapes.small)
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .testTag("thumbnail")
    when (val loaded = image) {
        null -> Box(modifier)
        else -> Image(loaded, contentDescription = null, modifier, contentScale = ContentScale.Crop)
    }
}

@Composable
private fun LinkRow(
    link: Link,
    today: LocalDate,
    thumbnail: (@Composable () -> Unit)?,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClickLabel = stringResource(R.string.ui_open),
                    onLongClickLabel = stringResource(R.string.ui_more),
                    onLongClick = { menuOpen = true },
                    onClick = onOpen,
                )
                .heightIn(min = 72.dp)
                .padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (thumbnail != null) {
                thumbnail()
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    link.title ?: link.url,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(
                        R.string.ui_host_and_date,
                        hostOf(link.url),
                        savedDateText(LocalResources.current, link.savedAt, today),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleRead) {
                Icon(
                    if (link.isRead) CheckedCircleIcon else CircleIcon,
                    stringResource(if (link.isRead) R.string.ui_mark_unread else R.string.ui_mark_read),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_delete)) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun EmptyMessage(isRead: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (isRead) R.string.ui_empty_read_title else R.string.ui_empty_unread_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(if (isRead) R.string.ui_empty_read_body else R.string.ui_empty_unread_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun openLink(context: Context, url: String) {
    // 새 작업으로 열어야 나중에 Sink를 다시 열었을 때 브라우저가 아니라 목록이 나온다.
    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.ui_no_app, Toast.LENGTH_SHORT).show()
    }
}
