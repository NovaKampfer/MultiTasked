package com.example.multitasked.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.multitasked.data.model.BoardType
import com.example.multitasked.data.model.Priority
import com.example.multitasked.data.model.TaskItem
import com.example.multitasked.data.model.User
import com.example.multitasked.ui.components.AppTextField
import com.example.multitasked.ui.components.AuroraBackground
import com.example.multitasked.ui.components.Avatar
import com.example.multitasked.ui.components.CircleIconButton
import com.example.multitasked.ui.components.EmptyState
import com.example.multitasked.ui.components.GradientButton
import com.example.multitasked.ui.components.Pill
import com.example.multitasked.ui.components.ProgressRing
import com.example.multitasked.ui.components.SectionLabel
import com.example.multitasked.ui.components.accentFor
import com.example.multitasked.ui.effects.ConfettiEffect
import com.example.multitasked.ui.theme.Amber
import com.example.multitasked.ui.theme.Brand
import com.example.multitasked.ui.theme.Mint
import com.example.multitasked.ui.theme.Pink
import com.example.multitasked.util.rememberDebounced
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Priority.color(): Color = when (this) {
    Priority.HIGH -> Pink
    Priority.MEDIUM -> Amber
    Priority.LOW -> Mint
    Priority.NONE -> Color.Gray
}

private fun Priority.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

private fun formatDate(millis: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))

@Composable
fun BoardDetailScreen(
    viewModel: BoardDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var newTaskTitle by remember { mutableStateOf("") }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<String?>(null) }
    val isGrocery = state.board?.type == BoardType.GROCERY
    val accent = accentFor(state.board?.id?.ifBlank { null } ?: state.board?.name ?: "board")

    val addTask = {
        if (newTaskTitle.isNotBlank()) {
            viewModel.addTask(newTaskTitle.trim())
            newTaskTitle = ""
        }
    }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = rememberDebounced(onBack))
                Spacer(Modifier.weight(1f))
                Box {
                    CircleIconButton(Icons.AutoMirrored.Filled.List, "Sort tasks", onClick = { sortMenuExpanded = true })
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        listOf(
                            TaskSortOption.RECENT to "Most recent",
                            TaskSortOption.ALPHA_ASC to "A → Z",
                            TaskSortOption.ALPHA_DESC to "Z → A",
                            TaskSortOption.INCOMPLETE_FIRST to "To-do first",
                            TaskSortOption.COMPLETED_FIRST to "Done first"
                        ).forEach { (option, label) ->
                            val selected = state.sortOption == option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        label,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                onClick = { viewModel.setSort(option); sortMenuExpanded = false }
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    BoardHero(
                        title = state.board?.name ?: "Board",
                        description = state.board?.description.orEmpty(),
                        accent = accent,
                        completed = state.completedTasks,
                        total = state.totalTasks,
                        progress = state.progress,
                        totalCost = if (isGrocery) state.totalCost else null
                    )
                }

                item { Spacer(Modifier.height(4.dp)) }

                when {
                    state.isLoading && state.tasks.isEmpty() -> item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    state.errorMessage != null -> item {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                                .padding(16.dp)
                        ) {
                            Text(state.errorMessage ?: "Something went wrong", color = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.height(10.dp))
                            GradientButton("Try again", { viewModel.onRetry() }, icon = Icons.Filled.Refresh, height = 44.dp)
                        }
                    }
                    state.tasks.isEmpty() -> item {
                        EmptyState(
                            icon = if (isGrocery) Icons.Filled.ShoppingCart else Icons.Filled.CheckCircle,
                            title = if (isGrocery) "Your list is empty" else "Nothing to do… yet",
                            message = if (isGrocery) "Add the first item below and track the total as you go."
                            else "Add your first task below. Tap a task to set a due date, priority or owner."
                        )
                    }
                    else -> {
                        val todo = state.tasks.count { !it.isDone }
                        item {
                            SectionLabel(
                                if (todo == 0) "All done — nice work" else "$todo to go · ${state.completedTasks} done",
                                Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                        }
                        items(state.tasks, key = { it.id }) { task ->
                            TaskRow(
                                task = task,
                                isExpanded = expandedTaskId == task.id,
                                isGrocery = isGrocery,
                                boardMembers = state.boardMembers,
                                onToggle = { viewModel.toggleTaskDone(task) },
                                onPriceChange = { price -> viewModel.updateTaskPrice(task, price) },
                                onDetailsChange = { notes, dueDate, priority -> viewModel.updateTaskDetails(task, notes, dueDate, priority) },
                                onAssign = { userId -> viewModel.assignTask(task, userId) },
                                onDelete = { viewModel.deleteTask(task) },
                                onExpand = { expandedTaskId = if (expandedTaskId == task.id) null else task.id }
                            )
                        }
                    }
                }
            }

            // Composer docked at the bottom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    placeholder = if (isGrocery) "Add an item…" else "Add a task…",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addTask() }),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                val enabled = newTaskTitle.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (enabled) Brand.colors.gradient
                            else Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        )
                        .clickable(enabled = enabled) { addTask() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Add task",
                        tint = if (enabled) Color.White else Brand.colors.textMuted
                    )
                }
            }
        }

        if (state.showCelebration) {
            ConfettiEffect(onFinished = viewModel::onCelebrationShown)
        }
    }
}

