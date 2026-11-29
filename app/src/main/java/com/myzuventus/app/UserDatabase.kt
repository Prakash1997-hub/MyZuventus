package com.myzuventus.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

data class Doctor(
    val uid: String,
    val name: String,
    val specialty: String,
    val frequency: String,
    val town: String,
    val focusBrands: String,
    val prescribingBrands: String
)

class UserDatabase(private val context: Context) :
    SQLiteOpenHelper(context, "my_zuventus.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE doctors (
                uid TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                specialty TEXT NOT NULL,
                frequency TEXT NOT NULL,
                town TEXT NOT NULL,
                focus_brands TEXT NOT NULL DEFAULT '',
                prescribing_brands TEXT NOT NULL DEFAULT ''
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE users (
                phone TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL DEFAULT '',
                photo_uri TEXT
            )
        """.trimIndent())
        importWorkbookData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS doctors (
                    uid TEXT PRIMARY KEY NOT NULL,
                    name TEXT NOT NULL,
                    specialty TEXT NOT NULL,
                    frequency TEXT NOT NULL,
                    town TEXT NOT NULL,
                    focus_brands TEXT NOT NULL DEFAULT '',
                    prescribing_brands TEXT NOT NULL DEFAULT ''
                )
            """.trimIndent())
            importWorkbookData(db)
        }
    }

    private fun importWorkbookData(db: SQLiteDatabase) {
        if (db.rawQuery("SELECT COUNT(*) FROM doctors", null).use { it.moveToFirst(); it.getInt(0) } > 0) return
        val json = context.assets.open("doctors.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        db.beginTransaction()
        try {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val values = ContentValues().apply {
                    put("uid", item.getString("uid"))
                    put("name", item.getString("name"))
                    put("specialty", item.getString("specialty"))
                    put("frequency", item.getString("frequency"))
                    put("town", item.getString("town"))
                    put("focus_brands", item.optString("focusBrands", ""))
                    put("prescribing_brands", item.optString("prescribingBrands", ""))
                }
                db.insertOrThrow("doctors", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun allDoctors(): List<Doctor> {
        val result = mutableListOf<Doctor>()
        readableDatabase.rawQuery(
            "SELECT uid,name,specialty,frequency,town,focus_brands,prescribing_brands FROM doctors ORDER BY name COLLATE NOCASE",
            null
        ).use { c ->
            while (c.moveToNext()) result += Doctor(
                c.getString(0), c.getString(1), c.getString(2), c.getString(3),
                c.getString(4), c.getString(5), c.getString(6)
            )
        }
        return result
    }

    fun saveBrands(uid: String, focus: String, prescribing: String) {
        val values = ContentValues().apply {
            put("focus_brands", focus)
            put("prescribing_brands", prescribing)
        }
        writableDatabase.update("doctors", values, "uid = ?", arrayOf(uid))
    }

    fun doctorCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM doctors", null).use {
            it.moveToFirst(); it.getInt(0)
        }
}
