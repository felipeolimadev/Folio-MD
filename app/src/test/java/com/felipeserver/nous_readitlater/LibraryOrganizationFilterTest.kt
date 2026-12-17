package com.felipeserver.nous_readitlater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryOrganizationFilterTest {
    private val collectionMemberships = mapOf(
        "reading" to setOf("a", "b"),
        "research" to setOf("b", "c"),
    )
    private val tagMemberships = mapOf(
        "work" to setOf("b", "c"),
        "urgent" to setOf("a"),
    )

    @Test fun multipleSelectionsAreOrWithinEachLabelFamily() {
        assertTrue(
            matchesOrganizationFilters(
                articleId = "a",
                selectedCollectionIds = setOf("reading", "research"),
                selectedTagIds = setOf("work", "urgent"),
                collectionArticleIds = collectionMemberships,
                tagArticleIds = tagMemberships,
            ),
        )
        assertTrue(
            matchesOrganizationFilters(
                articleId = "c",
                selectedCollectionIds = setOf("reading", "research"),
                selectedTagIds = setOf("work", "urgent"),
                collectionArticleIds = collectionMemberships,
                tagArticleIds = tagMemberships,
            ),
        )
    }

    @Test fun collectionAndTagGroupsAreCombinedWithAnd() {
        assertFalse(
            matchesOrganizationFilters(
                articleId = "a",
                selectedCollectionIds = setOf("reading"),
                selectedTagIds = setOf("work"),
                collectionArticleIds = collectionMemberships,
                tagArticleIds = tagMemberships,
            ),
        )
        assertTrue(
            matchesOrganizationFilters(
                articleId = "b",
                selectedCollectionIds = setOf("reading"),
                selectedTagIds = setOf("work"),
                collectionArticleIds = collectionMemberships,
                tagArticleIds = tagMemberships,
            ),
        )
    }

    @Test fun emptyLabelSelectionsDoNotRestrictTheLibrary() {
        assertTrue(
            matchesOrganizationFilters(
                articleId = "unlabeled",
                selectedCollectionIds = emptySet(),
                selectedTagIds = emptySet(),
                collectionArticleIds = emptyMap(),
                tagArticleIds = emptyMap(),
            ),
        )
    }

    @Test fun selectingAnUnknownOrDeletedLabelFailsClosed() {
        assertFalse(
            matchesOrganizationFilters(
                articleId = "a",
                selectedCollectionIds = setOf("deleted-collection"),
                selectedTagIds = emptySet(),
                collectionArticleIds = emptyMap(),
                tagArticleIds = emptyMap(),
            ),
        )
    }
}
