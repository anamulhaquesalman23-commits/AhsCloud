package com.ahs.cloud.model

import java.util.UUID

enum class AppTab(val label: String) {
    HOME("Home"),
    FILES("Files"),
    CLOUD("Cloud"),
    SEARCH("Search"),
    TOOLS("Tools")
}

enum class GalleryFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    ZIP("ZIP")
}

data class CloudFileItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val format: String,
    val sizeBytes: Long,
    val sourceFolder: String,
    val telegramFolder: String = "AHS Cloud",
    val isArchive: Boolean = false,
    val archiveEntries: List<String> = emptyList(),
    val isStarred: Boolean = false,
    val chunkCount: Int = 1,
    val isReassembled: Boolean = true
) {
    fun formattedSize(): String {
        val tb = 1024L * 1024L * 1024L * 1024L
        val gb = 1024L * 1024L * 1024L
        val mb = 1024L * 1024L
        val kb = 1024L
        return when {
            sizeBytes >= tb -> String.format("%.2f TB", sizeBytes.toDouble() / tb)
            sizeBytes >= gb -> String.format("%.2f GB", sizeBytes.toDouble() / gb)
            sizeBytes >= mb -> String.format("%.1f MB", sizeBytes.toDouble() / mb)
            sizeBytes >= kb -> String.format("%d KB", sizeBytes / kb)
            else -> "$sizeBytes B"
        }
    }
}

data class TransferJob(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val sourceFolder: String,
    val targetTelegramFolder: String = "AHS Cloud",
    val totalChunks: Int,
    val completedChunks: Int,
    val progressPercent: Int,
    val speedLabel: String,
    val statusText: String,
    val isDownload: Boolean = false
)

data class AutoBackupConfig(
    val enabled: Boolean = true,
    val onlyWifi: Boolean = true,
    val categories: Map<String, Boolean> = mapOf(
        "Photos" to true,
        "Videos" to true,
        "File" to true,
        "ZIP" to true,
        "PDF" to true,
        "Mobile contact" to false,
        "Docs" to true,
        "HTML" to false
    )
)

data class LruCacheState(
    val maxBytes: Long = (2048L + 10L) * 1024L * 1024L,
    val usedBytes: Long = 1820L * 1024L * 1024L,
    val lastEvictedCount: Int = 0
)
