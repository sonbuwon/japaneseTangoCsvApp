package com.example.csvtango.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 문장 세트 목록과 세트마다 마지막으로 보던 위치를 기기에 저장한다. */
class SentenceStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<SentenceSet> {
        val raw = prefs.getString(KEY_SETS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                SentenceSet(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    createdAt = item.optLong("createdAt"),
                    sentences = SentenceJson.sentences(item.optJSONArray("sentences") ?: JSONArray()),
                )
            }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun save(sets: List<SentenceSet>) {
        val array = JSONArray()
        sets.forEach { set ->
            array.put(
                JSONObject().apply {
                    put("id", set.id)
                    put("name", set.name)
                    put("createdAt", set.createdAt)
                    put("sentences", SentenceJson.toJson(set.sentences))
                },
            )
        }
        prefs.edit { putString(KEY_SETS, array.toString()) }
    }

    /** 세트에서 마지막으로 보던 문장의 위치(0부터). 본 적이 없으면 0. */
    fun loadPosition(setId: String): Int = prefs.getInt(KEY_POSITION + setId, 0)

    fun savePosition(setId: String, index: Int) {
        prefs.edit { putInt(KEY_POSITION + setId, index) }
    }

    fun clearPosition(setId: String) {
        prefs.edit { remove(KEY_POSITION + setId) }
    }

    private companion object {
        const val PREFS = "jp-sentences-v1"
        const val KEY_SETS = "sets"
        const val KEY_POSITION = "position:"
    }
}
