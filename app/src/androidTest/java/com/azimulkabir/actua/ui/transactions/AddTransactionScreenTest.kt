package com.azimulkabir.actua.ui.transactions

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.receipts.ReceiptScanner
import com.azimulkabir.actua.data.receipts.RecognizedLine
import com.azimulkabir.actua.model.PickerChoices
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.model.Type
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.theme.CategoryStatusColorState
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LocalCategoryStatusColors
import com.azimulkabir.actua.ui.theme.LocalDesignStyle
import com.azimulkabir.actua.ui.theme.success
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddTransactionScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** Labels are read from the resources the screen renders with, so the suite tracks translations. */
    private val strings get() = compose.activity

    @Test fun incomeAmountUsesSuccessColorWithAccentOffAndOn() {
        val editing = Transaction(
            id = "income", date = "20260920", payee = "Payroll", category = "Income", account = "Checking",
            amountCents = 12_345L, amount = 123, type = Type.INCOME, cleared = false,
        )
        val scheme = lightColorScheme(primary = Color(0xFF633EB3))
        val state = CategoryStatusColorState(strings)
        val originalAccent = state.colorBudgetedAmounts
        var expectedColor = Color.Unspecified

        try {
            state.updateColorBudgetedAmounts(false)
            compose.setContent {
                MaterialTheme(colorScheme = scheme) {
                    CompositionLocalProvider(LocalCategoryStatusColors provides state) {
                        expectedColor = scheme.success
                        AddTransactionScreen(editing = editing, onBack = {}, onSave = {})
                    }
                }
            }

            val amount = compose.onNodeWithText(
                formatMoneyCents(12_345L, false, showPositiveSign = true),
                useUnmergedTree = true,
            )

            fun assertAmountColor() {
                val pixels = amount.captureToImage().toPixelMap()
                assertTrue((0 until pixels.height).any { y ->
                    (0 until pixels.width).any { x -> pixels[x, y] == expectedColor }
                })
            }

            assertAmountColor()

            compose.runOnIdle { state.updateColorBudgetedAmounts(true) }
            compose.waitForIdle()

            assertAmountColor()
        } finally {
            compose.runOnIdle { state.updateColorBudgetedAmounts(originalAccent) }
        }
    }

    @Test fun zeroAmountUsesTheMainTextColorInsteadOfTheTintedOne() {
        val editing = Transaction(
            id = "zero", date = "20260920", payee = "Shop", category = "Food", account = "Checking",
            amountCents = 0L, amount = 0, type = Type.EXPENSE, cleared = false,
        )
        val scheme = lightColorScheme(onSurface = Color(0xFF112233), onSurfaceVariant = Color(0xFF00AA44))
        compose.setContent {
            MaterialTheme(colorScheme = scheme) {
                AddTransactionScreen(editing = editing, onBack = {}, onSave = {})
            }
        }

        val pixels = compose.onNodeWithText("−0", substring = true, useUnmergedTree = true)
            .captureToImage().toPixelMap()
        val colors = (0 until pixels.height).flatMap { y -> (0 until pixels.width).map { x -> pixels[x, y] } }
        assertTrue(scheme.onSurface in colors)
        assertTrue(scheme.onSurfaceVariant !in colors)
    }

    @Test fun theDecimalsNoteShowsOnlyWhileDecimalsAreHidden() {
        var hidden by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(editing = null, onBack = {}, onSave = {}, hideDecimalPlaces = hidden)
            }
        }
        val note = strings.getString(R.string.transaction_decimal_hidden)

        compose.onNodeWithText(note).assertDoesNotExist()
        hidden = true
        compose.onNodeWithText(note).assertExists()
    }

    @Test fun reverseTransferSwapsOnlyTheTransferDirection() {
        val editing = Transaction(
            id = "transfer",
            date = "20260920",
            payee = "",
            category = "",
            account = "Checking",
            transferAccount = "Savings",
            amountCents = -1_250,
            amount = -12,
            type = Type.TRANSFER,
            notes = "Rent transfer",
            cleared = true,
        )
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing,
                    onBack = {},
                    onSave = { saved = it },
                    accountOptions = listOf("Checking", "Savings"),
                )
            }
        }

        compose.onNodeWithText(strings.getString(R.string.transaction_reverse_transfer)).performClick()
        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()

        assertEquals("Savings", saved?.account)
        assertEquals("Checking", saved?.transferAccount)
        assertEquals(-1_250L, saved?.amountCents)
        assertEquals("Rent transfer", saved?.notes)
        assertEquals(true, saved?.cleared)
    }

    @Test fun categoryPickerShowsAvailableBalance() {
        compose.setContent {
            MaterialTheme {
                PickerTextField(
                    label = strings.getString(R.string.transaction_category),
                    value = "",
                    options = listOf("Groceries"),
                    onValueChange = {},
                    supportingValues = mapOf("Groceries" to "$42.00"),
                    autoOpen = true,
                )
            }
        }

        compose.onNodeWithText("Groceries").assertExists()
        compose.onNodeWithText("$42.00").assertExists()
    }

    @Test fun changingCategoryAfterSelectingAnAccountKeepsTheAccount() {
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = null,
                    onBack = {},
                    onSave = { saved = it },
                    accountOptions = listOf("Checking", "Savings"),
                    categoryOptions = listOf("Dining", "Groceries"),
                    defaultCategory = "Dining",
                )
            }
        }

        pressBack()
        val inPicker = hasAnyAncestor(isDialog())
        compose.onNodeWithText(strings.getString(R.string.transaction_account)).performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and inPicker).performTextInput("Savings")
        compose.onNode(hasText("Savings") and inPicker and !hasSetTextAction()).performClick()

        compose.onNodeWithText("Dining").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and inPicker).performTextInput("Groceries")
        compose.onNode(hasText("Groceries") and inPicker and !hasSetTextAction()).performClick()

        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("Savings").assertExists()
        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()
        assertEquals("Savings", saved?.account)
        assertEquals("Groceries", saved?.category)
    }

    @Test fun editingACategorizedTransactionCanClearItsCategory() {
        val editing = Transaction(
            id = "coffee", date = "20260920", payee = "Cafe", category = "Dining", account = "Checking",
            amountCents = -450, amount = -4, type = Type.EXPENSE, cleared = false, categoryId = "dining",
        )
        val categories = PickerChoices.categories(listOf("Food" to ("dining" to "Dining")))
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing, onBack = {}, onSave = { saved = it },
                    accountOptions = listOf("Checking"), categoryOptions = categories.labels,
                    categoryChoices = categories,
                )
            }
        }

        compose.onNodeWithText("Dining").performScrollTo().performClick()
        val uncategorized = strings.getString(R.string.transaction_uncategorized)
        compose.onNodeWithText(uncategorized).performClick()
        compose.onNodeWithText(uncategorized).assertExists()
        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()

        assertEquals(editing.id, saved?.id)
        assertEquals("", saved?.category)
        assertNull(saved?.categoryId)
        assertEquals(true, saved?.categoryIsExplicit)
    }

    @Test fun zeroAmountTransactionCanBeSaved() {
        val editing = Transaction(
            id = "placeholder",
            date = "20260920",
            payee = "",
            category = "",
            account = "Checking",
            amountCents = 0,
            amount = 0,
            type = Type.EXPENSE,
            notes = "",
            cleared = false,
        )
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing,
                    onBack = {},
                    onSave = { saved = it },
                    accountOptions = listOf("Checking", "Savings"),
                )
            }
        }

        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()

        assertEquals(0L, saved?.amountCents)
    }

    @Test fun editingTheIncomingLegOfATransferKeepsItsDirection() {
        // Savings' leg of a Checking → Savings transfer, as the Savings register shows it.
        val editing = Transaction(
            id = "transfer-in", date = "20260920", payee = "", category = "", account = "Savings",
            transferAccount = "Checking", amountCents = 1_250, amount = 12, type = Type.TRANSFER,
            cleared = false,
        )
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing, onBack = {}, onSave = { saved = it },
                    accountOptions = listOf("Checking", "Savings"),
                )
            }
        }

        compose.onNodeWithText(
            strings.getString(R.string.transaction_transfer_direction, "Checking", "Savings"),
        ).assertExists()
        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()

        assertEquals(Type.TRANSFER, saved?.type)
        assertEquals("Checking", saved?.account)
        assertEquals("Savings", saved?.transferAccount)
        assertEquals(-1_250L, saved?.amountCents)
    }

    @Test fun signSwitchTurnsAnExpenseIntoIncome() {
        val editing = Transaction(
            id = "coffee", date = "20260920", payee = "Cafe", category = "Dining", account = "Checking",
            amountCents = -450, amount = -4, type = Type.EXPENSE, cleared = false,
        )
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing, onBack = {}, onSave = { saved = it },
                    accountOptions = listOf("Checking"), categoryOptions = listOf("Dining"),
                )
            }
        }

        compose.onNodeWithText(strings.getString(R.string.transaction_switch_to_income)).performClick()
        compose.onNodeWithText(strings.getString(R.string.transaction_type_income)).assertExists()
        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()

        assertEquals(Type.INCOME, saved?.type)
        assertEquals(450L, saved?.amountCents)
        assertEquals("Cafe", saved?.payee)
        assertEquals("Dining", saved?.category)
    }

    @Test fun aCalculationKeepsItsTypeUntilEquals() {
        val editing = Transaction(
            id = "calculation", date = "20260920", payee = "Shop", category = "Food", account = "Checking",
            amountCents = -500L, amount = -5, type = Type.EXPENSE, cleared = false,
        )
        var saved: Transaction? = null
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing, conventionalAmountEntry = true, onBack = {}, onSave = { saved = it },
                    accountOptions = listOf("Checking"), categoryOptions = listOf("Food"),
                )
            }
        }
        fun shows(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).assertExists()
        fun press(key: String) = compose.onNodeWithContentDescription(key).performClick()

        compose.onNodeWithText("−5.00", useUnmergedTree = true).performClick()
        press("Subtract")
        compose.onNodeWithText("9").performClick()
        shows("−(5 − 9)")
        press("Equals")
        shows("+4")
        press("Add")
        compose.onNodeWithText("1").performClick()
        shows("+(4 + 1)")
        press("Done")

        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()
        compose.runOnIdle {
            assertEquals(Type.INCOME, saved?.type)
            assertEquals(500L, saved?.amountCents)
        }
    }

    private fun editExpenseWithHiddenSign(design: DesignStyle, check: () -> Unit) {
        val preferences = DisplayPreferences(compose.activity)
        val before = preferences.hideAmountSign
        preferences.hideAmountSign = true
        try {
            val editing = Transaction(
                id = "unsigned", date = "20260920", payee = "Shop", category = "Food", account = "Checking",
                amountCents = -500L, amount = -5, type = Type.EXPENSE, cleared = false,
            )
            compose.setContent {
                CompositionLocalProvider(LocalDesignStyle provides design) {
                    MaterialTheme {
                        AddTransactionScreen(
                            editing = editing, conventionalAmountEntry = true, onBack = {}, onSave = {},
                            accountOptions = listOf("Checking"), categoryOptions = listOf("Food"),
                        )
                    }
                }
            }
            check()
        } finally {
            preferences.hideAmountSign = before
        }
    }

    @Test fun aHiddenSignLeavesPlainAmountsAndTheTypeButtonsFollowEquals() = editExpenseWithHiddenSign(DesignStyle.Expressive) {
        fun isOn(label: Int) = compose.onNode(
            hasText(strings.getString(label)) and hasAnyAncestor(hasTestTag("amountKind")),
        ).assertIsOn()
        fun shows(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).assertExists()
        fun press(key: String) = compose.onNodeWithContentDescription(key).performClick()

        compose.onNodeWithText("5.00", useUnmergedTree = true).performClick()
        press("Subtract")
        compose.onNodeWithText("9").performClick()
        shows("5 − 9")
        isOn(R.string.transaction_type_expense)
        press("Equals")
        compose.onNodeWithText("+4", useUnmergedTree = true).assertDoesNotExist()
        isOn(R.string.transaction_type_income)
    }

    @Test fun theClassicDesignKeepsTheSign() = editExpenseWithHiddenSign(DesignStyle.Classic) {
        compose.onNodeWithText("−5.00", useUnmergedTree = true).assertExists()
    }

    @Test fun expressiveTypeButtonsSwitchBetweenExpenseIncomeAndTransfer() {
        val editing = Transaction(
            id = "typed", date = "20260920", payee = "Shop", category = "Food", account = "Checking",
            amountCents = -1_250, amount = -12, type = Type.EXPENSE, cleared = false,
        )
        var saved: Transaction? = null
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    AddTransactionScreen(
                        editing = editing, onBack = {}, onSave = { saved = it },
                        accountOptions = listOf("Checking", "Savings"),
                        payeeOptions = listOf("Shop", "Transfer: Checking", "Transfer: Savings"),
                    )
                }
            }
        }
        fun kind(label: Int) = compose.onNode(
            hasText(strings.getString(label)) and hasAnyAncestor(hasTestTag("amountKind")),
        )
        val save = compose.onNodeWithText(strings.getString(R.string.action_save))

        kind(R.string.transaction_type_income).performClick()
        save.performClick()
        assertEquals(1_250L, saved?.amountCents)
        assertEquals("Shop", saved?.payee)

        kind(R.string.transaction_type_transfer).performClick()
        // The picker offers the other accounts by name, and not the transaction's own.
        compose.onNode(hasText("Checking") and hasAnyAncestor(hasAnyDescendant(hasText("Savings")))).assertDoesNotExist()
        compose.onNodeWithText("Savings").performClick()
        save.performClick()
        assertEquals(Type.TRANSFER, saved?.type)

        kind(R.string.transaction_type_expense).performClick()
        save.performClick()
        assertEquals(Type.EXPENSE, saved?.type)
        assertEquals(-1_250L, saved?.amountCents)
    }

    @Test fun expressiveNewTransferStartsWithTheOtherAccount() {
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    AddTransactionScreen(
                        editing = null, onBack = {}, onSave = {},
                        defaultType = Type.TRANSFER,
                        accountOptions = listOf("Checking", "Savings"),
                        payeeOptions = listOf("Shop", "Transfer: Checking", "Transfer: Savings"),
                    )
                }
            }
        }

        compose.onNodeWithText("Savings").performClick()

        compose.onNode(
            hasText(strings.getString(R.string.transaction_type_transfer)) and hasAnyAncestor(hasTestTag("amountKind")),
        ).assertIsOn()
    }

    @Test fun everyNewExpressiveTransferStartsWithTheOtherAccount() {
        var openForm by mutableStateOf<Type?>(Type.TRANSFER)
        compose.setContent {
            // Keeps the state of a closed form, as the app's navigation does.
            val states = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    openForm?.let { type ->
                        states.SaveableStateProvider("editor") {
                            AddTransactionScreen(
                                editing = null, onBack = {}, onSave = {},
                                defaultType = type,
                                accountOptions = listOf("Checking", "Savings"),
                                payeeOptions = listOf("Shop", "Transfer: Checking", "Transfer: Savings"),
                            )
                        }
                    }
                }
            }
        }
        val inPicker = compose.onNode(hasText("Savings") and hasAnyAncestor(isDialog()))
        fun open(type: Type) {
            openForm = null
            compose.waitForIdle()
            openForm = type
            compose.waitForIdle()
        }

        inPicker.performClick()
        open(Type.TRANSFER)
        inPicker.assertExists()
        open(Type.EXPENSE)
        inPicker.assertDoesNotExist()
        open(Type.TRANSFER)
        inPicker.assertExists()
    }

    @Test fun aNewTransactionHasNoAccountUntilOneIsPickedAndThenRunsTheRulesAgain() {
        var saved: Transaction? = null
        val previewed = mutableListOf<Transaction>()
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = null, onBack = {}, onSave = { saved = it },
                    accountOptions = listOf("Checking", "Savings"),
                    categoryOptions = listOf("Dining", "Groceries"),
                    payeeOptions = listOf("Cafe"),
                    onPreviewRules = {
                        previewed += it
                        it.copy(
                            category = if (it.account == "Savings") "Groceries" else "Dining",
                            notes = it.notes + "rule", rulesApplied = true,
                        )
                    },
                )
            }
        }
        val save = compose.onNodeWithText(strings.getString(R.string.action_save))
        val inPicker = hasAnyAncestor(isDialog())

        pressBack()
        compose.onNodeWithText(strings.getString(R.string.transaction_choose_account)).assertExists()
        save.assertIsNotEnabled()

        // The payee still fills in its category, and the walk goes on to the account.
        compose.onNodeWithText(strings.getString(R.string.transaction_payee)).performScrollTo().performClick()
        compose.onNode(hasText("Cafe") and inPicker).performClick()
        compose.onNode(hasText("Savings") and inPicker).performClick()

        assertEquals(listOf("", "Savings"), previewed.map { it.account })
        save.performClick()
        assertEquals("Savings", saved?.account)
        assertEquals("Groceries", saved?.category)
        assertEquals("rule", saved?.notes)
    }

    @Test fun aNewTransferAsksForItsAccountAndThenForTheCategoryItNeeds() {
        var saved: Transaction? = null
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    AddTransactionScreen(
                        editing = null, onBack = {}, onSave = { saved = it },
                        defaultType = Type.TRANSFER,
                        accountOptions = listOf("Checking", "House"),
                        offBudgetAccountOptions = setOf("House"),
                        categoryOptions = listOf("Mortgage"),
                        payeeOptions = listOf("Transfer: Checking", "Transfer: House"),
                    )
                }
            }
        }
        val inPicker = hasAnyAncestor(isDialog())

        compose.onNode(hasText("House") and inPicker).performClick()
        compose.onNode(hasText("Checking") and inPicker).performClick()
        compose.onNode(hasText("Mortgage") and inPicker).performClick()
        // Finishing the amount doesn't ask for a payee: that is the other account.
        compose.onNodeWithContentDescription("Done").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()

        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()
        assertEquals("Checking", saved?.account)
        assertEquals("House", saved?.transferAccount)
        assertEquals("Mortgage", saved?.category)
    }

    @Test fun expressiveSaveMenuSavesAndAddsAnother() {
        var added: Transaction? = null
        compose.setContent {
            CompositionLocalProvider(LocalDesignStyle provides DesignStyle.Expressive) {
                MaterialTheme {
                    AddTransactionScreen(
                        editing = null, onBack = {}, onSave = {}, onSaveAndAddAnother = { added = it },
                        accountOptions = listOf("Checking"),
                        defaultAccount = "Checking",
                    )
                }
            }
        }
        // Close the keypad a new transaction opens with.
        pressBack()
        compose.onNodeWithContentDescription(strings.getString(R.string.transaction_save_options)).performClick()
        compose.onNodeWithText(strings.getString(R.string.transaction_save_and_add_another)).performClick()
        assertEquals("Checking", added?.account)
    }

    @Test fun transferBetweenBudgetAccountsShowsALockedCategory() {
        val editing = Transaction(
            id = "transfer", date = "20260920", payee = "", category = "", account = "Checking",
            transferAccount = "Savings", amountCents = -1_000, amount = -10, type = Type.TRANSFER, cleared = false,
        )
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing, onBack = {}, onSave = {},
                    accountOptions = listOf("Checking", "Savings"),
                )
            }
        }

        compose.onNodeWithText(strings.getString(R.string.transaction_transfer_not_categorized)).assertExists()
        compose.onNodeWithText(strings.getString(R.string.transaction_split_multiple_categories)).assertDoesNotExist()
    }

    @Test fun splittingShowsEachLineAsAFormCard() {
        val editing = Transaction(
            id = "groceries", date = "20260920", payee = "Market", category = "Groceries", account = "Checking",
            amountCents = -1_000, amount = -10, cleared = false,
        )
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = editing, onBack = {}, onSave = {},
                    accountOptions = listOf("Checking"),
                )
            }
        }

        compose.onNodeWithText(strings.getString(R.string.transaction_split_multiple_categories)).performScrollTo().performClick()

        compose.onNodeWithText(strings.getString(R.string.transaction_split_categories)).assertExists()
        compose.onNodeWithText(strings.getString(R.string.transaction_split_number, 2)).performScrollTo().assertExists()
        compose.onAllNodesWithText(strings.getString(R.string.transaction_opposite_direction)).assertCountEquals(2)
        compose.onAllNodesWithText(strings.getString(R.string.transaction_add_amount)).assertCountEquals(1)
        compose.onNodeWithText(strings.getString(R.string.transaction_remove_split)).performClick()
        compose.onNodeWithText(strings.getString(R.string.transaction_split_multiple_categories)).performScrollTo().assertExists()
    }

    @Test fun scannedPhotoStartsKeptOnlyWhenTheSettingIsOn() {
        val image = File(strings.cacheDir, "receipt-test.png")
        image.outputStream().use { Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val scanner = object : ReceiptScanner {
            override fun newCaptureUri(): Uri = error("not used")
            override suspend fun recognize(image: Uri) = listOf(
                RecognizedLine("Corner Shop", 0, 0, 100, 20), RecognizedLine("TOTAL 12.50", 0, 40, 100, 60),
            )
            override suspend fun recognize(bitmap: Bitmap) = emptyList<RecognizedLine>()
            override fun discard(image: Uri) = Unit
        }
        val preferences = DisplayPreferences(strings)
        var shared by mutableStateOf<Uri?>(null)
        var kept: File? = null
        try {
            preferences.keepReceiptPhotos = false
            compose.setContent {
                MaterialTheme {
                    AddTransactionScreen(
                        editing = null, onBack = {}, onSave = {},
                        receiptScanner = scanner,
                        sharedReceiptImage = shared,
                        onSharedReceiptImageRead = { shared = null },
                        onKeptReceiptPhotoChange = { kept = it },
                    )
                }
            }
            val keepLabel = strings.getString(R.string.receipt_photo_keep)
            compose.runOnIdle { shared = Uri.fromFile(image) }
            compose.waitUntil(10_000) { compose.onAllNodesWithText(keepLabel).fetchSemanticsNodes().isNotEmpty() }
            compose.runOnIdle { assertNull(kept) }

            preferences.keepReceiptPhotos = true
            compose.runOnIdle { shared = Uri.fromFile(image) }
            compose.waitUntil(10_000) { kept != null }

            // The choice still belongs to the transaction.
            compose.onNodeWithText(keepLabel).performClick()
            compose.runOnIdle { assertNull(kept) }
        } finally {
            preferences.keepReceiptPhotos = false
            image.delete()
        }
    }

    @Test fun accountPickerListsOnBudgetAccountsFirst() {
        var account = ""
        compose.setContent {
            MaterialTheme {
                AddTransactionScreen(
                    editing = Transaction(
                        id = "t", date = "20260920", payee = "Cafe", category = "", account = "Closed",
                        amountCents = -450, amount = -4, type = Type.EXPENSE, cleared = false,
                    ),
                    onBack = {}, onSave = { account = it.account },
                    accountOptions = listOf("Asset", "Wallet", "Checking"),
                    offBudgetAccountOptions = setOf("Asset"),
                    accountSections = listOf("On budget" to listOf("Wallet", "Checking"), "Off budget" to listOf("Asset")),
                )
            }
        }

        compose.onNodeWithText(strings.getString(R.string.transaction_account)).performScrollTo().performClick()
        fun top(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(top("On budget") < top("Wallet"))
        assertTrue(top("Wallet") < top("Checking"))
        // The keyboard can cover the rest of the list, so it is scrolled to.
        val list = compose.onNode(hasScrollToNodeAction() and hasAnyAncestor(isDialog()))
        list.performScrollToNode(hasText("Off budget"))
        list.performScrollToNode(hasText("Asset"))
        list.performScrollToNode(hasText("Checking"))
        compose.onNode(hasText("Checking") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText(strings.getString(R.string.action_save)).performClick()
        assertEquals("Checking", account)
    }
}
