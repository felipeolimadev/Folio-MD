package com.felipeserver.nous_readitlater.data

import android.database.sqlite.SQLiteDatabase

/**
 * Room migration tests start from the current schema, then lower user_version.
 * Strip post-v11 article/annotation columns, v14 catalog tables and the v15 derived FTS
 * projection before lowering user_version; production migrations stay strict.
 */
internal fun SQLiteDatabase.stripPostV11ArticleColumns() {
    dropColumnIfPresent("articles", "isFavorite")
    dropColumnIfPresent("articles", "contentRevision")
    dropColumnIfPresent("processing_results", "mutationRevision")
    dropColumnIfPresent("reader_annotations", "highlightColor")
    dropTableIfPresent("article_tags")
    dropTableIfPresent("article_collections")
    dropTableIfPresent("folio_tags")
    dropTableIfPresent("folio_collections")
    dropIndexIfPresent("index_sync_field_state_accountId_field_articleId")
    dropTriggerIfPresent("library_search_articles_ai")
    dropTriggerIfPresent("library_search_articles_au")
    dropTriggerIfPresent("library_search_articles_ad")
    dropTriggerIfPresent("library_search_annotations_ai")
    dropTriggerIfPresent("library_search_annotations_au")
    dropTriggerIfPresent("library_search_annotations_ad")
    dropTableIfPresent("library_search_fts")
    dropTableIfPresent("library_search_meta")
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

private fun SQLiteDatabase.dropTriggerIfPresent(trigger: String) {
    execSQL("DROP TRIGGER IF EXISTS $trigger")
}
