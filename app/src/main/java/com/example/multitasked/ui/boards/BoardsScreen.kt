package com.example.multitasked.ui.boards

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.multitasked.data.model.Board
import com.example.multitasked.data.model.BoardType
import com.example.multitasked.ui.components.AppTextField
import com.example.multitasked.ui.components.AuroraBackground
import com.example.multitasked.ui.components.CircleIconButton
import com.example.multitasked.ui.components.EmptyState
import com.example.multitasked.ui.components.GradientButton
import com.example.multitasked.ui.components.Pill
import com.example.multitasked.ui.components.SectionLabel
import com.example.multitasked.ui.components.accentFor
import com.example.multitasked.ui.components.greetingForNow
import com.example.multitasked.ui.theme.AppTheme
import com.example.multitasked.ui.theme.Brand
import com.example.multitasked.ui.theme.previewGradient

private sealed class ActiveDialog {
    object Create : ActiveDialog()
    object Join : ActiveDialog()
    object Settings : ActiveDialog()
    data class Delete(val board: Board) : ActiveDialog()
    data class Edit(val board: Board) : ActiveDialog()
}

@Composable
fun BoardsScreen(
    viewModel: BoardsViewModel,
    onBoardSelected: (String) -> Unit,
    onLogout: () -> Unit,
    onProfile: () -> Unit,
    currentTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var activeDialog by remember { mutableStateOf<ActiveDialog?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val shareBoard: (Board) -> Unit = { board ->
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Join my MultiTasked board \"${board.name}\"! ID: ${board.id}")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, null))
    }

    AuroraBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
                NewBoardFab(onClick = { activeDialog = ActiveDialog.Create })
            },
            bottomBar = {
                FloatingNavBar(
                    onJoin = { activeDialog = ActiveDialog.Join },
                    onSettings = { activeDialog = ActiveDialog.Settings }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(greetingForNow(), style = MaterialTheme.typography.titleSmall, color = Brand.colors.textMuted)
                            Text("Your boards", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                        CircleIconButton(Icons.Filled.Person, "Profile", onClick = onProfile)
                        Spacer(Modifier.width(10.dp))
                        CircleIconButton(Icons.AutoMirrored.Filled.ExitToApp, "Log out", onClick = onLogout)
                    }
                }

                item {
                    StatsHero(
                        boardCount = state.allBoards.size,
                        taskCount = state.allBoards.sumOf { it.taskCount },
                        groceryCount = state.allBoards.count { it.type == BoardType.GROCERY }
                    )
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = "Search boards",
                            leadingIcon = Icons.Filled.Search,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { showSortMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Sort boards", tint = MaterialTheme.colorScheme.onSurface)
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                SortItem("Name (A–Z)", state.sortOption == BoardSortOption.NAME_ASC) { viewModel.setSortOption(BoardSortOption.NAME_ASC); showSortMenu = false }
                                SortItem("Name (Z–A)", state.sortOption == BoardSortOption.NAME_DESC) { viewModel.setSortOption(BoardSortOption.NAME_DESC); showSortMenu = false }
                                SortItem("Most tasks", state.sortOption == BoardSortOption.TASK_COUNT_DESC) { viewModel.setSortOption(BoardSortOption.TASK_COUNT_DESC); showSortMenu = false }
                                SortItem("Fewest tasks", state.sortOption == BoardSortOption.TASK_COUNT_ASC) { viewModel.setSortOption(BoardSortOption.TASK_COUNT_ASC); showSortMenu = false }
                            }
                        }
                    }
                }

                when {
                    state.isLoading -> item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    state.errorMessage != null -> item {
                        Text(
                            state.errorMessage ?: "Something went wrong",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                                .padding(16.dp)
                        )
                    }
                    state.filteredBoards.isEmpty() -> item {
                        if (state.searchQuery.isNotBlank()) {
                            EmptyState(
                                icon = Icons.Filled.Search,
                                title = "No matches",
                                message = "Nothing called \"${state.searchQuery}\". Try another name."
                            )
                        } else {
                            EmptyState(
                                icon = Icons.Filled.Star,
                                title = "Your first board awaits",
                                message = "Boards keep a team's tasks in one place. Create one, or join a friend's with its ID.",
                                actionLabel = "Create a board",
                                onAction = { activeDialog = ActiveDialog.Create }
                            )
                        }
                    }
                    else -> {
                        item { SectionLabel("${state.filteredBoards.size} boards", Modifier.padding(top = 4.dp)) }
                        items(state.filteredBoards, key = { it.id }) { board ->
                            BoardCard(
                                board = board,
                                onClick = { onBoardSelected(board.id) },
                                onShareClick = { shareBoard(board) },
                                onEditClick = { activeDialog = ActiveDialog.Edit(board) },
                                onDeleteClick = { activeDialog = ActiveDialog.Delete(board) }
                            )
                        }
                    }
                }
            }
        }
    }

    when (val dialog = activeDialog) {
        is ActiveDialog.Create -> CreateBoardDialog(
            onDismiss = { activeDialog = null },
            onCreate = { name, desc, type ->
                viewModel.createBoard(name, desc, type)
                activeDialog = null
            }
        )
        is ActiveDialog.Join -> JoinBoardDialog(
            onDismiss = { activeDialog = null },
            onJoin = { boardId ->
                viewModel.joinBoard(boardId)
                activeDialog = null
            }
        )
        is ActiveDialog.Settings -> SettingsDialog(
            onDismiss = { activeDialog = null },
            onProfileClick = { activeDialog = null; onProfile() },
            currentTheme = currentTheme,
            onThemeChange = onThemeChange,
            showCelebration = state.showCelebration,
            onShowCelebrationChange = viewModel::setShowCelebration
        )
        is ActiveDialog.Delete -> DeleteBoardDialog(
            boardName = dialog.board.name,
            onDismiss = { activeDialog = null },
            onConfirm = {
                viewModel.deleteBoard(dialog.board.id)
                activeDialog = null
            }
        )
        is ActiveDialog.Edit -> EditBoardDialog(
            board = dialog.board,
            onDismiss = { activeDialog = null },
            onConfirm = { name, desc ->
                viewModel.updateBoard(dialog.board.id, name, desc)
                activeDialog = null
            }
        )
        null -> Unit
    }
}

