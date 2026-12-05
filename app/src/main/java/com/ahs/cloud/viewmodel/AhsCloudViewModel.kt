package com.ahs.cloud.viewmodel

import androidx.lifecycle.ViewModel
import com.ahs.cloud.engine.ChunkAndCacheEngine
import com.ahs.cloud.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AhsUiState(
    val activeTab: AppTab = AppTab.HOME,
    val accountName: String = "Hello",
    val searchQuery: String = "",
    val storageRoot: String? = null,
    val selectMode: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
    val galleryFilter: GalleryFilter = GalleryFilter.ALL,
    val isGridView: Boolean = true,
    val backupConfig: AutoBackupConfig = AutoBackupConfig(),
    val lruCache: LruCacheState = LruCacheState(),
    val appLockEnabled: Boolean = false,
    val vaultLockEnabled: Boolean = true,
    val files: List<CloudFileItem> = seedFiles(),
    val activeTransfer: TransferJob? = null,
    val duplicateCandidate: CloudFileItem? = null,
    val inspectedArchive: CloudFileItem? = null,
    val statusBanner: String? = null
)

private fun seedFiles(): List<CloudFileItem> {
    val tb = 1024L * 1024L * 1024L * 1024L
    return listOf(
        CloudFileItem(
            name = "1.zip",
            format = "zip",
            sizeBytes = 758L * 1024L * 1024L,
            sourceFolder = "Download",
            isArchive = true,
            archiveEntries = listOf("media_01.mp4", "shot_02.png", "notes.pdf"),
            chunkCount = ChunkAndCacheEngine.calculateChunkCount(758L * 1024L * 1024L),
            isReassembled = true
        ),
        CloudFileItem(
            name = "14.zip",
            format = "zip",
            sizeBytes = (1.9 * 1024 * 1024 * 1024).toLong(),
            sourceFolder = "Download",
            isArchive = true,
            archiveEntries = listOf("project_4k.mp4", "raw_01.jpg", "backup_index.json"),
            chunkCount = ChunkAndCacheEngine.calculateChunkCount((1.9 * 1024 * 1024 * 1024).toLong()),
            isReassembled = true
        ),
        CloudFileItem(
            name = "Master_1TB.zip",
            format = "zip",
            sizeBytes = 1L * tb,
            sourceFolder = "Camera",
            isArchive = true,
            archiveEntries = listOf("cam_001.mp4", "cam_002.jpg", "timeline.zip"),
            chunkCount = ChunkAndCacheEngine.calculateChunkCount(1L * tb),
            isReassembled = true
        ),
        CloudFileItem(
            name = "Screen_2026.png",
            format = "png",
            sizeBytes = 840L * 1024L,
            sourceFolder = "Screenshots",
            chunkCount = 1,
            isReassembled = true
        )
    )
}

class AhsCloudViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AhsUiState())
    val uiState: StateFlow<AhsUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                storageRoot = if (tab != AppTab.FILES) null else it.storageRoot,
                selectMode = false,
                selectedIds = emptySet()
            )
        }
    }

    fun openStorageRoot(rootName: String?) {
        _uiState.update { it.copy(storageRoot = rootName, selectMode = false, selectedIds = emptySet()) }
    }

    fun setSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun setGalleryFilter(filter: GalleryFilter) {
        _uiState.update { it.copy(galleryFilter = filter) }
    }

    fun toggleGridView() {
        _uiState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun toggleSelectMode() {
        _uiState.update {
            val next = !it.selectMode
            it.copy(selectMode = next, selectedIds = if (!next) emptySet() else it.selectedIds)
        }
    }

    fun toggleItemSelected(id: String) {
        _uiState.update {
            val nextSet = it.selectedIds.toMutableSet()
            if (nextSet.contains(id)) nextSet.remove(id) else nextSet.add(id)
            it.copy(selectMode = true, selectedIds = nextSet)
        }
    }

    fun deleteSelected() {
        _uiState.update { state ->
            if (state.selectedIds.isEmpty()) return@update state.copy(statusBanner = "Select files first")
            val remaining = state.files.filterNot { it.id in state.selectedIds }
            state.copy(
                files = remaining,
                selectedIds = emptySet(),
                selectMode = false,
                statusBanner = "Deleted selected items"
            )
        }
    }

    fun toggleStar(id: String) {
        _uiState.update { state ->
            state.copy(
                files = state.files.map { if (it.id == id) it.copy(isStarred = !it.isStarred) else it }
            )
        }
    }

    fun inspectArchive(item: CloudFileItem?) {
        _uiState.update { it.copy(inspectedArchive = item) }
    }

    fun uploadFile(
        name: String,
        format: String,
        sizeBytes: Long,
        sourceFolder: String,
        isArchive: Boolean = false,
        forceDuplicate: Boolean = false
    ) {
        val candidate = CloudFileItem(
            name = name,
            format = format,
            sizeBytes = sizeBytes,
            sourceFolder = sourceFolder,
            telegramFolder = "AHS Cloud",
            isArchive = isArchive,
            archiveEntries = if (isArchive) listOf("part_a.mp4", "part_b.jpg", "manifest.txt") else emptyList(),
            chunkCount = ChunkAndCacheEngine.calculateChunkCount(sizeBytes),
            isReassembled = true
        )

        val current = _uiState.value
        if (!forceDuplicate && ChunkAndCacheEngine.isExactDuplicate(current.files, candidate)) {
            _uiState.update { it.copy(duplicateCandidate = candidate) }
            return
        }

        val chunks = candidate.chunkCount

        _uiState.update { state ->
            val updatedCache = ChunkAndCacheEngine.enforceLruPool(state.lruCache, sizeBytes.coerceAtMost(240L * 1024L * 1024L))
            state.copy(
                duplicateCandidate = null,
                files = listOf(candidate) + state.files,
                lruCache = updatedCache,
                activeTransfer = TransferJob(
                    fileName = candidate.name,
                    sourceFolder = candidate.sourceFolder,
                    targetTelegramFolder = "AHS Cloud",
                    totalChunks = chunks,
                    completedChunks = chunks,
                    progressPercent = 100,
                    speedLabel = "1.6 MB/s",
                    statusText = "Reassembled in AHS Cloud ($chunks parts)",
                    isDownload = false
                ),
                statusBanner = "Stored in AHS Cloud/${candidate.sourceFolder} (${candidate.formattedSize()})"
            )
        }
    }

    fun dismissDuplicateWarning() {
        _uiState.update { it.copy(duplicateCandidate = null) }
    }

    fun downloadSelectedOrFirst() {
        _uiState.update { state ->
            val target = state.files.firstOrNull { it.id in state.selectedIds } ?: state.files.firstOrNull()
            if (target == null) return@update state
            state.copy(
                activeTransfer = TransferJob(
                    fileName = target.name,
                    sourceFolder = target.sourceFolder,
                    targetTelegramFolder = "AHS Cloud",
                    totalChunks = target.chunkCount,
                    completedChunks = target.chunkCount,
                    progressPercent = 100,
                    speedLabel = "2.4 MB/s",
                    statusText = "Reassembled to ${target.sourceFolder}",
                    isDownload = true
                ),
                statusBanner = "Downloaded ${target.name} to ${target.sourceFolder}"
            )
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        _uiState.update { it.copy(backupConfig = it.backupConfig.copy(enabled = enabled)) }
    }

    fun setOnlyWifi(onlyWifi: Boolean) {
        _uiState.update { it.copy(backupConfig = it.backupConfig.copy(onlyWifi = onlyWifi)) }
    }

    fun toggleBackupCategory(category: String) {
        _uiState.update { state ->
            val map = state.backupConfig.categories.toMutableMap()
            map[category] = !(map[category] ?: false)
            state.copy(backupConfig = state.backupConfig.copy(categories = map))
        }
    }

    fun toggleVaultLock() {
        _uiState.update { it.copy(vaultLockEnabled = !it.vaultLockEnabled) }
    }

    fun toggleAppLock() {
        _uiState.update { it.copy(appLockEnabled = !it.appLockEnabled) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}
