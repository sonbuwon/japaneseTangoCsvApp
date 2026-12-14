package com.example.csvtango.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 주제·폴더 목록을 기기에 저장한다. (웹 버전의 localStorage 자리) */
class TopicStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<Topic> {
        val raw = prefs.getString(KEY_TOPICS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            migrateSingleWords((0 until array.length()).mapNotNull { array.optJSONObject(it)?.toTopic() })
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun save(topics: List<Topic>) {
        val array = JSONArray()
        topics.forEach { array.put(it.toJson()) }
        prefs.edit { putString(KEY_TOPICS, array.toString()) }
    }

    fun loadFolders(): List<Folder> {
        val raw = prefs.getString(KEY_FOLDERS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { array.optJSONObject(it)?.toFolder() }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun saveFolders(folders: List<Folder>) {
        val array = JSONArray()
        folders.forEach { array.put(it.toJson()) }
        prefs.edit { putString(KEY_FOLDERS, array.toString()) }
    }

    /** 암기 화면에서 마지막으로 연 주제의 id. 없으면 null. */
    fun loadRecentTopicId(): String? = prefs.getString(KEY_RECENT_TOPIC, null)

    fun saveRecentTopicId(id: String?) {
        prefs.edit { if (id == null) remove(KEY_RECENT_TOPIC) else putString(KEY_RECENT_TOPIC, id) }
    }

    /**
     * 암기 목록([key]: 주제 id·북마크 등)에서 마지막으로 보던 카드. 원본 주제 id 와 그 안의 순서로 가리킨다.
     * 본 적이 없으면 null.
     */
    fun loadPosition(key: String): Pair<String, Int>? {
        val raw = prefs.getString(KEY_POSITION + key, null) ?: return null
        val index = raw.substringBefore('|').toIntOrNull() ?: return null
        return raw.substringAfter('|', "") to index
    }

    fun savePosition(key: String, topicId: String, index: Int) {
        prefs.edit { putString(KEY_POSITION + key, "$index|$topicId") }
    }

    fun clearPosition(key: String) {
        prefs.edit { remove(KEY_POSITION + key) }
    }

    private fun Folder.toJson()= JSONObject().apply {
        put("id", id)
        put("name", name)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toFolder() = Folder(
        id = optString("id"),
        name = optString("name"),
        createdAt = optLong("createdAt"),
    )

    private fun Topic.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("createdAt", createdAt)
        if (folderId != null) put("folderId", folderId)
        if (emoji != null) put("emoji", emoji)
        if (color != null) put("color", color)
        if (singleWord) put("singleWord", true)
        put("cards", JSONArray().apply { cards.forEach { put(it.toJson()) } })
    }

    private fun Card.toJson() = JSONObject().apply {
        put("jp", jp)
        put("kana", kana)
        put("ko", ko)
        put("exJp", exJp)
        put("exKana", exKana)
        put("exKo", exKo)
        put("bookmarked", bookmarked)
    }

    private fun JSONObject.toTopic(): Topic {
        val cardsJson = optJSONArray("cards") ?: JSONArray()
        return Topic(
            id = optString("id"),
            title = optString("title"),
            createdAt = optLong("createdAt"),
            folderId = optString("folderId").ifEmpty { null },
            emoji = optString("emoji").ifEmpty { null },
            color = if (has("color")) optLong("color") else null,
            singleWord = optBoolean("singleWord"),
            cards = (0 until cardsJson.length()).mapNotNull { cardsJson.optJSONObject(it)?.toCard() },
        )
    }

    private fun JSONObject.toCard() = Card(
        jp = optString("jp"),
        kana = optString("kana"),
        ko = optString("ko"),
        exJp = optString("exJp"),
        exKana = optString("exKana"),
        exKo = optString("exKo"),
        bookmarked = optBoolean("bookmarked"),
    )

    private companion object {
        const val PREFS = "jp-flashcards-v1"
        const val KEY_TOPICS = "topics"
        const val KEY_FOLDERS = "folders"
        const val KEY_RECENT_TOPIC = "recentTopicId"
        const val KEY_POSITION = "position:"
    }
}
