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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noobnuby.sink.R
import com.noobnuby.sink.data.Link
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun LinkListScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val unread by viewModel.unread.collectAsStateWithLifecycle()
    val read by viewModel.read.collectAsStateWithLifecycle()
    val unreadListState = rememberLazyGridState()
    val readListState = rememberLazyGridState()
    val snackbar = remember { SnackbarHostState() }
    val showingRead = viewModel.showingRead

    val thumbnails by viewModel.thumbnails.collectAsStateWithLifecycle()

    UndoEffect(viewModel, snackbar)

    Scaffold(
        topBar = {
            Header(
                showingRead = showingRead,
                unreadCount = unread?.size ?: 0,
                onShowRead = { viewModel.showingRead = it },
                onOpenSettings = { viewModel.showingSettings = true },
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
            LinkList(
                links = if (showingRead) read else unread,
                isRead = showingRead,
                state = if (showingRead) readListState else unreadListState,
                today = viewModel.today,
                thumbnails = thumbnails,
                loadThumbnail = viewModel::loadThumbnail,
                bottomPadding = padding.calculateBottomPadding(),
                onOpen = { openLink(context, it.url) },
                onToggleRead = viewModel::toggleRead,
                onDelete = viewModel::delete,
            )
        }
    }
}

@Composable
private fun Header(showingRead: Boolean, unreadCount: Int, onShowRead: (Boolean) -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 20.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(
                stringResource(if (showingRead) R.string.ui_tab_read else R.string.ui_tab_unread),
                Modifier.weight(1f),
            )
            FilledIconButton(
                onOpenSettings,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) { Icon(SettingsIcon, stringResource(R.string.ui_settings)) }
        }
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillTab(
                if (unreadCount == 0) stringResource(R.string.ui_tab_unread)
                else stringResource(R.string.ui_tab_unread_count, unreadCount),
                selected = !showingRead,
                onClick = { onShowRead(false) },
            )
            PillTab(stringResource(R.string.ui_tab_read), selected = showingRead, onClick = { onShowRead(true) })
        }
    }
}

@Composable
internal fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.ExtraBold,
    )
}

@Composable
internal fun PillTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    role: Role = Role.Tab,
    unselectedColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.semantics { this.role = role },
        shape = CircleShape,
        color = if (selected) colors.primary else unselectedColor,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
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
    state: LazyGridState,
    today: LocalDate,
    thumbnails: Map<Long, Long>,
    loadThumbnail: (Long) -> Bitmap?,
    bottomPadding: Dp,
    onOpen: (Link) -> Unit,
    onToggleRead: (Link) -> Unit,
    onDelete: (Link) -> Unit,
) {
    if (links == null) return
    if (links.isEmpty()) {
        EmptyMessage(isRead, Modifier.padding(bottom = bottomPadding))
        return
    }
    KeepAtTop(state, links.first().id)
    LazyVerticalGrid(
        // 보통 폰에서는 두 줄, 가로로 돌리거나 넓은 화면이면 더 많이.
        GridCells.Adaptive(150.dp),
        Modifier.fillMaxSize(),
        state,
        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = bottomPadding + 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(
            links,
            key = { _, link -> link.id },
            span = { index, _ -> GridItemSpan(if (index == 0) maxLineSpan else 1) },
        ) { index, link ->
            LinkCard(
                link,
                today,
                large = index == 0,
                image = thumbnails[link.id]?.let { version ->
                    { modifier -> CardImage(link.id, version, loadThumbnail, modifier) }
                },
                onOpen = { onOpen(link) },
                onToggleRead = { onToggleRead(link) },
                onDelete = { onDelete(link) },
            )
        }
    }
}

/** 맨 위를 보고 있었으면 새 링크가 와도 맨 위에 머문다. key 때문에 기본 동작은 새 링크를 화면 위로 숨긴다. */
@Composable
private fun KeepAtTop(state: LazyGridState, firstId: Long) {
    val previous = remember(state) { longArrayOf(firstId) }
    SideEffect {
        if (previous[0] != firstId) {
            previous[0] = firstId
            if (state.firstVisibleItemIndex == 0) state.requestScrollToItem(0)
        }
    }
}

/** 제목이 바로 위에 있어서 화면 읽기 프로그램에는 따로 알리지 않는다. */
@Composable
private fun CardImage(id: Long, version: Long, load: (Long) -> Bitmap?, modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null, id, version) {
        value = withContext(Dispatchers.IO) { load(id)?.asImageBitmap() }
    }
    Box(modifier.testTag("thumbnail")) {
        image?.let {
            Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        // 밝은 이미지 위에서도 흰 제목이 읽히게 아래쪽을 어둡게 한다.
        Box(Modifier.fillMaxSize().background(Scrim))
    }
}

private val ImageBackground = Color(0xFF2A2A2E)
private val Scrim = Brush.verticalGradient(
    0.15f to Color.Transparent,
    0.58f to Color.Black.copy(alpha = 0.69f),
    1f to Color.Black.copy(alpha = 0.88f),
)

@Composable
private fun LinkCard(
    link: Link,
    today: LocalDate,
    large: Boolean,
    image: (@Composable (Modifier) -> Unit)?,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val content = if (image != null) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
    Box {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (image != null) ImageBackground else MaterialTheme.colorScheme.primaryContainer)
                .combinedClickable(
                    onClickLabel = stringResource(R.string.ui_open),
                    onLongClickLabel = stringResource(R.string.ui_more),
                    onLongClick = { menuOpen = true },
                    onClick = onOpen,
                )
                // 글자를 크게 쓰는 기기에서는 카드가 늘어난다.
                .heightIn(min = if (large) 236.dp else 200.dp),
        ) {
            image?.invoke(Modifier.matchParentSize())
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(if (large) 18.dp else 14.dp)
                    .padding(top = 36.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(
                        R.string.ui_host_and_date,
                        hostOf(link.url),
                        savedDateText(LocalResources.current, link.savedAt, today),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.85f),
                    maxLines = 1,
                    // 주소가 길어도 뒤쪽의 날짜는 남긴다.
                    overflow = TextOverflow.MiddleEllipsis,
                )
                Text(
                    link.title ?: link.url,
                    // 한글 단어가 줄 끝에서 끊기지 않게 한다.
                    style = with(MaterialTheme.typography) { if (large) titleLarge else titleMedium }
                        .copy(lineBreak = LineBreak.Heading, localeList = LocaleList("ko")),
                    fontWeight = FontWeight.Bold,
                    color = content,
                    maxLines = if (large) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onToggleRead, Modifier.align(Alignment.TopEnd)) {
                Icon(
                    if (link.isRead) CheckedCircleIcon else CircleIcon,
                    stringResource(if (link.isRead) R.string.ui_mark_unread else R.string.ui_mark_read),
                    if (image != null) {
                        Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape).padding(4.dp).size(26.dp)
                    } else {
                        Modifier.size(26.dp)
                    },
                    tint = content,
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