@Composable
private fun BoardHero(
    title: String,
    description: String,
    accent: List<Color>,
    completed: Int,
    total: Int,
    progress: Float,
    totalCost: Double?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(accent))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha = 0.10f), radius = size.height * 0.85f, center = Offset(size.width * 1.0f, 0f))
            drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.5f, center = Offset(size.width * 0.15f, size.height * 1.1f))
        }
        Row(
            modifier = Modifier.padding(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroChip("$completed / $total done")
                    if (totalCost != null) {
                        HeroChip(NumberFormat.getCurrencyInstance().format(totalCost))
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            ProgressRing(progress = if (total == 0) 0f else progress, size = 80.dp)
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.2f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

/** Round, gradient-filled check that animates between states. */
@Composable
private fun RoundCheck(checked: Boolean, onToggle: () -> Unit) {
    val borderColor by animateColorAsState(
        if (checked) Color.Transparent else MaterialTheme.colorScheme.outline,
        label = "checkBorder"
    )
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(if (checked) Modifier.background(Brand.colors.gradient) else Modifier)
            .border(2.dp, borderColor, CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(visible = checked) {
            Icon(Icons.Filled.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskRow(
    task: TaskItem,
    isExpanded: Boolean,
    isGrocery: Boolean,
    boardMembers: List<User>,
    onToggle: () -> Unit,
    onPriceChange: (Double) -> Unit,
    onDetailsChange: (String, Long?, Priority) -> Unit,
    onAssign: (String) -> Unit,
    onDelete: () -> Unit,
    onExpand: () -> Unit
) {
    var notes by remember { mutableStateOf(task.notes) }
    var price by remember { mutableStateOf(if (task.price == 0.0) "" else String.format(Locale.US, "%.2f", task.price)) }
    var priority by remember { mutableStateOf(task.priority) }
    var showDatePicker by remember { mutableStateOf(false) }
    var userMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(task.price) {
        if (price.toDoubleOrNull() ?: 0.0 != task.price) {
            price = if (task.price == 0.0) "" else String.format(Locale.US, "%.2f", task.price)
        }
    }
    LaunchedEffect(task.notes) { if (notes != task.notes) notes = task.notes }
    LaunchedEffect(task.priority) { if (priority != task.priority) priority = task.priority }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = task.dueDate)
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "chevron")
    val assignedUser = boardMembers.find { it.id == task.assignedTo }
    val muted = Brand.colors.textMuted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (task.isDone) 0.6f else 1f))
            .border(
                1.dp,
                if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onExpand)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundCheck(checked = task.isDone, onToggle = onToggle)
            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (task.isDone) muted else MaterialTheme.colorScheme.onSurface,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                )
                val hasMeta = task.priority != Priority.NONE || task.dueDate != null || assignedUser != null
                if (hasMeta) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (task.priority != Priority.NONE) Pill(task.priority.label(), color = task.priority.color())
                        task.dueDate?.let { Pill(formatDate(it), color = MaterialTheme.colorScheme.secondary, icon = Icons.Filled.DateRange) }
                        if (assignedUser != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(assignedUser.name.ifBlank { assignedUser.email }, size = 22.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    assignedUser.name.ifBlank { assignedUser.email },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = muted
                                )
                            }
                        }
                    }
                }
            }

            if (isGrocery) {
                Spacer(Modifier.width(8.dp))
                AppTextField(
                    value = price,
                    onValueChange = {
                        price = it
                        it.toDoubleOrNull()?.let { newPrice -> onPriceChange(newPrice) }
                    },
                    placeholder = "0.00",
                    prefix = "$",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(104.dp)
                )
            }

            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onExpand),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Hide details" else "Show details",
                    tint = muted,
                    modifier = Modifier.rotate(rotation)
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "Add notes…",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel("Priority")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.values().forEach { p ->
                        val selected = priority == p
                        val c = if (p == Priority.NONE) muted else p.color()
                        Text(
                            if (p == Priority.NONE) "None" else p.label(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else c,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) c else c.copy(alpha = 0.14f))
                                .clickable { priority = p }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        datePickerState.selectedDateMillis?.let { "Due ${formatDate(it)}" } ?: "Set due date",
                        color = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Filled.DateRange,
                        onClick = { showDatePicker = true }
                    )
                    Box {
                        Pill(
                            assignedUser?.let { "Owner: ${it.name.ifBlank { it.email }}" } ?: "Assign someone",
                            color = MaterialTheme.colorScheme.primary,
                            icon = Icons.Filled.Person,
                            onClick = { userMenuExpanded = true }
                        )
                        DropdownMenu(expanded = userMenuExpanded, onDismissRequest = { userMenuExpanded = false }) {
                            boardMembers.forEach { member ->
                                DropdownMenuItem(
                                    text = { Text(member.name.ifBlank { member.email }) },
                                    leadingIcon = { Avatar(member.name.ifBlank { member.email }, size = 26.dp) },
                                    onClick = { onAssign(member.id); userMenuExpanded = false }
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.weight(1f))
                    GradientButton(
                        "Save",
                        onClick = { onDetailsChange(notes, datePickerState.selectedDateMillis, priority) },
                        height = 44.dp
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton(onClick = { showDatePicker = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
