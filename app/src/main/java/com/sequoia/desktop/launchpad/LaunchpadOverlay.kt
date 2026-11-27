package com.sequoia.desktop.launchpad

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sequoia.desktop.core.model.InstalledAppInfo
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.designsystem.SequoiaGlassPanel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LaunchpadOverlay(
    apps: List<InstalledAppInfo>,
    customOrder: List<String>,
    pinnedPackages: List<String>,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onTogglePinDock: (String) -> Unit,
    onAddToDesktop: (InstalledAppInfo) -> Unit,
    onSwapOrder: (String, String) -> Unit
) {
    val colors = LocalSequoiaColors.current
    var query by remember { mutableStateOf("") }
    var swapCandidatePkg by remember { mutableStateOf<String?>(null) }

    val orderedApps = remember(apps, customOrder) {
        if (customOrder.isEmpty()) apps
        else {
            val map = apps.associateBy { it.packageName }
            val ordered = customOrder.mapNotNull { map[it] }
            val remaining = apps.filterNot { customOrder.contains(it.packageName) }
            ordered + remaining
        }
    }

    val filtered = remember(orderedApps, query) {
        if (query.isBlank()) orderedApps
        else orderedApps.filter { it.name.contains(query, ignoreCase = true) }
    }

    val pages = remember(filtered) {
        filtered.chunked(21).ifEmpty { listOf(emptyList()) }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80B0F1A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
            .padding(top = 42.dp, bottom = 96.dp, start = 56.dp, end = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Search Bar
        SequoiaGlassPanel(cornerRadius = 14.dp, modifier = Modifier.width(300.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Поиск в Launchpad", color = colors.textSecondary, fontSize = 13.sp) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (swapCandidatePkg != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Нажмите на другое приложение, чтобы поменять местами (или нажмите сюда для отмены)",
                color = colors.accent,
                fontSize = 12.sp,
                modifier = Modifier.clickable { swapCandidatePkg = null }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { pageIndex ->
            val pageApps = pages[pageIndex]
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(pageApps, key = { it.packageName }) { app ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val isPinned = pinnedPackages.contains(app.packageName)
                    val isSwapSelected = swapCandidatePkg == app.packageName

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSwapSelected) colors.accent.copy(alpha = 0.25f) else Color.Transparent)
                            .combinedClickable(
                                onClick = {
                                    val candidate = swapCandidatePkg
                                    if (candidate != null) {
                                        onSwapOrder(candidate, app.packageName)
                                        swapCandidatePkg = null
                                    } else {
                                        onLaunchApp(app)
                                    }
                                },
                                onLongClick = { menuOpen = true }
                            )
                            .padding(6.dp)
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .shadow(8.dp, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Android, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = app.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Запустить") },
                                onClick = { menuOpen = false; onLaunchApp(app) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isPinned) "Открепить от Dock" else "Закрепить в Dock") },
                                onClick = { menuOpen = false; onTogglePinDock(app.packageName) }
                            )
                            DropdownMenuItem(
                                text = { Text("Добавить ярлык на рабочий стол") },
                                onClick = { menuOpen = false; onAddToDesktop(app) }
                            )
                            DropdownMenuItem(
                                text = { Text("Изменить порядок") },
                                onClick = { menuOpen = false; swapCandidatePkg = app.packageName }
                            )
                        }
                    }
                }
            }
        }

        // Page indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { idx ->
                Box(
                    modifier = Modifier
                        .size(if (pagerState.currentPage == idx) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (pagerState.currentPage == idx) Color.White
                            else Color.White.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }
}

@Composable
fun SpotlightOverlay(
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit
) {
    val colors = LocalSequoiaColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(query, apps) {
        if (query.isBlank()) emptyList()
        else apps.filter { it.name.contains(query, ignoreCase = true) }.take(7)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66060911))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() },
        contentAlignment = Alignment.TopCenter
    ) {
        SequoiaGlassPanel(
            modifier = Modifier
                .padding(top = 110.dp)
                .width(540.dp),
            cornerRadius = 18.dp,
            elevated = true
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.accent, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Поиск Spotlight", color = colors.textSecondary, fontSize = 18.sp) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                results.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(app.name, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
