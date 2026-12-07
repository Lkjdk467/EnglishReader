package com.example.englishreader.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Locale

data class SavedSentence(
    val english: String,
    val chinese: String?,
)

class VocabularyStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                "word_key TEXT PRIMARY KEY, " +
                "word TEXT NOT NULL, " +
                "phonetic_uk TEXT, " +
                "phonetic_us TEXT, " +
                "phonetic_general TEXT, " +
                "translation TEXT, " +
                "example_en TEXT, " +
                "example_zh TEXT, " +
                "created_at INTEGER NOT NULL)"
        )
        createSentenceTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN example_en TEXT")
            db.execSQL("ALTER TABLE $TABLE ADD COLUMN example_zh TEXT")
        }
        if (oldVersion < 3) createSentenceTable(db)
    }

    private fun createSentenceTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $SENTENCE_TABLE (" +
                "sentence_key TEXT PRIMARY KEY, " +
                "english TEXT NOT NULL, " +
                "chinese TEXT, " +
                "created_at INTEGER NOT NULL)"
        )
    }

    fun save(info: WordInfo) {
        val example = info.examples.firstOrNull()
        val values = ContentValues().apply {
            put("word_key", info.word.lowercase(Locale.US))
            put("word", info.word)
            put("phonetic_uk", info.phoneticUk)
            put("phonetic_us", info.phoneticUs)
            put("phonetic_general", info.phoneticGeneral)
            put("translation", info.translation)
            put("example_en", example?.english)
            put("example_zh", example?.chinese)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun remove(word: String) {
        writableDatabase.delete(TABLE, "word_key = ?", arrayOf(word.lowercase(Locale.US)))
    }

    fun contains(word: String): Boolean =
        readableDatabase.query(
            TABLE,
            arrayOf("word_key"),
            "word_key = ?",
            arrayOf(word.lowercase(Locale.US)),
            null,
            null,
            null,
        ).use { it.moveToFirst() }

    fun all(): List<WordInfo> {
        val words = ArrayList<WordInfo>()
        readableDatabase.query(
            TABLE,
            arrayOf(
                "word",
                "phonetic_uk",
                "phonetic_us",
                "phonetic_general",
                "translation",
                "example_en",
                "example_zh",
            ),
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val exampleEn = cursor.getString(5)
                words.add(
                    WordInfo(
                        word = cursor.getString(0),
                        phoneticUk = cursor.getString(1),
                        phoneticUs = cursor.getString(2),
                        phoneticGeneral = cursor.getString(3),
                        translation = cursor.getString(4),
                        examples = if (exampleEn.isNullOrBlank()) {
                            emptyList()
                        } else {
                            listOf(WordExample(exampleEn, cursor.getString(6)))
                        },
                    )
                )
            }
        }
        return words
    }

    fun saveSentence(english: String, chinese: String?) {
        val values = ContentValues().apply {
            put("sentence_key", english.lowercase(Locale.US))
            put("english", english)
            put("chinese", chinese)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            SENTENCE_TABLE,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    fun removeSentence(english: String) {
        writableDatabase.delete(
            SENTENCE_TABLE,
            "sentence_key = ?",
            arrayOf(english.lowercase(Locale.US)),
        )
    }

    fun sentences(): List<SavedSentence> {
        val sentences = ArrayList<SavedSentence>()
        readableDatabase.query(
            SENTENCE_TABLE,
            arrayOf("english", "chinese"),
            null,
            null,
            null,
            null,
            "created_at DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                sentences.add(SavedSentence(cursor.getString(0), cursor.getString(1)))
            }
        }
        return sentences
    }

    private companion object {
        const val DB_NAME = "vocabulary.db"
        const val DB_VERSION = 3
        const val TABLE = "words"
        const val SENTENCE_TABLE = "sentences"
    }
}
