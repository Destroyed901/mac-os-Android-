package com.sequoia.desktop.finder

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

enum class FinderSection(val title: String, val icon: ImageVector) {
    FAVORITES("Favorites", Icons.Rounded.Star),
    RECENTS("Recents", Icons.Rounded.Schedule),
    DOWNLOADS("Downloads", Icons.Rounded.Download),
    DOCUMENTS("Documents", Icons.Rounded.Description),
    PICTURES("Pictures", Icons.Rounded.Image),
    VIDEOS("Videos", Icons.Rounded.Movie),
    AUDIO("Audio", Icons.Rounded.AudioFile),
    INTERNAL_STORAGE("Internal Storage", Icons.Rounded.Folder)
}

enum class FinderViewMode { ICONS, LIST, COLUMNS }
enum class FinderSortBy(val label: String) { NAME("По имени"), DATE("По дате"), SIZE("По размеру") }

data class FinderEntry(
    val id: String,
    val name: String,
    val uri: Uri,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val documentFile: DocumentFile? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FinderWindowContent(
    safTreeUriString: String?,
    onSaveSafTreeUri: (String?) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSequoiaColors.current
    val scope = rememberCoroutineScope()

    var currentSection by remember { mutableStateOf(FinderSection.RECENTS) }
    var viewMode by remember { mutableStateOf(FinderViewMode.ICONS) }
    var sortBy by remember { mutableStateOf(FinderSortBy.NAME) }
    var searchQuery by remember { mutableStateOf("") }

    var entries by remember { mutableStateOf<List<FinderEntry>>(emptyList()) }
    var currentSafDir by remember { mutableStateOf<DocumentFile?>(null) }
    var selectedEntry by remember { mutableStateOf<FinderEntry?>(null) }
    var clipboardEntry by remember { mutableStateOf<Pair<FinderEntry, Boolean>?>(null) } // entry to isMove

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FinderEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<FinderEntry?>(null) }
    var infoTarget by remember { mutableStateOf<FinderEntry?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val safPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onSaveSafTreeUri(uri.toString())
            currentSection = FinderSection.INTERNAL_STORAGE
        }
    }

    suspend fun reloadEntries() {
        entries = withContext(Dispatchers.IO) {
            if (currentSection == FinderSection.INTERNAL_STORAGE) {
                val root = safTreeUriString?.let { DocumentFile.fromTreeUri(context, Uri.parse(it)) }
                val dir = currentSafDir ?: root
                if (dir != null && dir.exists()) {
                    dir.listFiles().mapIndexed { index, doc ->
                        FinderEntry(
                            id = "${doc.uri}_$index",
                            name = doc.name ?: "Unnamed",
                            uri = doc.uri,
                            mimeType = doc.type ?: if (doc.isDirectory) "vnd.android.document/directory" else "*/*",
                            sizeBytes = doc.length(),
                            lastModified = doc.lastModified(),
                            isDirectory = doc.isDirectory,
                            documentFile = doc
                        )
                    }
                } else emptyList()
            } else {
                queryMediaStoreSection(context, currentSection)
            }
        }
    }

    LaunchedEffect(currentSection, safTreeUriString, currentSafDir) {
        reloadEntries()
    }

    val filteredSortedEntries = remember(entries, searchQuery, sortBy) {
        val filtered = if (searchQuery.isBlank()) entries
        else entries.filter { it.name.contains(searchQuery, ignoreCase = true) }

        val comparator = when (sortBy) {
            FinderSortBy.NAME -> compareBy<FinderEntry> { !it.isDirectory }.thenBy { it.name.lowercase() }
            FinderSortBy.DATE -> compareBy<FinderEntry> { !it.isDirectory }.thenByDescending { it.lastModified }
            FinderSortBy.SIZE -> compareBy<FinderEntry> { !it.isDirectory }.thenByDescending { it.sizeBytes }
        }
        filtered.sortedWith(comparator)
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Sidebar
        Column(
            modifier = Modifier
                .width(185.dp)
                .fillMaxHeight()
                .background(colors.textPrimary.copy(alpha = 0.04f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Favorites",
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            FinderSection.entries.forEach { section ->
                val selected = currentSection == section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) colors.accent.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable {
                            currentSection = section
                            currentSafDir = null
                            selectedEntry = null
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = section.title,
                        tint = if (selected) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = section.title,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }

        // Main Content Pane
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Finder Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.textPrimary.copy(alpha = 0.03f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (currentSafDir != null && currentSafDir?.parentFile != null) {
                        IconButton(
                            onClick = { currentSafDir = currentSafDir?.parentFile },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // View mode switcher
                    FinderViewMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            FinderViewMode.ICONS -> Icons.Rounded.GridView
                            FinderViewMode.LIST -> Icons.Rounded.ViewList
                            FinderViewMode.COLUMNS -> Icons.Rounded.ViewColumn
                        }
                        IconButton(
                            onClick = { viewMode = mode },
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (viewMode == mode) colors.accent.copy(alpha = 0.25f) else Color.Transparent)
                        ) {
                            Icon(icon, contentDescription = mode.name, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Sort dropdown
                    var sortMenu by remember { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { sortMenu = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(Icons.Rounded.Sort, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(sortBy.label, color = colors.textSecondary, fontSize = 11.sp)
                        }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            FinderSortBy.entries.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.label) },
                                    onClick = { sortBy = s; sortMenu = false }
                                )
                            }
                        }
                    }

                    if (currentSection == FinderSection.INTERNAL_STORAGE && safTreeUriString != null) {
                        IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (clipboardEntry != null && currentSection == FinderSection.INTERNAL_STORAGE && safTreeUriString != null) {
                        TextButton(onClick = {
                            val (clipItem, isMove) = clipboardEntry!!
                            scope.launch {
                                val targetDir = currentSafDir
                                    ?: safTreeUriString.let { DocumentFile.fromTreeUri(context, Uri.parse(it)) }
                                if (targetDir != null) {
                                    val ok = copyDocumentToDirectory(context, clipItem, targetDir)
                                    if (ok && isMove) {
                                        clipItem.documentFile?.delete()
                                    }
                                    clipboardEntry = null
                                    statusBanner = if (ok) "Файл вставлен" else "Не удалось скопировать файл"
                                    reloadEntries()
                                }
                            }
                        }) {
                            Text("Вставить сюда", color = colors.accent, fontSize = 11.sp)
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Поиск", fontSize = 11.sp, color = colors.textSecondary) },
                    singleLine = true,
                    modifier = Modifier.width(170.dp).height(46.dp),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = colors.textPrimary)
                )
            }

            if (statusBanner != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.accent.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusBanner!!, color = colors.textPrimary, fontSize = 11.sp)
                    Text(
                        "Закрыть",
                        color = colors.accent,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { statusBanner = null }
                    )
                }
            }

            // SAF Folder grant prompt for Internal Storage
            if (currentSection == FinderSection.INTERNAL_STORAGE && safTreeUriString == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.accent, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Подключите рабочую папку через Storage Access Framework", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Безопасный доступ без запроса полного доступа ко всей памяти устройства. Выберите папку (например, Download или Documents).",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { safPickerLauncher.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Text("Выбрать папку в Android")
                    }
                }
            } else if (filteredSortedEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Папка пуста или нет разрешений на медиафайлы", color = colors.textSecondary, fontSize = 13.sp)
                        if (currentSection == FinderSection.INTERNAL_STORAGE) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { safPickerLauncher.launch(null) }) {
                                Text("Сменить папку SAF", color = colors.accent)
                            }
                        }
                    }
                }
            } else {
                when (viewMode) {
                    FinderViewMode.ICONS -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(96.dp),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredSortedEntries, key = { it.id }) { entry ->
                                FinderItemCard(
                                    entry = entry,
                                    selected = selectedEntry?.id == entry.id,
                                    onSelect = { selectedEntry = entry },
                                    onOpen = {
                                        if (entry.isDirectory && entry.documentFile != null) {
                                            currentSafDir = entry.documentFile
                                        } else {
                                            openEntryWithSystemApp(context, entry)
                                        }
                                    },
                                    onRename = { renameTarget = entry },
                                    onCopy = { clipboardEntry = entry to false; statusBanner = "Скопировано: ${entry.name}" },
                                    onMove = { clipboardEntry = entry to true; statusBanner = "Вырезано для перемещения: ${entry.name}" },
                                    onDelete = { deleteTarget = entry },
                                    onInfo = { infoTarget = entry }
                                )
                            }
                        }
                    }

                    FinderViewMode.LIST -> {
                        LazyColumn(
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredSortedEntries, key = { it.id }) { entry ->
                                FinderListRow(
                                    entry = entry,
                                    selected = selectedEntry?.id == entry.id,
                                    onSelect = { selectedEntry = entry },
                                    onOpen = {
                                        if (entry.isDirectory && entry.documentFile != null) {
                                            currentSafDir = entry.documentFile
                                        } else {
                                            openEntryWithSystemApp(context, entry)
                                        }
                                    },
                                    onRename = { renameTarget = entry },
                                    onDelete = { deleteTarget = entry },
                                    onInfo = { infoTarget = entry }
                                )
                            }
                        }
                    }

                    FinderViewMode.COLUMNS -> {
                        // Miller Columns view: list + live preview inspector
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(
                                modifier = Modifier.weight(1.3f).fillMaxHeight().padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filteredSortedEntries, key = { it.id }) { entry ->
                                    FinderListRow(
                                        entry = entry,
                                        selected = selectedEntry?.id == entry.id,
                                        onSelect = { selectedEntry = entry },
                                        onOpen = {
                                            if (entry.isDirectory && entry.documentFile != null) {
                                                currentSafDir = entry.documentFile
                                            } else {
                                                openEntryWithSystemApp(context, entry)
                                            }
                                        },
                                        onRename = { renameTarget = entry },
                                        onDelete = { deleteTarget = entry },
                                        onInfo = { infoTarget = entry }
                                    )
                                }
                            }
                            VerticalDivider(color = colors.glassBorder)
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val sel = selectedEntry
                                if (sel == null) {
                                    Text("Выберите файл для просмотра свойств", color = colors.textSecondary, fontSize = 12.sp)
                                } else {
                                    Icon(
                                        imageVector = if (sel.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(sel.name, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Тип: ${sel.mimeType}", color = colors.textSecondary, fontSize = 11.sp)
                                    Text("Размер: ${formatSize(sel.sizeBytes)}", color = colors.textSecondary, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            if (sel.isDirectory && sel.documentFile != null) currentSafDir = sel.documentFile
                                            else openEntryWithSystemApp(context, sel)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                    ) {
                                        Text("Открыть", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Folder Dialog
    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("Новая папка") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Создать папку") },
            text = {
                OutlinedTextField(value = folderName, onValueChange = { folderName = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetDir = currentSafDir ?: safTreeUriString?.let { DocumentFile.fromTreeUri(context, Uri.parse(it)) }
                    targetDir?.createDirectory(folderName.ifBlank { "Новая папка" })
                    showNewFolderDialog = false
                    scope.launch { reloadEntries() }
                }) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Отмена") }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Переименовать") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val renamed = target.documentFile?.renameTo(newName) == true
                    statusBanner = if (renamed) "Переименовано в $newName" else "Переименование доступно для папок SAF"
                    renameTarget = null
                    scope.launch { reloadEntries() }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Отмена") }
            }
        )
    }

    // Delete Confirmation Dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Подтвердите удаление") },
            text = { Text("Удалить «${target.name}»? Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    val deleted = target.documentFile?.delete() == true ||
                        runCatching { context.contentResolver.delete(target.uri, null, null) > 0 }.getOrDefault(false)
                    statusBanner = if (deleted) "Удалено: ${target.name}" else "Система запретила удаление этого файла"
                    deleteTarget = null
                    scope.launch { reloadEntries() }
                }) { Text("Удалить", color = Color(0xFFFF5F57)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            }
        )
    }

    // Properties Dialog
    infoTarget?.let { info ->
        val dateStr = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(info.lastModified))
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            title = { Text("Свойства файла") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Имя: ${info.name}")
                    Text("Тип: ${info.mimeType}")
                    Text("Размер: ${formatSize(info.sizeBytes)}")
                    Text("Изменён: $dateStr")
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTarget = null }) { Text("OK") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinderItemCard(
    entry: FinderEntry,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    val colors = LocalSequoiaColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.28f) else Color.Transparent)
            .combinedClickable(
                onClick = onSelect,
                onDoubleClick = onOpen,
                onLongClick = { menuOpen = true }
            )
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
            contentDescription = entry.name,
            tint = if (entry.isDirectory) Color(0xFF5B9BFF) else colors.textPrimary,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = entry.name,
            color = colors.textPrimary,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Открыть") }, onClick = { menuOpen = false; onOpen() })
            DropdownMenuItem(text = { Text("Свойства") }, onClick = { menuOpen = false; onInfo() })
            DropdownMenuItem(text = { Text("Копировать") }, onClick = { menuOpen = false; onCopy() })
            DropdownMenuItem(text = { Text("Переместить") }, onClick = { menuOpen = false; onMove() })
            DropdownMenuItem(text = { Text("Переименовать") }, onClick = { menuOpen = false; onRename() })
            DropdownMenuItem(text = { Text("Удалить") }, onClick = { menuOpen = false; onDelete() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FinderListRow(
    entry: FinderEntry,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    val colors = LocalSequoiaColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.25f) else Color.Transparent)
            .combinedClickable(
                onClick = onSelect,
                onDoubleClick = onOpen,
                onLongClick = { menuOpen = true }
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                contentDescription = null,
                tint = if (entry.isDirectory) Color(0xFF5B9BFF) else colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(entry.name, color = colors.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            text = if (entry.isDirectory) "Папка" else formatSize(entry.sizeBytes),
            color = colors.textSecondary,
            fontSize = 11.sp
        )

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Открыть") }, onClick = { menuOpen = false; onOpen() })
            DropdownMenuItem(text = { Text("Свойства") }, onClick = { menuOpen = false; onInfo() })
            DropdownMenuItem(text = { Text("Переименовать") }, onClick = { menuOpen = false; onRename() })
            DropdownMenuItem(text = { Text("Удалить") }, onClick = { menuOpen = false; onDelete() })
        }
    }
}

