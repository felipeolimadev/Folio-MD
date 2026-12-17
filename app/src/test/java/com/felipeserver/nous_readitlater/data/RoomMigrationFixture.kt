package com.felipeserver.nous_readitlater.data

import android.database.sqlite.SQLiteDatabase

/**
 * Room migration tests start from the current schema, then lower user_version.
 * Strip columns and v14 catalog tables/index introduced after the requested
 * historical schema instead of asking production migrations to tolerate duplicates.
 */
internal fun SQLiteDatabase.stripPostV11ArticleColumns() {
    dropColumnIfPresent("articles", "isFavorite")
    dropColumnIfPresent("articles", "contentRevision")
    dropColumnIfPresent("processing_results", "mutationRevision")
    dropTableIfPresent("article_tags")
    dropTableIfPresent("article_collections")
    dropTableIfPresent("folio_tags")
    dropTableIfPresent("folio_collections")
    dropIndexIfPresent("index_sync_field_state_accountId_field_articleId")
}

private fun SQLiteDatabase.dropTableIfPresent(table: String) {
    execSQL("DROP TABLE IF EXISTS $table")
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

private fun SQLiteDatabase.dropIndexIfPresent(index: String) {
    execSQL("DROP INDEX IF EXISTS $index")
}
