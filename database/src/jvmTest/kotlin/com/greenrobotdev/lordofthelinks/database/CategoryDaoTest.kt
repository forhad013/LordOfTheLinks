package com.greenrobotdev.lordofthelinks.database

import androidx.room.Room
import com.greenrobotdev.lordofthelinks.database.room.CategoryEntity
import com.greenrobotdev.lordofthelinks.database.room.LinkDatabase
import com.greenrobotdev.lordofthelinks.database.room.MaxDepthExceededException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CategoryDaoTest {

    private lateinit var db: LinkDatabase

    @BeforeTest
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<LinkDatabase>()
            .setDriver(androidx.sqlite.driver.bundled.BundledSQLiteDriver())
            .build()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private suspend fun insert(id: String, parentId: String? = null) =
        db.categoryDao().insertCategory(CategoryEntity(id = id, name = id, parentId = parentId))

    @Test
    fun allowsUpToFiveLevels() = runTest {
        insert("l1")
        insert("l2", "l1")
        insert("l3", "l2")
        insert("l4", "l3")
        insert("l5", "l4")
        assertEquals(5, db.categoryDao().depthOf("l5"))
    }

    @Test
    fun rejectsInsertBeyondFiveLevels() = runTest {
        insert("l1"); insert("l2", "l1"); insert("l3", "l2"); insert("l4", "l3"); insert("l5", "l4")
        assertFailsWith<MaxDepthExceededException> { insert("l6", "l5") }
    }

    @Test
    fun rejectsMoveThatWouldExceedFiveLevels() = runTest {
        // chain A: a1..a5 (full depth)
        insert("a1"); insert("a2", "a1"); insert("a3", "a2"); insert("a4", "a3"); insert("a5", "a4")
        // separate chain B: b1 -> b2
        insert("b1"); insert("b2", "b1")
        // moving b1 (subtree depth 2) under a4 would put b2 at depth 6
        assertFailsWith<Exception> { db.categoryDao().moveCategory("b1", "a4") }
        // moving b1 under a4's shallower sibling-level a3 is also too deep
        // (b2 at 5 is ok? a3 depth 3 + b2 => 5) -> allowed
        db.categoryDao().moveCategory("b1", "a3")
        assertEquals(5, db.categoryDao().depthOf("b2"))
    }

    @Test
    fun rejectsMoveUnderOwnDescendant() = runTest {
        insert("p"); insert("c", "p")
        assertFailsWith<Exception> { db.categoryDao().moveCategory("p", "c") }
    }

    @Test
    fun oneCategoryPerLink() = runTest {
        val dao = db.categoryDao()
        insert("c1"); insert("c2")
        db.linkDao().insertLink(
            com.greenrobotdev.lordofthelinks.database.room.LinkEntity(
                id = "link", title = "t", url = "https://example.com", description = "", isFavorite = false
            )
        )
        dao.assignLinkToCategory(
            com.greenrobotdev.lordofthelinks.database.room.LinkCategoryEntity(linkId = "link", categoryId = "c1")
        )
        dao.assignLinkToCategory(
            com.greenrobotdev.lordofthelinks.database.room.LinkCategoryEntity(linkId = "link", categoryId = "c2")
        )
        val category = dao.getCategoryForLink("link")
        // REPLACE on unique linkId: last assignment wins
        assertTrue(category?.id == "c2")
    }

    @Test
    fun recentCategoriesAreTheFiveMostRecentlyAssigned() = runTest {
        val dao = db.categoryDao()
        (1..6).forEach { insert("c$it") }
        (1..6).forEach { i ->
            db.linkDao().insertLink(
                com.greenrobotdev.lordofthelinks.database.room.LinkEntity(
                    id = "l$i", title = "t", url = "https://example.com/$i", description = "", isFavorite = false
                )
            )
        }
        // assign in ascending time order: c6 is the most recent
        (1..6).forEach { i ->
            dao.assignLinkToCategory(
                com.greenrobotdev.lordofthelinks.database.room.LinkCategoryEntity(
                    linkId = "l$i", categoryId = "c$i", assignedAt = i.toLong()
                )
            )
        }
        val recent = dao.getRecentCategories()
        assertEquals(listOf("c6", "c5", "c4", "c3", "c2"), recent.map { it.id })
    }

    @Test
    fun clearLinkCategoryMakesItUncategorized() = runTest {
        val dao = db.categoryDao()
        insert("c1")
        db.linkDao().insertLink(
            com.greenrobotdev.lordofthelinks.database.room.LinkEntity(
                id = "link", title = "t", url = "https://example.com", description = "", isFavorite = false
            )
        )
        dao.assignLinkToCategory(
            com.greenrobotdev.lordofthelinks.database.room.LinkCategoryEntity(linkId = "link", categoryId = "c1")
        )
        dao.clearLinkCategory("link")
        assertTrue(dao.getCategoryForLink("link") == null)
    }

    @Test
    fun deleteRejectsCategoryWithSubcategories() = runTest {
        insert("p"); insert("c", "p")
        assertFailsWith<Exception> { db.categoryDao().deleteCategoryLeafOnly("p") }
        db.categoryDao().deleteCategoryLeafOnly("c")
        db.categoryDao().deleteCategoryLeafOnly("p")
    }

    @Test
    fun moveChildrenToReparentsChildrenToGrandparent() = runTest {
        val dao = db.categoryDao()
        insert("root"); insert("p", "root"); insert("c1", "p"); insert("c2", "p"); insert("other")
        dao.moveChildrenTo("p", "root")
        assertEquals(
            listOf("root", "root"),
            dao.getChildrenOnce("root").filter { it.id in setOf("c1", "c2") }.map { it.parentId },
        )
        assertTrue(dao.getChildrenOnce("p").isEmpty())
    }

    @Test
    fun deleteCategoryTreeCascadesToDescendantsAndTheirLinks() = runTest {
        val dao = db.categoryDao()
        insert("root"); insert("a", "root"); insert("a1", "a"); insert("b", "root")
        db.linkDao().insertLink(
            com.greenrobotdev.lordofthelinks.database.room.LinkEntity(
                id = "link", title = "t", url = "https://example.com", description = "", isFavorite = false
            )
        )
        dao.assignLinkToCategory(
            com.greenrobotdev.lordofthelinks.database.room.LinkCategoryEntity(linkId = "link", categoryId = "a1")
        )
        dao.deleteCategoryById("a")
        assertTrue(dao.getAllCategories().first().map { it.id }.none { it in setOf("a", "a1") })
        assertEquals("b", dao.getAllCategories().first().first { it.id == "b" }.id)
        assertTrue(dao.getCategoryForLink("link") == null) // cascaded to uncategorized
    }
}
