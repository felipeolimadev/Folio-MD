package com.felipeserver.nous_readitlater.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CollectionRepositoryTest {
    @get:Rule val temporary = TemporaryFolder()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun article(id: String) = ArticleEntity(
        id, "https://example.com/$id", "Article $id", null, null,
        "link", null, "# Body", null, 1L,
    )

    private fun repository(db: ArticleDatabase, id: String) = ArticleRepository(
        context, db.articleDao(), emptyList(), database = db,
        syncPreferences = context.getSharedPreferences("collections-$id", Context.MODE_PRIVATE),
    )

    @Test fun collectionsAndTagsNormalizeNamesAndSupportManyToManyMemberships() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val repo = repository(db, "many-to-many")
        val first = UUID.randomUUID().toString()
        val second = UUID.randomUUID().toString()
        try {
            db.articleDao().upsertArticle(article(first))
            db.articleDao().upsertArticle(article(second))

            val collection = repo.createCollection("  Reading   Later  ")
            assertEquals(collection, repo.createCollection("reading later"))
            val tag = repo.createTag("  Research  ")
            assertEquals(tag, repo.createTag("research"))

            repo.setArticleCollection(first, collection, true)
            repo.setArticleCollection(second, collection, true)
            repo.setArticleTag(first, tag, true)
            repo.setArticleTag(second, tag, true)

            assertEquals("Reading Later", repo.observeCollections().first().single().name)
            assertEquals("Research", repo.observeTags().first().single().name)
            assertEquals(listOf(collection), repo.observeArticleCollections(first).first().map { it.id })
            assertEquals(listOf(collection), repo.observeArticleCollections(second).first().map { it.id })
            assertEquals(2, db.organizationDao().collectionRelationsForCollection(collection).count { !it.deleted })
            assertEquals(2, db.organizationDao().tagRelationsForTag(tag).count { !it.deleted })
            assertEquals(setOf(first, second), repo.observeCollectionArticles(collection).first().map { it.id }.toSet())
            assertEquals(setOf(first, second), repo.observeTagArticles(tag).first().map { it.id }.toSet())

            repo.setArticleCollection(first, collection, false)
            assertTrue(repo.observeArticleCollections(first).first().isEmpty())
            assertEquals(listOf(collection), repo.observeArticleCollections(second).first().map { it.id })
            assertEquals(listOf(second), repo.observeCollectionArticles(collection).first().map { it.id })

            repo.renameCollection(collection, "Deep Reading")
            assertEquals("Deep Reading", repo.observeCollections().first().single().name)
            repo.renameTag(tag, "Research Notes")
            assertEquals("Research Notes", repo.observeTags().first().single().name)
            repo.deleteTag(tag)
            assertTrue(repo.observeTags().first().isEmpty())
            assertTrue(repo.observeTagArticles(tag).first().isEmpty())
            assertTrue(db.organizationDao().getTag(tag)?.deleted == true)
        } finally {
            db.close()
        }
    }

    @Test fun beginSyncSnapshotsOfflineCatalogAndMembershipTombstonesPerAccount() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val repo = repository(db, "offline-snapshot")
        val id = UUID.randomUUID().toString()
        try {
            db.articleDao().upsertArticle(article(id))
            val collection = repo.createCollection("Offline")
            val deletedCollection = repo.createCollection("To Delete")
            val tag = repo.createTag("Later")
            repo.setArticleCollection(id, collection, true)
            repo.setArticleCollection(id, collection, false)
            repo.setArticleCollection(id, deletedCollection, true)
            repo.deleteCollection(deletedCollection)
            repo.setArticleTag(id, tag, true)

            repo.beginSync("account-a")
            val a = repo.readPendingSync("account-a")
            assertTrue(a.any { it.articleId == collectionRecordId(collection) && it.fields[COLLECTION_RECORD_FIELD] != null })
            assertTrue(a.any { it.articleId == collectionRecordId(deletedCollection) && it.fields["deleted"] == "true" })
            assertTrue(a.any { it.articleId == tagRecordId(tag) && it.fields[TAG_RECORD_FIELD] != null })
            assertEquals(null, a.single { it.articleId == id && COLLECTION_MEMBERSHIP_PREFIX + collection in it.fields }
                .fields[COLLECTION_MEMBERSHIP_PREFIX + collection])
            assertEquals(null, a.single { it.articleId == id && COLLECTION_MEMBERSHIP_PREFIX + deletedCollection in it.fields }
                .fields[COLLECTION_MEMBERSHIP_PREFIX + deletedCollection])
            assertEquals("true", a.single { it.articleId == id && TAG_MEMBERSHIP_PREFIX + tag in it.fields }
                .fields[TAG_MEMBERSHIP_PREFIX + tag])

            repo.acknowledgeSync("account-a", a.map { it.operationId })
            repo.disconnectSync("account-a")
            repo.beginSync("account-b")
            val b = repo.readPendingSync("account-b")
            assertTrue(b.any { it.articleId == collectionRecordId(collection) })
            assertTrue(b.any { it.articleId == tagRecordId(tag) })
            assertTrue(b.any { it.articleId == id && COLLECTION_MEMBERSHIP_PREFIX + collection in it.fields })
            assertTrue(b.any { it.articleId == id && TAG_MEMBERSHIP_PREFIX + tag in it.fields })
            assertTrue(repo.readPendingSync("account-a").isEmpty())
        } finally {
            db.close()
        }
    }

    @Test fun catalogAndManyToManyRelationsPersistAcrossDatabaseReopen() = runBlocking {
        val file = temporary.newFile("catalog-restart.db")
        val id = UUID.randomUUID().toString()
        val collection: String
        val tag: String
        val first = Room.databaseBuilder(context, ArticleDatabase::class.java, file.absolutePath).build()
        try {
            val repo = repository(first, "catalog-restart")
            first.articleDao().upsertArticle(article(id))
            collection = repo.createCollection("Saved Collection")
            tag = repo.createTag("Saved Tag")
            repo.setArticleCollection(id, collection, true)
            repo.setArticleTag(id, tag, true)
        } finally {
            first.close()
        }

        val reopened = Room.databaseBuilder(context, ArticleDatabase::class.java, file.absolutePath).build()
        try {
            val repo = repository(reopened, "catalog-restart-reopened")
            assertEquals("Saved Collection", repo.observeCollections().first().single().name)
            assertEquals("Saved Tag", repo.observeTags().first().single().name)
            assertEquals(listOf(collection), repo.observeArticleCollections(id).first().map { it.id })
            assertEquals(listOf(tag), repo.observeArticleTags(id).first().map { it.id })
        } finally {
            reopened.close()
        }
    }

    @Test fun malformedCatalogAndMembershipFieldsDoNotPoisonLaterValidOperations() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val repo = repository(db, "catalog-invalid-remote")
        val articleId = UUID.randomUUID().toString()
        val collectionId = UUID.randomUUID().toString()
        val account = "catalog-validation"
        try {
            db.articleDao().upsertArticle(article(articleId))
            repo.beginSync(account)

            val clockBeforeInvalid = db.syncDao().clock(account)
            repo.applyRemoteSync(account, listOf(SyncChange(
                collectionRecordId(collectionId), "invalid-record", 50L,
                mapOf(COLLECTION_RECORD_FIELD to "{invalid-json"),
            )))
            assertNull(db.organizationDao().getCollection(collectionId))
            assertTrue(db.syncDao().states(account, collectionRecordId(collectionId)).isEmpty())
            assertEquals(clockBeforeInvalid, db.syncDao().clock(account))

            val validRecord = FolioCollectionEntity(collectionId, "Recovered", "recovered", 1L).syncValue()
            repo.applyRemoteSync(account, listOf(SyncChange(
                collectionRecordId(collectionId), "valid-record", 1L,
                mapOf(COLLECTION_RECORD_FIELD to validRecord),
            )))
            assertEquals("Recovered", repo.observeCollections().first().single().name)

            val membershipField = COLLECTION_MEMBERSHIP_PREFIX + collectionId
            val clockBeforeInvalidMembership = db.syncDao().clock(account)
            repo.applyRemoteSync(account, listOf(SyncChange(
                articleId, "invalid-membership", 60L, mapOf(membershipField to "false"),
            )))
            assertTrue(db.syncDao().states(account, articleId).none { it.field == membershipField })
            assertEquals(clockBeforeInvalidMembership, db.syncDao().clock(account))

            repo.applyRemoteSync(account, listOf(SyncChange(
                articleId, "valid-membership", 2L, mapOf(membershipField to "true"),
            )))
            assertEquals(listOf(collectionId), repo.observeArticleCollections(articleId).first().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test fun deletingCollectionPagesThroughLargeMembershipSets() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val repo = repository(db, "catalog-large-delete")
        val collectionIds = (0 until 132).map { UUID.randomUUID().toString() }
        try {
            collectionIds.forEach { id -> db.articleDao().upsertArticle(article(id)) }
            val collection = repo.createCollection("Large set")
            collectionIds.forEach { id -> repo.setArticleCollection(id, collection, true) }

            repo.deleteCollection(collection)

            val relations = db.organizationDao().collectionRelationsForCollection(collection)
            assertEquals(132, relations.size)
            assertTrue(relations.all { it.deleted })
            assertTrue(repo.observeCollections().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test fun deletedCatalogItemsKeepLocalTombstonesAndCannotBeAssignedAgain() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ArticleDatabase::class.java).build()
        val repo = repository(db, "catalog-tombstones")
        val id = UUID.randomUUID().toString()
        try {
            db.articleDao().upsertArticle(article(id))
            val collection = repo.createCollection("Archive")
            repo.setArticleCollection(id, collection, true)
            repo.deleteCollection(collection)

            assertTrue(repo.observeCollections().first().isEmpty())
            assertTrue(db.organizationDao().getCollection(collection)?.deleted == true)
            assertTrue(db.organizationDao().getArticleCollection(id, collection)?.deleted == true)
            val rejected = try {
                repo.setArticleCollection(id, collection, true)
                false
            } catch (_: IllegalArgumentException) {
                true
            }
            assertTrue(rejected)
        } finally {
            db.close()
        }
    }
}
