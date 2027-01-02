package com.azimulkabir.actua.data

import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.model.BudgetCategory
import com.azimulkabir.actua.model.BudgetTarget
import com.azimulkabir.actua.model.CleanupTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** #2497: saving a category note leaves automations that were set in the budget UI alone. */
class ActuaRepositoryCategoryNoteTest {
    private val fixed = BudgetTarget(BudgetTarget.Type.FIXED, 7_500, priority = 0, simple = true)

    @Test
    fun aNoteOnAUiManagedCategoryKeepsItsAutomations() = withRepository { repository ->
        val food = repository.categoryId("Food")
        assertTrue(repository.setCategoryAutomations(food, listOf(fixed)))
        val before = repository.category("Food").automations
        assertEquals(1, before.size)

        listOf("Just a reminder", "#template 20", "").forEach { note ->
            assertTrue(repository.setCategoryNote(food, note))

            val after = repository.category("Food")
            assertEquals(note, after.note)
            assertEquals(before, after.automations)
            assertEquals(false, after.automationReadOnly)
        }
    }

    @Test
    fun aNoteOnOneCategoryKeepsTheCleanupOfUiManagedOnes() = withRepository { repository ->
        val travel = repository.categoryId("Travel")
        // As after Actual 27.1.0 moves a note to automations: the cleanup stays, its note line is gone.
        assertTrue(repository.setCategoryNote(travel, "#cleanup Vacation sink 2"))
        val cleanup = repository.category("Travel").cleanupTargets
        assertEquals(listOf(CleanupTarget.Role.SINK to 2), cleanup.map { it.role to it.weight })
        assertTrue(repository.setCategoryAutomations(travel, listOf(fixed)))
        assertTrue(repository.setCategoryNote(travel, ""))

        assertTrue(repository.setCategoryNote(repository.categoryId("Food"), "Just a reminder"))

        assertEquals(cleanup, repository.category("Travel").cleanupTargets)
        assertEquals(listOf(cleanup.single().groupId to "Vacation"), repository.cleanupGroups().map { it.id to it.name })
    }

    @Test
    fun notesManagedCategoriesStillFollowTheirNotes() = withRepository { repository ->
        val food = repository.categoryId("Food")
        assertTrue(repository.setCategoryNote(food, "#template 75\n#cleanup Vacation source"))
        val managed = repository.category("Food")
        assertEquals(listOf(7_500L), managed.automations.map { it.amountCents })
        assertEquals(listOf(CleanupTarget.Role.SOURCE), managed.cleanupTargets.map { it.role })

        assertTrue(repository.setCategoryNote(food, "Just a reminder"))

        val cleared = repository.category("Food")
        assertTrue(cleared.automations.isEmpty())
        assertTrue(cleared.cleanupTargets.isEmpty())
        assertTrue(repository.cleanupGroups().isEmpty())
    }

    private fun ActuaRepository.category(name: String): BudgetCategory =
        budgetGroups().single { it.name == GROUP }.categories.single { it.name == name }

    private fun ActuaRepository.categoryId(name: String): String = requireNotNull(category(name).id)

    private fun withRepository(block: (ActuaRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BudgetFileManager(context)
        val budget = files.createBudget("Category note ${UUID.randomUUID()}")
        val previousBudget = ActiveBudgetStore(context).budgetId
        try {
            ActiveBudgetStore(context).budgetId = budget.id
            val repository = ActuaRepository(context)
            try {
                assertTrue(repository.createCategoryGroup(GROUP))
                assertTrue(repository.createCategory(GROUP, "Food"))
                assertTrue(repository.createCategory(GROUP, "Travel"))
                block(repository)
            } finally {
                repository.close()
            }
        } finally {
            ActiveBudgetStore(context).budgetId = previousBudget
            runCatching { files.deleteBudget(budget.id) }
        }
    }

    private companion object {
        const val GROUP = "Note test"
    }
}
