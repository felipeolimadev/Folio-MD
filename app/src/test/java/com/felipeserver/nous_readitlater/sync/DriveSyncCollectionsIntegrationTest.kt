package com.felipeserver.nous_readitlater.sync

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.felipeserver.nous_readitlater.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DriveSyncCollectionsIntegrationTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val account = "collections-shared-account"

    private class MemoryDrive : DriveSyncTransport {
        val objects = linkedMapOf<String, Pair<String, ByteArray>>()
        private var reserved = 0
        override suspend fun generateId() = "object-" + (++reserved)
        override suspend fun create(id: String, name: String, mime: String, bytes: ByteArray) {
            if (id in objects) throw DriveApiException(409, "exists")
            objects[id] = name to bytes.copyOf()
        }
        override suspend fun get(id: String): ByteArray = requireNotNull(objects[id]).second.copyOf()
        override suspend fun startCursor() = objects.size.toString()
        override suspend fun listFiles(page: String?) =
            DriveFilePage(objects.map { (id, item) -> DriveFileRef(id, item.first) }, null)
        override suspend fun findFile(name: String): DriveFileRef? =
            objects.entries.firstOrNull { it.value.first == name }?.let { DriveFileRef(it.key, name) }
        override suspend fun changes(cursor: String) = DriveChangePage(
            objects.entries.drop(cursor.toInt()).map { DriveChangeRef(it.key, it.value.first, false) },
            null, objects.size.toString(),
        )
    }

    private fun article(id: String) = ArticleEntity(
        id, "https://example.com/$id", "Article $id", null, null,
        "link", null, "# Body", null, 1L,
    )

    private data class Device(
        val db: ArticleDatabase,
        val repository: ArticleRepository,
        val engine: DriveSyncEngine,
    )

    private fun device(id: String, drive: MemoryDrive): Device {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val directory = temporary.newFolder(id)
        fun prefs(name: String) = context.getSharedPreferences("$id-$name", Context.MODE_PRIVATE)
        val media = SyncMediaStore(context, directory)
        val repository = ArticleRepository(
            context, db.articleDao(), emptyList(), database = db,
            syncPreferences = prefs("binding"), syncMediaStore = media,
        )
        val engine = DriveSyncEngine(
            context, account, drive, repository = repository, media = media,
            state = prefs("engine"), root = File(directory, "drive"),
        )
        return Device(db, repository, engine)
    }

    @Test fun collectionsAndTagsConvergeAcrossIndependentLibraries() = runBlocking {
        val drive = MemoryDrive()
        val a = device("catalog-a", drive)
        val b = device("catalog-b", drive)
        val first = UUID.randomUUID().toString()
        val second = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(first))
            a.db.articleDao().upsertArticle(article(second))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()

            val collection = a.repository.createCollection("Research")
            val tag = a.repository.createTag("Ideas")
            a.repository.setArticleCollection(first, collection, true)
            a.repository.setArticleCollection(second, collection, true)
            a.repository.setArticleTag(first, tag, true)
            a.repository.setArticleTag(second, tag, true)
            a.engine.sync()
            b.engine.sync()

            assertEquals("Research", b.repository.observeCollections().first().single().name)
            assertEquals("Ideas", b.repository.observeTags().first().single().name)
            assertEquals(listOf(collection), b.repository.observeArticleCollections(first).first().map { it.id })
            assertEquals(listOf(collection), b.repository.observeArticleCollections(second).first().map { it.id })
            assertEquals(listOf(tag), b.repository.observeArticleTags(first).first().map { it.id })
            assertEquals(listOf(tag), b.repository.observeArticleTags(second).first().map { it.id })
            assertNull(b.db.articleDao().getArticle(collectionRecordId(collection)))
            assertNull(b.db.articleDao().getArticle(tagRecordId(tag)))

            a.repository.renameCollection(collection, "Research Library")
            a.repository.renameTag(tag, "Ideas and Notes")
            a.engine.sync()
            b.engine.sync()
            assertEquals("Research Library", b.repository.observeCollections().first().single().name)
            assertEquals("Ideas and Notes", b.repository.observeTags().first().single().name)

            a.repository.deleteTag(tag)
            a.engine.sync()
            b.engine.sync()
            assertTrue(b.repository.observeTags().first().isEmpty())
            assertTrue(b.db.organizationDao().getTag(tag)?.deleted == true)
        } finally {
            a.db.close()
            b.db.close()
        }
    }

    @Test fun membershipArrivingBeforeCatalogMetadataIsHydratedWhenCatalogArrives() = runBlocking {
        val drive = MemoryDrive()
        val a = device("catalog-order-a", drive)
        val b = device("catalog-order-b", drive)
        val id = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(id))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()

            val collection = a.repository.createCollection("Out of order")
            a.repository.setArticleCollection(id, collection, true)
            val pending = a.repository.readPendingSync(account)
            val reordered = pending.sortedBy { if (it.articleId == id) 0 else 1 }
            assertEquals(id, reordered.first().articleId)
            b.repository.applyRemoteSync(account, reordered)

            assertEquals(listOf(collection), b.repository.observeArticleCollections(id).first().map { it.id })
            assertNull(b.db.articleDao().getArticle(collectionRecordId(collection)))
        } finally {
            a.db.close()
            b.db.close()
        }
    }

    @Test fun concurrentIndependentMembershipsMergeAndCatalogTombstoneBlocksLateMembership() = runBlocking {
        val drive = MemoryDrive()
        val a = device("catalog-concurrent-a", drive)
        val b = device("catalog-concurrent-b", drive)
        val first = UUID.randomUUID().toString()
        val second = UUID.randomUUID().toString()
        try {
            a.db.articleDao().upsertArticle(article(first))
            a.db.articleDao().upsertArticle(article(second))
            a.repository.beginSync(account)
            b.repository.beginSync(account)
            a.engine.sync()
            b.engine.sync()

            val collection = a.repository.createCollection("Shared")
            a.repository.setArticleCollection(first, collection, true)
            a.engine.sync()
            b.engine.sync()

            a.repository.setArticleCollection(first, collection, false)
            a.repository.setArticleCollection(first, collection, true)
            b.repository.setArticleCollection(second, collection, true)
            a.engine.sync()
            b.engine.sync()
            a.engine.sync()
            b.engine.sync()
            assertEquals(listOf(collection), a.repository.observeArticleCollections(first).first().map { it.id })
            assertEquals(listOf(collection), a.repository.observeArticleCollections(second).first().map { it.id })
            assertEquals(listOf(collection), b.repository.observeArticleCollections(first).first().map { it.id })
            assertEquals(listOf(collection), b.repository.observeArticleCollections(second).first().map { it.id })

            // B has an unuploaded membership edit when A deletes the collection.
            b.repository.setArticleCollection(second, collection, false)
            b.repository.setArticleCollection(second, collection, true)
            a.repository.deleteCollection(collection)
            val deletion = a.repository.readPendingSync(account).single { it.articleId == collectionRecordId(collection) }
            b.repository.applyRemoteSync(account, listOf(deletion))
            assertTrue(b.db.organizationDao().getCollection(collection)?.deleted == true)

            b.engine.sync()
            a.engine.sync()
            assertTrue(a.repository.observeCollections().first().isEmpty())
            assertTrue(b.repository.observeCollections().first().isEmpty())
            assertTrue(a.repository.observeArticleCollections(first).first().isEmpty())
            assertTrue(a.repository.observeArticleCollections(second).first().isEmpty())
            assertTrue(b.repository.observeArticleCollections(first).first().isEmpty())
            assertTrue(b.repository.observeArticleCollections(second).first().isEmpty())
        } finally {
            a.db.close()
            b.db.close()
        }
    }
}
