package com.ahs.cloud.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahs.cloud.model.*
import com.ahs.cloud.ui.theme.*
import com.ahs.cloud.viewmodel.AhsUiState
import com.ahs.cloud.viewmodel.AhsCloudViewModel

@Composable
fun AhsCloudApp(vm: AhsCloudViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    var showBackupSheet by remember { mutableStateOf(false) }
    var showVaultSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CreamBg,
        bottomBar = {
            BottomNavPill(
                activeTab = state.activeTab,
                onSelect = vm::selectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.activeTab) {
                AppTab.HOME -> HomeScreen(
                    state = state,
                    onQuickUpload = {
                        vm.uploadFile(
                            name = "IMG_${(1000..9999).random()}.jpg",
                            format = "jpg",
                            sizeBytes = 2450L * 1024L,
                            sourceFolder = "Camera"
                        )
                    },
                    onUpload1Tb = {
                        val tb = 1024L * 1024L * 1024L * 1024L
                        vm.uploadFile(
                            name = "Pack_1TB_${(1..99).random()}.zip",
                            format = "zip",
                            sizeBytes = tb,
                            sourceFolder = "Download",
                            isArchive = true
                        )
                    },
                    onOpenCloud = { vm.selectTab(AppTab.CLOUD) },
                    onOpenFiles = { vm.selectTab(AppTab.FILES) }
                )

                AppTab.FILES -> FilesScreen(
                    state = state,
                    onOpenRoot = vm::openStorageRoot,
                    onToggleSelectMode = vm::toggleSelectMode,
                    onToggleItemSelected = vm::toggleItemSelected,
                    onDeleteSelected = vm::deleteSelected,
                    onDownload = vm::downloadSelectedOrFirst,
                    onToggleGrid = vm::toggleGridView
                )

                AppTab.CLOUD -> CloudScreen(
                    state = state,
                    onFilterChange = vm::setGalleryFilter,
                    onToggleGrid = vm::toggleGridView,
                    onToggleSelectMode = vm::toggleSelectMode,
                    onToggleItemSelected = vm::toggleItemSelected,
                    onDeleteSelected = vm::deleteSelected,
                    onToggleStar = vm::toggleStar,
                    onInspectArchive = vm::inspectArchive,
                    onDownload = vm::downloadSelectedOrFirst,
                    onOpenVault = { showVaultSheet = true },
                    onUploadSample = {
                        vm.uploadFile(
                            name = "Shot_${(10..99).random()}.png",
                            format = "png",
                            sizeBytes = 1280L * 1024L,
                            sourceFolder = "Screenshots"
                        )
                    },
                    onUploadLargeTb = { tbCount ->
                        val tb = 1024L * 1024L * 1024L * 1024L
                        vm.uploadFile(
                            name = "Ahs_${tbCount}TB_Bundle.zip",
                            format = "zip",
                            sizeBytes = tb * tbCount,
                            sourceFolder = "Camera",
                            isArchive = true
                        )
                    }
                )

                AppTab.SEARCH -> SearchScreen(
                    state = state,
                    onQueryChange = vm::setSearchQuery,
                    onInspectArchive = vm::inspectArchive
                )

                AppTab.TOOLS -> ToolsScreen(
                    state = state,
                    onOpenAutoBackup = { showBackupSheet = true },
                    onOpenVault = { showVaultSheet = true },
                    onDownload = vm::downloadSelectedOrFirst,
                    onDeleteSelected = vm::deleteSelected
                )
            }

            if (state.statusBanner != null) {
                Surface(
                    color = InkDark,
                    contentColor = SurfaceWhite,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                        .clickable { vm.clearBanner() }
                ) {
                    Text(
                        text = state.statusBanner!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (state.duplicateCandidate != null) {
        val dup = state.duplicateCandidate!!
        AlertDialog(
            onDismissRequest = vm::dismissDuplicateWarning,
            title = { Text("Duplicate File Warning", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Same name (${dup.name}), exact size (${dup.formattedSize()}), and format (.${dup.format}) already exist."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.uploadFile(
                            name = dup.name,
                            format = dup.format,
                            sizeBytes = dup.sizeBytes,
                            sourceFolder = dup.sourceFolder,
                            isArchive = dup.isArchive,
                            forceDuplicate = true
                        )
                    }
                ) { Text("Upload Anyway") }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissDuplicateWarning) { Text("Cancel") }
            }
        )
    }

    if (state.inspectedArchive != null) {
        val zipItem = state.inspectedArchive!!
        AlertDialog(
            onDismissRequest = { vm.inspectArchive(null) },
            title = { Text(zipItem.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Folder: AHS Cloud / ${zipItem.sourceFolder}", fontSize = 13.sp, color = MutedText)
                    Text("Size: ${zipItem.formattedSize()} • ${zipItem.chunkCount} parts", fontSize = 13.sp)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    zipItem.archiveEntries.forEach { entry ->
                        Text("• $entry", fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { vm.inspectArchive(null) }) { Text("Close") }
            }
        )
    }

    if (showBackupSheet) {
        AutoBackupDialog(
            state = state,
            onDismiss = { showBackupSheet = false },
            onToggleEnabled = vm::setAutoBackupEnabled,
            onToggleWifi = vm::setOnlyWifi,
            onToggleCategory = vm::toggleBackupCategory
        )
    }

    if (showVaultSheet) {
        AlertDialog(
            onDismissRequest = { showVaultSheet = false },
            title = { Text("vault", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vault Lock (Fingerprint + PIN)", fontSize = 13.sp)
                        Switch(checked = state.vaultLockEnabled, onCheckedChange = { vm.toggleVaultLock() })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("App Lock", fontSize = 13.sp)
                        Switch(checked = state.appLockEnabled, onCheckedChange = { vm.toggleAppLock() })
                    }
                    Text("Telegram Storage Folder: AHS Cloud", fontSize = 12.sp, color = MutedText)
                }
            },
            confirmButton = {
                Button(onClick = { showVaultSheet = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun HomeScreen(
    state: AhsUiState,
    onQuickUpload: () -> Unit,
    onUpload1Tb: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenFiles: () -> Unit
) {
    val usedMb = state.lruCache.usedBytes / (1024L * 1024L)
    val maxMb = state.lruCache.maxBytes / (1024L * 1024L)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Good evening", fontSize = 13.sp, color = MutedText)
                    Text(state.accountName, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(InkDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            state.accountName.take(1).uppercase(),
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(OnlineGreen)
                            .border(2.dp, CreamBg, CircleShape)
                            .align(Alignment.BottomEnd)
                    )
                }
            }
        }

        item {
            Surface(
                color = InkDark,
                contentColor = SurfaceWhite,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(AccentBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("A", color = SurfaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("Telegram Cloud • AHS Cloud", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text("LRU $usedMb/$maxMb MB", fontSize = 11.sp, color = Color(0xFFB5B5B0))
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("${state.files.size} files", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Stored inside AHS Cloud folder", fontSize = 12.sp, color = Color(0xFFB5B5B0))

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onQuickUpload,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f), contentColor = SurfaceWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Upload", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }

                        Button(
                            onClick = onUpload1Tb,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f), contentColor = SurfaceWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("1 TB+", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }

                        Button(
                            onClick = onOpenCloud,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f), contentColor = SurfaceWhite),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Cloud", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }

        item {
            Text("Library", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    LibraryRow("Photos & videos", "On this phone", onOpenCloud)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Music", "Songs, albums, playlists", onOpenFiles)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("People", "Grouped by face", onOpenCloud)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Starred", "Cloud and device", onOpenCloud)
                }
            }
        }

        item {
            Text("On this device", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val stats = listOf(
                    "Images 17149" to OnlineGreen,
                    "Videos 564" to Color(0xFF7C3AED),
                    "Audio 2310" to Color(0xFFEA580C),
                    "Docs 300" to AccentBlue,
                    "Apps 9" to Color(0xFF0D9488),
                    "Archives 6" to ArchiveGold
                )
                items(stats) { (label, dotColor) ->
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { onOpenCloud() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().clickable { onOpenFiles() }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Phone storage", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("98%", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { 0.98f },
                        color = AlertRed,
                        trackColor = Color(0xFFECEAE4),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("105 GB of 106 GB used", fontSize = 12.sp, color = MutedText)
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 12.sp, color = MutedText)
        }
        Text(">", color = MutedText, fontSize = 16.sp)
    }
}

@Composable
private fun FilesScreen(
    state: AhsUiState,
    onOpenRoot: (String?) -> Unit,
    onToggleSelectMode: () -> Unit,
    onToggleItemSelected: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onDownload: () -> Unit,
    onToggleGrid: () -> Unit
) {
    if (state.storageRoot == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Files", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    LibraryRow("Internal Storage", "105 GB used of 106 GB") { onOpenRoot("Internal Storage") }
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("External Storage", "SD card & removable storage") { onOpenRoot("External Storage") }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onOpenRoot(null) }) { Text("Back") }
                Text(state.storageRoot!!, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onToggleSelectMode) { Text(if (state.selectMode) "Done" else "Select") }
                if (state.selectMode && state.selectedIds.isNotEmpty()) {
                    TextButton(onClick = onDeleteSelected) { Text("Delete", color = AlertRed) }
                }
                TextButton(onClick = onDownload) { Text("Download") }
                TextButton(onClick = onToggleGrid) { Text(if (state.isGridView) "List" else "Grid") }
            }
        }

        if (state.isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.files, key = { it.id }) { item ->
                    CompactSelectableCard(
                        item = item,
                        selected = item.id in state.selectedIds,
                        onClick = { onToggleItemSelected(item.id) }
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.files, key = { it.id }) { item ->
                    CompactSelectableCard(
                        item = item,
                        selected = item.id in state.selectedIds,
                        onClick = { onToggleItemSelected(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudScreen(
    state: AhsUiState,
    onFilterChange: (GalleryFilter) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSelectMode: () -> Unit,
    onToggleItemSelected: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleStar: (String) -> Unit,
    onInspectArchive: (CloudFileItem) -> Unit,
    onDownload: () -> Unit,
    onOpenVault: () -> Unit,
    onUploadSample: () -> Unit,
    onUploadLargeTb: (Int) -> Unit
) {
    val visibleFiles = remember(state.files, state.galleryFilter) {
        when (state.galleryFilter) {
            GalleryFilter.ALL -> state.files
            GalleryFilter.PHOTOS -> state.files.filter { it.format in listOf("jpg", "jpeg", "png", "webp") }
            GalleryFilter.VIDEOS -> state.files.filter { it.format in listOf("mp4", "mkv", "mov") }
            GalleryFilter.ZIP -> state.files.filter { it.isArchive || it.format.equals("zip", true) }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Cloud", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(OnlineGreen))
                        Text("${state.accountName} • AHS Cloud", fontSize = 12.sp, color = MutedText)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpenVault) { Text("vault") }
                    TextButton(onClick = onToggleSelectMode) { Text(if (state.selectMode) "Done" else "Select") }
                    if (state.selectedIds.isNotEmpty()) {
                        TextButton(onClick = onDeleteSelected) { Text("Delete", color = AlertRed) }
                    }
                    TextButton(onClick = onToggleGrid) { Text(if (state.isGridView) "List" else "Grid") }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onUploadSample,
                    colors = ButtonDefaults.buttonColors(containerColor = InkDark, contentColor = SurfaceWhite),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Upload") }

                OutlinedButton(
                    onClick = { onUploadLargeTb(1) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("1–3 TB Split") }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GalleryFilter.entries) { filter ->
                    val active = state.galleryFilter == filter
                    Surface(
                        color = if (active) InkDark else SurfaceWhite,
                        contentColor = if (active) SurfaceWhite else InkDark,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { onFilterChange(filter) }
                    ) {
                        Text(
                            text = filter.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (state.activeTransfer != null) {
            val tr = state.activeTransfer!!
            item {
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onDownload() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (tr.isDownload) "Downloading" else "Uploading"} ${tr.completedChunks} of ${tr.totalChunks}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${tr.progressPercent}% • ${tr.speedLabel} • ${tr.statusText}",
                                fontSize = 12.sp,
                                color = MutedText
                            )
                        }
                        Text("DL", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AccentBlue)
                    }
                }
            }
        }

        item {
            Text("Files ${visibleFiles.size}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MutedText)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleFiles.chunked(2).forEach { pair ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { file ->
                            val isSelected = file.id in state.selectedIds
                            val scale by animateFloatAsState(
                                targetValue = if (isSelected) 1.04f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "scale"
                            )
                            val containerBg by animateColorAsState(
                                targetValue = if (isSelected) InkDark else SurfaceWhite,
                                label = "bg"
                            )
                            val titleColor by animateColorAsState(
                                targetValue = if (isSelected) SurfaceWhite else InkDark,
                                label = "title"
                            )

                            Surface(
                                color = containerBg,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(scale)
                                    .clickable {
                                        if (state.selectMode) onToggleItemSelected(file.id)
                                        else if (file.isArchive) onInspectArchive(file)
                                        else onToggleItemSelected(file.id)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.08f))
                                                .align(Alignment.TopEnd)
                                                .clickable { onToggleStar(file.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (file.isStarred) "*" else "o",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) SurfaceWhite else MutedText
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (file.isArchive) ArchiveGoldSoft else Color(0xFFEEF4FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (file.isArchive) ArchiveGold else AccentBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = file.format.take(3).uppercase(),
                                                color = SurfaceWhite,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = file.name,
                                        color = titleColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${file.formattedSize()} • ${file.sourceFolder}",
                                        color = if (isSelected) Color(0xFFD0D0CA) else MutedText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSelectableCard(
    item: CloudFileItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.035f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "selScale"
    )
    Surface(
        color = if (selected) InkDark else SurfaceWhite,
        contentColor = if (selected) SurfaceWhite else InkDark,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) AccentBlue else Color(0xFFEEF4FF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selected) "OK" else item.sourceFolder.take(2).uppercase(),
                    color = if (selected) SurfaceWhite else AccentBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${item.sourceFolder} • ${item.formattedSize()}", fontSize = 11.sp, color = if (selected) Color(0xFFC7C7C2) else MutedText)
            }
        }
    }
}

@Composable
private fun SearchScreen(
    state: AhsUiState,
    onQueryChange: (String) -> Unit,
    onInspectArchive: (CloudFileItem) -> Unit
) {
    val query = state.searchQuery.trim().lowercase()
    val matches = remember(state.files, query) {
        if (query.isEmpty()) state.files
        else state.files.filter {
            it.name.lowercase().contains(query) ||
                it.sourceFolder.lowercase().contains(query) ||
                it.archiveEntries.any { e -> e.lowercase().contains(query) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Search", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Search files, folders, or inside ZIP") },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matches, key = { it.id }) { item ->
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { if (item.isArchive) onInspectArchive(item) }
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("AHS Cloud / ${item.sourceFolder} • ${item.formattedSize()}", fontSize = 11.sp, color = MutedText)
                        }
                        if (item.isArchive) Text("ZIP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ArchiveGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsScreen(
    state: AhsUiState,
    onOpenAutoBackup: () -> Unit,
    onOpenVault: () -> Unit,
    onDownload: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tools", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Free up space and manage your files", fontSize = 12.sp, color = MutedText)
                }
                TextButton(onClick = onOpenVault) { Text("vault") }
            }
        }

        item {
            Surface(color = SurfaceWhite, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    LibraryRow(
                        title = "Auto backup",
                        subtitle = if (state.backupConfig.onlyWifi) "Only Wi-Fi • Categories" else "Mobile MB allowed • Categories",
                        onClick = onOpenAutoBackup
                    )
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Large files", "Files over 50 MB, biggest first", onOpenAutoBackup)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Duplicates", "Strict name + size + format check", onOpenAutoBackup)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Recycle bin", "Delete selected cloud items", onDeleteSelected)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Downloads", "Restore to original device folders", onDownload)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Hidden files", "Dot-files and hidden folders", onOpenVault)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Compress", "Zip files into Downloads", onOpenAutoBackup)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Extract", "Browse & unpack ZIP without extraction", onOpenAutoBackup)
                    HorizontalDivider(color = Color(0xFFF1EFE9))
                    LibraryRow("Apps", "Installed apps, info and APK sharing", onOpenAutoBackup)
                }
            }
        }
    }
}

@Composable
private fun AutoBackupDialog(
    state: AhsUiState,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleWifi: (Boolean) -> Unit,
    onToggleCategory: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Auto backup", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto backup active", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(checked = state.backupConfig.enabled, onCheckedChange = onToggleEnabled)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.backupConfig.onlyWifi) "Only Wi-Fi (ON)" else "Only Wi-Fi (OFF - Mobile MB ON)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(checked = state.backupConfig.onlyWifi, onCheckedChange = onToggleWifi)
                }
                HorizontalDivider()
                state.backupConfig.categories.forEach { (category, checked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleCategory(category) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(category, fontSize = 13.sp)
                        Checkbox(checked = checked, onCheckedChange = { onToggleCategory(category) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Save") }
        }
    )
}

@Composable
private fun BottomNavPill(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    color = if (selected) InkDark else Color.Transparent,
                    contentColor = if (selected) SurfaceWhite else MutedText,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable { onSelect(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val shortCode = when (tab) {
                            AppTab.HOME -> "Home"
                            AppTab.FILES -> "Files"
                            AppTab.CLOUD -> "Cloud"
                            AppTab.SEARCH -> "Find"
                            AppTab.TOOLS -> "Tools"
                        }
                        Text(shortCode, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
