package com.ahs.cloud.engine

import com.ahs.cloud.model.CloudFileItem
import com.ahs.cloud.model.LruCacheState
import kotlin.math.ceil

object ChunkAndCacheEngine {
    const val CHUNK_SIZE_BYTES: Long = 64L * 1024L * 1024L

    fun calculateChunkCount(sizeBytes: Long): Int {
        if (sizeBytes <= CHUNK_SIZE_BYTES) return 1
        return ceil(sizeBytes.toDouble() / CHUNK_SIZE_BYTES.toDouble()).toInt()
    }

    fun isExactDuplicate(existing: List<CloudFileItem>, candidate: CloudFileItem): Boolean {
        return existing.any { item ->
            item.name.equals(candidate.name, ignoreCase = true) &&
                item.sizeBytes == candidate.sizeBytes &&
                item.format.equals(candidate.format, ignoreCase = true)
        }
    }

    fun enforceLruPool(cache: LruCacheState, addedBytes: Long): LruCacheState {
        var current = cache.usedBytes + addedBytes
        var evicted = 0
        val reclaimBlock = 160L * 1024L * 1024L
        while (current > cache.maxBytes && current > reclaimBlock) {
            current -= reclaimBlock
            evicted += 1
        }
        return cache.copy(usedBytes = current, lastEvictedCount = evicted)
    }
}