private fun queryMediaStoreSection(context: Context, section: FinderSection): List<FinderEntry> {
    val collection: Uri = when (section) {
        FinderSection.PICTURES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        FinderSection.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        FinderSection.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        FinderSection.DOWNLOADS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        else -> MediaStore.Files.getContentUri("external")
    }

    val projection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    )

    val selection: String? = when (section) {
        FinderSection.DOCUMENTS -> "${MediaStore.MediaColumns.MIME_TYPE} LIKE 'application/%' OR ${MediaStore.MediaColumns.MIME_TYPE} LIKE 'text/%'"
        else -> null
    }

    val list = mutableListOf<FinderEntry>()
    runCatching {
        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

            var count = 0
            while (cursor.moveToNext() && count < 120) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "File_$id"
                val mime = cursor.getString(mimeCol) ?: "*/*"
                val size = cursor.getLong(sizeCol)
                val date = cursor.getLong(dateCol) * 1000L
                val itemUri = ContentUris.withAppendedId(collection, id)
                list.add(
                    FinderEntry(
                        id = "${section.name}_$id",
                        name = name,
                        uri = itemUri,
                        mimeType = mime,
                        sizeBytes = size,
                        lastModified = date,
                        isDirectory = false
                    )
                )
                count++
            }
        }
    }
    return list
}

private suspend fun copyDocumentToDirectory(
    context: Context,
    source: FinderEntry,
    targetDir: DocumentFile
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val created = targetDir.createFile(source.mimeType, source.name) ?: return@withContext false
        context.contentResolver.openInputStream(source.uri)?.use { input ->
            context.contentResolver.openOutputStream(created.uri)?.use { output ->
                input.copyTo(output)
            }
        }
        true
    }.getOrDefault(false)
}

private fun openEntryWithSystemApp(context: Context, entry: FinderEntry) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(entry.uri, entry.mimeType.ifBlank { "*/*" })
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Открыть с помощью").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 Б"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.1f ГБ", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f МБ", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f КБ", kb)
        else -> "$bytes Б"
    }
}
