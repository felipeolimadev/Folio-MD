package com.felipeserver.nous_readitlater.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConflictPolicyTest {
    @Test
    fun fieldsResolveIndependentlyAndUseOperationIdForRevisionTies() {
        val current = mapOf(
            "title" to SyncFieldStamp(12, "op-b", "new title"),
            "readProgress" to SyncFieldStamp(7, "op-z", "0.4"),
        )

        assertFalse(syncFieldWins("title", SyncFieldStamp(11, "op-z", "stale"), current))
        assertTrue(syncFieldWins("title", SyncFieldStamp(12, "op-c", "tie winner"), current))
        assertFalse(syncFieldWins("title", SyncFieldStamp(12, "op-a", "tie loser"), current))
        assertTrue(syncFieldWins("readProgress", SyncFieldStamp(8, "op-a", "0.8"), current))
    }

    @Test
    fun favoriteUsesItsOwnLastWriterWinsStampAndCanBeUnset() {
        val current = mapOf("isFavorite" to SyncFieldStamp(8, "op-z", "true"))

        assertTrue(syncFieldWins("isFavorite", SyncFieldStamp(9, "op-a", "false"), current))
        assertFalse(syncFieldWins("isFavorite", SyncFieldStamp(7, "op-z", "false"), current))
        assertFalse(syncFieldWins("isFavorite", SyncFieldStamp(8, "op-a", "false"), current))
    }

    @Test
    fun tombstoneWinsAgainstOfflineHighRevisionAndBlocksEveryLaterField() {
        val current = mapOf(
            "title" to SyncFieldStamp(500, "offline", "old"),
            "deleted" to SyncFieldStamp(900, "old-restore", "false"),
        )
        assertTrue(syncFieldWins("deleted", SyncFieldStamp(2, "delete", "true"), current))

        val tombstoned = current + ("deleted" to SyncFieldStamp(2, "delete", "true"))
        assertFalse(syncFieldWins("title", SyncFieldStamp(900, "later", "resurrect"), tombstoned))
        assertFalse(syncFieldWins("readProgress", SyncFieldStamp(901, "progress", "0.9"), tombstoned))
        assertTrue(syncFieldWins("deleted", SyncFieldStamp(2, "delete", "true"), tombstoned))
        assertFalse(syncFieldWins("deleted", SyncFieldStamp(902, "undelete", "false"), tombstoned))
    }
}
