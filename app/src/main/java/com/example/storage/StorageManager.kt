package com.example.storage

import android.content.Context
import com.example.data.local.db.AnamolDatabase
import java.io.File

data class StorageSummary(
    val databaseBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val totalAppDataBytes: Long = 0L
)

class StorageManager(private val context: Context) {

    fun calculateSummary(): StorageSummary {
        val dbFile = context.getDatabasePath(AnamolDatabase.DB_NAME)
        val walFile = File("${dbFile.path}-wal")
        val shmFile = File("${dbFile.path}-shm")
        val dbBytes = safeSize(dbFile) + safeSize(walFile) + safeSize(shmFile)
        val cacheBytes = dirSize(context.cacheDir)
        val prefsDir = File(context.filesDir, "datastore")
        val prefsBytes = dirSize(prefsDir)
        return StorageSummary(
            databaseBytes = dbBytes,
            cacheBytes = cacheBytes,
            totalAppDataBytes = dbBytes + cacheBytes + prefsBytes
        )
    }

    fun clearCache(): Boolean {
        return runCatching {
            context.cacheDir.deleteRecursively()
            context.cacheDir.mkdirs()
            true
        }.getOrDefault(false)
    }

    private fun safeSize(file: File): Long = if (file.exists()) file.length() else 0L

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
