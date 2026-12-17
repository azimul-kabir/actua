package com.azimulkabir.actua.ui.navigation

import android.os.SystemClock
import android.system.Os
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.budget.DemoBudgetManager
import org.junit.rules.ExternalResource
import java.io.File

/**
 * Opens a fresh demo budget for a test and removes it afterwards. Give it a lower `order` than the
 * Compose rule: an `@After` runs while `AppNavigation` is still showing, so deleting the budget there
 * takes the database away from reads in progress.
 *
 * Every test reuses the same path, and closing the screen only requests that the repository close: a
 * read in progress keeps its connection. So the files are replaced only once nothing has them open;
 * an old connection could otherwise disturb the next test's database.
 */
class DemoBudgetRule : ExternalResource() {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val files = BudgetFileManager(context)
    private val activeBudget = ActiveBudgetStore(context)
    private var previousBudgetId: String? = null

    override fun before() {
        previousBudgetId = activeBudget.budgetId
        deleteDemo()
        DemoBudgetManager.recreate(files)
        activeBudget.budgetId = DemoBudgetManager.BUDGET_ID
    }

    override fun after() {
        activeBudget.budgetId = previousBudgetId
        deleteDemo()
    }

    private fun deleteDemo() {
        val deadline = SystemClock.uptimeMillis() + 15_000
        while (openDemoFiles(files).isNotEmpty()) {
            check(SystemClock.uptimeMillis() < deadline) { "Still open: ${openDemoFiles(files)}" }
            SystemClock.sleep(20)
        }
        runCatching {
            if (files.budgetDirectory(DemoBudgetManager.BUDGET_ID).exists()) files.deleteBudget(DemoBudgetManager.BUDGET_ID)
        }
    }
}

/** The demo budget's files this process has open, including ones already deleted. */
internal fun openDemoFiles(files: BudgetFileManager): List<String> {
    val demo = files.budgetDirectory(DemoBudgetManager.BUDGET_ID)
    val path = "/${demo.parentFile?.name}/${demo.name}/"
    return File("/proc/self/fd").list().orEmpty()
        .mapNotNull { fd -> runCatching { Os.readlink("/proc/self/fd/$fd") }.getOrNull() }
        .filter { path in it }
}