// ---------------------------------------------------------------------------
// Header pieces
// ---------------------------------------------------------------------------

@Composable
private fun StatsHero(boardCount: Int, taskCount: Long, groceryCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brand.colors.gradient)
    ) {
        // Decorative rings
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.10f), radius = size.height * 0.9f, center = Offset(size.width * 0.95f, size.height * 0.05f))
            drawCircle(Color.White.copy(alpha = 0.08f), radius = size.height * 0.55f, center = Offset(size.width * 0.78f, size.height * 1.05f))
        }
        Column(Modifier.padding(22.dp)) {
            Text("Today's overview", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                HeroStat(boardCount.toString(), if (boardCount == 1) "board" else "boards")
                HeroStat(taskCount.toString(), if (taskCount == 1L) "task" else "tasks")
                HeroStat(groceryCount.toString(), if (groceryCount == 1) "list" else "lists")
            }
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.displaySmall, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun SortItem(label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        },
        onClick = onClick
    )
}

@Composable
private fun NewBoardFab(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brand.colors.gradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text("New board", color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun FloatingNavBar(onJoin: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NavItem(Icons.Filled.Home, "Boards", selected = true, modifier = Modifier.weight(1f)) {}
        NavItem(Icons.Filled.AddCircle, "Join", selected = false, modifier = Modifier.weight(1f), onClick = onJoin)
        NavItem(Icons.Filled.Settings, "Settings", selected = false, modifier = Modifier.weight(1f), onClick = onSettings)
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.primary else Brand.colors.textMuted
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .then(if (selected) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text(label, color = color, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ---------------------------------------------------------------------------
// Board card
// ---------------------------------------------------------------------------

@Composable
private fun BoardCard(
    board: Board,
    onClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = accentFor(board.id.ifBlank { board.name })
    val isGrocery = board.type == BoardType.GROCERY

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(accent)),
            contentAlignment = Alignment.Center
        ) {
            if (isGrocery) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = "Grocery list", tint = Color.White)
            } else {
                Text(
                    board.name.trim().take(1).uppercase().ifBlank { "#" },
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(Modifier.weight(1f)) {
            Text(
                board.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (board.description.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    board.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(
                    "${board.taskCount} ${if (board.taskCount == 1L) "task" else "tasks"}",
                    color = accent.first(),
                    icon = Icons.Filled.CheckCircle
                )
                if (isGrocery) Pill("Grocery", color = accent.last(), icon = Icons.Filled.ShoppingCart)
                if (board.memberIds.size > 1) Pill("${board.memberIds.size} members", color = MaterialTheme.colorScheme.secondary, icon = Icons.Filled.Person)
            }
        }

        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Board options", tint = Brand.colors.textMuted)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Edit") },
                    leadingIcon = { Icon(Icons.Filled.Edit, null) },
                    onClick = { menuOpen = false; onEditClick() }
                )
                DropdownMenuItem(
                    text = { Text("Share invite") },
                    leadingIcon = { Icon(Icons.Filled.Share, null) },
                    onClick = { menuOpen = false; onShareClick() }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menuOpen = false; onDeleteClick() }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@Composable
private fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    dismissLabel: String? = "Cancel",
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = content,
        confirmButton = {
            if (destructive) {
                TextButton(onClick = onConfirm) {
                    Text(confirmLabel, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            } else {
                GradientButton(confirmLabel, onConfirm, enabled = confirmEnabled, height = 46.dp)
            }
        },
        dismissButton = dismissLabel?.let { label ->
            { TextButton(onClick = onDismiss) { Text(label, color = Brand.colors.textMuted) } }
        }
    )
}

@Composable
private fun EditBoardDialog(board: Board, onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name by remember { mutableStateOf(board.name) }
    var description by remember { mutableStateOf(board.description) }

    AppDialog(
        title = "Edit board",
        onDismiss = onDismiss,
        confirmLabel = "Save",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { if (name.isNotBlank()) onConfirm(name.trim(), description.trim()) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(name, { name = it }, "Board name", modifier = Modifier.fillMaxWidth())
            AppTextField(description, { description = it }, "Description (optional)", singleLine = false, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DeleteBoardDialog(boardName: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppDialog(
        title = "Delete board?",
        onDismiss = onDismiss,
        confirmLabel = "Delete",
        destructive = true,
        onConfirm = onConfirm
    ) {
        Text(
            "\"$boardName\" and all of its tasks will be removed for everyone. This can't be undone.",
            style = MaterialTheme.typography.bodyMedium,
            color = Brand.colors.textMuted
        )
    }
}

@Composable
private fun CreateBoardDialog(onDismiss: () -> Unit, onCreate: (String, String, BoardType) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(BoardType.DEFAULT) }

    AppDialog(
        title = "New board",
        onDismiss = onDismiss,
        confirmLabel = "Create",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { if (name.isNotBlank()) onCreate(name.trim(), description.trim(), type) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(name, { name = it }, "Board name", modifier = Modifier.fillMaxWidth())
            AppTextField(description, { description = it }, "What's it for? (optional)", modifier = Modifier.fillMaxWidth())
            SectionLabel("Board type", Modifier.padding(top = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TypeOption(
                    icon = Icons.Filled.CheckCircle,
                    title = "Tasks",
                    subtitle = "To-dos & chores",
                    selected = type == BoardType.DEFAULT,
                    modifier = Modifier.weight(1f)
                ) { type = BoardType.DEFAULT }
                TypeOption(
                    icon = Icons.Filled.ShoppingCart,
                    title = "Grocery",
                    subtitle = "Items & prices",
                    selected = type == BoardType.GROCERY,
                    modifier = Modifier.weight(1f)
                ) { type = BoardType.GROCERY }
            }
        }
    }
}

@Composable
private fun TypeOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) primary else Brand.colors.textMuted)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.colors.textMuted)
    }
}

@Composable
private fun JoinBoardDialog(onDismiss: () -> Unit, onJoin: (String) -> Unit) {
    var boardId by remember { mutableStateOf("") }

    AppDialog(
        title = "Join a board",
        onDismiss = onDismiss,
        confirmLabel = "Join",
        confirmEnabled = boardId.isNotBlank(),
        onConfirm = { if (boardId.isNotBlank()) onJoin(boardId.trim()) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Ask a teammate to share their board's invite, then paste the ID here.",
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.colors.textMuted
            )
            AppTextField(boardId, { boardId = it }, "Board ID", leadingIcon = Icons.Filled.AddCircle, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsDialog(
    onDismiss: () -> Unit,
    onProfileClick: () -> Unit,
    currentTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit,
    showCelebration: Boolean,
    onShowCelebrationChange: (Boolean) -> Unit
) {
    AppDialog(
        title = "Settings",
        onDismiss = onDismiss,
        confirmLabel = "Done",
        onConfirm = onDismiss,
        dismissLabel = null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onProfileClick)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brand.colors.gradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Profile", style = MaterialTheme.typography.titleSmall)
                    Text("Nickname & account", style = MaterialTheme.typography.bodySmall, color = Brand.colors.textMuted)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Brand.colors.textMuted)
            }

            SectionLabel("Theme")
            val themes = AppTheme.values().toList()
            themes.chunked(3).forEach { rowThemes ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowThemes.forEach { theme ->
                        ThemeTile(
                            theme = theme,
                            selected = theme == currentTheme,
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange(theme) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onShowCelebrationChange(!showCelebration) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Confetti celebrations", style = MaterialTheme.typography.titleSmall)
                    Text("When a board hits 100%", style = MaterialTheme.typography.bodySmall, color = Brand.colors.textMuted)
                }
                Switch(
                    checked = showCelebration,
                    onCheckedChange = onShowCelebrationChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun ThemeTile(theme: AppTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val label = theme.name.lowercase().replaceFirstChar { it.uppercase() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(theme.previewGradient()))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
