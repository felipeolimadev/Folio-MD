package com.felipeserver.nous_readitlater

/**
 * Multiple selections are ORed within each label family; collection, tag, status and
 * text-search constraints are ANDed by LibraryScreen.
 */
internal fun matchesOrganizationFilters(
    articleId: String,
    selectedCollectionIds: Set<String>,
    selectedTagIds: Set<String>,
    collectionArticleIds: Map<String, Set<String>>,
    tagArticleIds: Map<String, Set<String>>,
): Boolean {
    val matchesCollection = selectedCollectionIds.isEmpty() ||
        selectedCollectionIds.any { collectionArticleIds[it]?.contains(articleId) == true }
    val matchesTag = selectedTagIds.isEmpty() ||
        selectedTagIds.any { tagArticleIds[it]?.contains(articleId) == true }
    return matchesCollection && matchesTag
}
