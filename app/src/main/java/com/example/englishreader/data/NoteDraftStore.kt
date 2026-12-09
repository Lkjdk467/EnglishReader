package com.example.englishreader.data

import android.content.Context

/** “TXT 书写”的自动保存草稿。 */
class NoteDraftStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("note_draft", Context.MODE_PRIVATE)

    fun load(): String = prefs.getString(KEY_TEXT, "").orEmpty()

    fun save(text: String) {
        prefs.edit().putString(KEY_TEXT, text).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_TEXT).apply()
    }

    private companion object {
        const val KEY_TEXT = "text"
    }
}
