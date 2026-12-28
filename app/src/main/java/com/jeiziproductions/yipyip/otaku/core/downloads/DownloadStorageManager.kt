package com.jeiziproductions.yipyip.otaku.core.downloads

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File
import java.io.OutputStream

data class DownloadOutputTarget(
    val uri: Uri,
    val relativePath: String,
    val isMediaStorePending: Boolean,
    val rawFile: File? = null
)

/**
 * Storage compatibility layer for Yipyip Otaku Downloads (v1.3.0 Phase 5).
 *
 * - API 29+: MediaStore (`Download/Yipyip Otaku/Anime` and `Movies/Yipyip Otaku`) with `IS_PENDING`.
 * - App Storage: app-managed external files dir (or internal files dir fallback).
 * - Custom Folder: Android Storage Access Framework (persisted tree URI via `DocumentsContract`).
 * - API 26–28: safe fallback to app-managed storage without requiring unrestricted permissions.
 */
class DownloadStorageManager(private val context: Context) {

    private val appContext = context.applicationContext ?: context

    fun persistCustomFolderPermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
    }

    fun hasCustomFolderPermission(treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false
        val target = Uri.parse(treeUriString)
        return appContext.contentResolver.persistedUriPermissions.any {
            it.uri == target && it.isWritePermission && it.isReadPermission
        }
    }

    fun getAvailableDeviceBytes(): Long = runCatching {
        val path = appContext.getExternalFilesDir(null) ?: appContext.filesDir
        val stat = StatFs(path.absolutePath)
        stat.availableBytes
    }.getOrDefault(0L)

    fun createOutputTarget(
        location: DownloadStorageLocation,
        animeTitle: String,
        fileName: String,
        mimeType: String,
        customTreeUri: String?
    ): DownloadOutputTarget {
        val safeAnime = DownloadLogic.sanitizeFileName(animeTitle)
        val safeFile = DownloadLogic.sanitizeFileName(fileName)

        // 1. Custom SAF folder (only if authorized)
        if (location == DownloadStorageLocation.CUSTOM_FOLDER && hasCustomFolderPermission(customTreeUri)) {
            val created = createSafDocument(Uri.parse(customTreeUri!!), safeAnime, safeFile, mimeType)
            if (created != null) {
                return DownloadOutputTarget(
                    uri = created,
                    relativePath = "$safeAnime/$safeFile",
                    isMediaStorePending = false
                )
            }
        }

        // 2. Public Downloads or Movies via MediaStore on API 29+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (location) {
                DownloadStorageLocation.PUBLIC_DOWNLOADS -> {
                    val relDir = DownloadLogic.buildPublicRelativeDir(location, safeAnime)
                    createMediaStoreEntry(
                        collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        relDir = relDir,
                        fileName = safeFile,
                        mimeType = mimeType
                    )?.let { uri ->
                        return DownloadOutputTarget(
                            uri = uri,
                            relativePath = "$relDir/$safeFile",
                            isMediaStorePending = true
                        )
                    }
                }
                DownloadStorageLocation.MOVIES_GALLERY -> {
                    val relDir = DownloadLogic.buildPublicRelativeDir(location, safeAnime)
                    createMediaStoreEntry(
                        collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        relDir = relDir,
                        fileName = safeFile,
                        mimeType = mimeType
                    )?.let { uri ->
                        return DownloadOutputTarget(
                            uri = uri,
                            relativePath = "$relDir/$safeFile",
                            isMediaStorePending = true
                        )
                    }
                }
                else -> Unit
            }
        }

        // 3. App-managed storage fallback (reliable on API 26–28 and when external is unavailable)
        val baseDir = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: appContext.filesDir
        val dir = File(baseDir, "YipyipOtaku/Anime/$safeAnime").apply { mkdirs() }
        val file = File(dir, safeFile)
        return DownloadOutputTarget(
            uri = Uri.fromFile(file),
            relativePath = "YipyipOtaku/Anime/$safeAnime/$safeFile",
            isMediaStorePending = false,
            rawFile = file
        )
    }

    fun openOutputStream(target: DownloadOutputTarget, append: Boolean): OutputStream? {
        return runCatching {
            if (target.rawFile != null) {
                java.io.FileOutputStream(target.rawFile, append)
            } else {
                val mode = if (append) "wa" else "wt"
                appContext.contentResolver.openOutputStream(target.uri, mode)
            }
        }.getOrNull()
    }

    fun finalizeOutputTarget(target: DownloadOutputTarget, mimeType: String) {
        if (target.isMediaStorePending && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            runCatching {
                appContext.contentResolver.update(target.uri, values, null, null)
            }
        }
        target.rawFile?.let { file ->
            if (file.exists()) {
                runCatching {
                    MediaScannerConnection.scanFile(appContext, arrayOf(file.absolutePath), arrayOf(mimeType), null)
                }
            }
        }
    }

    fun cleanupPartialTarget(target: DownloadOutputTarget) {
        runCatching {
            if (target.rawFile != null) {
                if (target.rawFile.exists()) target.rawFile.delete()
            } else {
                appContext.contentResolver.delete(target.uri, null, null)
            }
        }
    }

    fun deleteFile(record: DownloadRecord): Boolean {
        val uriStr = record.localUri ?: return true
        return runCatching {
            val uri = Uri.parse(uriStr)
            if (uri.scheme == "file") {
                val f = uri.path?.let(::File) ?: return@runCatching true
                if (f.exists()) f.delete() else true
            } else {
                val deleted = appContext.contentResolver.delete(uri, null, null)
                deleted >= 0
            }
        }.getOrDefault(false)
    }

    fun validateFileExists(record: DownloadRecord): Boolean {
        if (record.format.isAdaptive) return true // Adaptive downloads are validated against Media3 cache by manager
        val uriStr = record.localUri ?: return false
        return runCatching {
            val uri = Uri.parse(uriStr)
            if (uri.scheme == "file") {
                val f = uri.path?.let(::File) ?: return@runCatching false
                f.exists() && f.length() > 0L
            } else {
                appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                    fd.length > 0L || fd.parcelFileDescriptor.statSize > 0L
                } ?: false
            }
        }.getOrDefault(false)
    }

    private fun createMediaStoreEntry(
        collection: Uri,
        relDir: String,
        fileName: String,
        mimeType: String
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        return runCatching {
            appContext.contentResolver.insert(collection, values)
        }.getOrNull()
    }

    private fun createSafDocument(
        treeUri: Uri,
        subDirName: String,
        fileName: String,
        mimeType: String
    ): Uri? = runCatching {
        val resolver = appContext.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val existingSubDir = findChildDocument(rootDocUri, subDirName, treeUri)
        val subDirUri = existingSubDir ?: DocumentsContract.createDocument(
            resolver,
            rootDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            subDirName
        ) ?: return@runCatching null
        DocumentsContract.createDocument(resolver, subDirUri, mimeType, fileName)
    }.getOrNull()

    private fun findChildDocument(parentUri: Uri, displayName: String, treeUri: Uri): Uri? = runCatching {
        val parentDocId = DocumentsContract.getDocumentId(parentUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        appContext.contentResolver.query(
            childrenUri,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val name = cursor.getString(1)
                if (name.equals(displayName, ignoreCase = true)) {
                    return@runCatching DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                }
            }
        }
        null
    }.getOrNull()
}
