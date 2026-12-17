package com.felipeserver.nous_readitlater.data

import android.database.sqlite.SQLiteDatabase

/**
 * Room migration tests start from the current schema, then lower user_version.
 * Strip columns introduced after v11 so the fixture matches the historical
 * schema instead of asking production migrations to tolerate duplicate columns.
 */
internal fun SQLiteDatabase.stripPostV11ArticleColumns() {
    dropColumnIfPresent("articles", "isFavorite")
    dropColumnIfPresent("articles", "contentRevision")
    dropColumnIfPresent("processing_results", "mutationRevision")
}

private fun SQLiteDatabase.dropColumnIfPresent(table: String, column: String) {
    val exists = rawQuery("PRAGMA table_info($table)", null).use { cursor ->
        val nameIndex = cursor.getColumnIndexOrThrow("name")
        var found = false
        while (cursor.moveToNext()) {
            if (cursor.getString(nameIndex) == column) found = true
        }
        found
    }
    if (exists) execSQL("ALTER TABLE $table DROP COLUMN $column")
}
