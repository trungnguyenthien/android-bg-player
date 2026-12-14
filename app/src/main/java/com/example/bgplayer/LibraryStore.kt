package com.example.bgplayer

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject

data class AddedVideoEntry(
    val uriString: String,
    val title: String,
    val lastModified: Long = 0L
)

data class AddedFolderEntry(
    val treeUriString: String,
    val name: String
)

class LibraryStore(context: Context) {

    private val prefs = context.getSharedPreferences("bg_player_library", Context.MODE_PRIVATE)

    fun getVideos(): List<AddedVideoEntry> {
        val raw = prefs.getString(KEY_VIDEOS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(AddedVideoEntry(obj.getString("uri"), obj.getString("title")))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addVideo(uriString: String, title: String) {
        val current = getVideos().toMutableList()
        if (current.none { it.uriString == uriString }) {
            current.add(0, AddedVideoEntry(uriString, title))
            saveVideos(current)
        }
    }

    fun removeVideo(uriString: String) {
        saveVideos(getVideos().filterNot { it.uriString == uriString })
    }

    fun renameVideo(oldUriString: String, newUriString: String, newTitle: String) {
        val updated = getVideos().map {
            if (it.uriString == oldUriString) AddedVideoEntry(newUriString, newTitle) else it
        }
        saveVideos(updated)
    }

    fun getFolders(): List<AddedFolderEntry> {
        val raw = prefs.getString(KEY_FOLDERS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(AddedFolderEntry(obj.getString("uri"), obj.getString("name")))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addFolder(treeUriString: String, name: String) {
        val current = getFolders().toMutableList()
        if (current.none { it.treeUriString == treeUriString }) {
            current.add(0, AddedFolderEntry(treeUriString, name))
            saveFolders(current)
        }
    }

    fun removeFolder(treeUriString: String) {
        saveFolders(getFolders().filterNot { it.treeUriString == treeUriString })
    }

    private fun saveVideos(list: List<AddedVideoEntry>) {
        val array = JSONArray()
        list.forEach {
            array.put(JSONObject().apply {
                put("uri", it.uriString)
                put("title", it.title)
            })
        }
        prefs.edit().putString(KEY_VIDEOS, array.toString()).apply()
    }

    private fun saveFolders(list: List<AddedFolderEntry>) {
        val array = JSONArray()
        list.forEach {
            array.put(JSONObject().apply {
                put("uri", it.treeUriString)
                put("name", it.name)
            })
        }
        prefs.edit().putString(KEY_FOLDERS, array.toString()).apply()
    }

    companion object {
        private const val KEY_VIDEOS = "added_videos"
        private const val KEY_FOLDERS = "added_folders"

        fun queryVideosInFolder(context: Context, treeUri: Uri): List<AddedVideoEntry> {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            val results = mutableListOf<AddedVideoEntry>()
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    while (cursor.moveToNext()) {
                        val mime = cursor.getString(mimeCol) ?: ""
                        if (mime.startsWith("video/")) {
                            val childId = cursor.getString(idCol)
                            val name = cursor.getString(nameCol) ?: "Video"
                            val lastMod = if (modCol >= 0) cursor.getLong(modCol) else 0L
                            val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            results.add(AddedVideoEntry(childUri.toString(), name, lastMod))
                        }
                    }
                }
            }
            return results.sortedByDescending { it.lastModified }
        }
    }
}
