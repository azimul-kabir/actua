package com.azimulkabir.actua.screenshots

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.data.schedules.DayDate
import com.azimulkabir.actua.model.Transaction
import com.azimulkabir.actua.ui.components.ActuaButton as Button
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaChoiceGroup
import com.azimulkabir.actua.ui.components.ActuaFilterChip as FilterChip
import com.azimulkabir.actua.ui.components.ActuaFormRow
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.ActuaMenuItem
import com.azimulkabir.actua.ui.components.ActuaOutlinedButton as OutlinedButton
import com.azimulkabir.actua.ui.components.ActuaPrimaryActionBar
import com.azimulkabir.actua.ui.components.ActuaRaisedGroupedMenu
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.ActuaSecondaryButton
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.ActuaSplitButton
import com.azimulkabir.actua.ui.components.ActuaSwitchMenuItem
import com.azimulkabir.actua.ui.components.ActuaTextButton as TextButton
import com.azimulkabir.actua.ui.components.ActuaTextField as OutlinedTextField
import com.azimulkabir.actua.ui.components.BudgetTypeConfirmDialog
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.components.LocalCategoryEmojis
import com.azimulkabir.actua.ui.components.MonthGrid
import com.azimulkabir.actua.ui.components.MonthSwitcher
import com.azimulkabir.actua.ui.home.ExpressiveGreeting
import com.azimulkabir.actua.ui.navigation.AddMenuOverlay
import com.azimulkabir.actua.ui.navigation.AddMenuState
import com.azimulkabir.actua.ui.navigation.BesideNavigationRail
import com.azimulkabir.actua.ui.navigation.BottomTabBar
import com.azimulkabir.actua.ui.navigation.BottomTabBarItem
import com.azimulkabir.actua.ui.navigation.ExpressiveAddButton
import com.azimulkabir.actua.ui.navigation.TransactionFab
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaButtonShape
import com.azimulkabir.actua.ui.transactions.TransactionDetailsSheet
import com.azimulkabir.actua.ui.transactions.TransactionRow
import com.azimulkabir.actua.ui.transactions.expressiveUpcomingSection
import java.time.YearMonth
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The controls the screens share, in every [ScreenshotLook]. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = SCREENSHOT_DEVICE)
class ComponentsScreenshotTest(private val look: ScreenshotLook) {
    @get:Rule val screen = ScreenshotRule(look)

    /** Only the Expressive design has this menu. */
    @Test fun addMenu() {
        assumeTrue(look.design == DesignStyle.Expressive)
        val menu = AddMenuState()
        screen.setContent {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.align(Alignment.BottomEnd).padding(24.dp)) { ExpressiveAddButton(menu, onQuickAdd = {}) }
                AddMenuOverlay(menu, canScan = true, canAddAccount = true, onAdd = {})
            }
        }
        menu.show()
        screen.capture("add-menu")
    }

    @Test fun groupedMenu() {
        screen.setContent {
            Box(Modifier.fillMaxSize().padding(24.dp)) {
                ActuaRaisedGroupedMenu(expanded = true, onDismissRequest = {}) {
                    group {
                        ActuaMenuItem("Edit", Icons.Outlined.Edit) {}
                    }
                    group {
                        ActuaSwitchMenuItem("Group by date", checked = true, onCheckedChange = {}, icon = Icons.Outlined.CalendarMonth)
                        ActuaSwitchMenuItem("Show notes", checked = false, onCheckedChange = {}, icon = Icons.AutoMirrored.Outlined.Notes)
                    }
                    group {
                        ActuaMenuItem("Payments", Icons.Outlined.Payments) {}
                    }
                }
            }
        }
        screen.captureWithDialogs("menu")
    }

    /** Classic has two separate buttons instead. */
    @Test fun splitButton() {
        assumeTrue(look.design == DesignStyle.Expressive)
        screen.setContent {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                listOf(true, false).forEach { enabled ->
                    ActuaSplitButton(onClick = {}, menuLabel = "More", enabled = enabled, menu = {}) { Text("Back up now") }
                }
            }
        }
        screen.capture("split-button")
    }

    /** Only wide windows in the Expressive design have the rail. */
    @Test fun navigationRail() {
        assumeTrue(look.design == DesignStyle.Expressive)
        screen.setContent {
            BesideNavigationRail(
                railVisible = true,
                tabs = {
                    listOf("Home", "Budget", "Accounts", "Reports", "Manage").forEachIndexed { index, name ->
                        BottomTabBarItem(
                            regular = true,
                            selected = index == 1,
                            onClick = {},
                            icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                            label = { Text(name) },
                        )
                    }
                },
            ) { ActuaScreenHeader("Screen title") }
        }
        screen.capture("navigation-rail")
    }

    /** Classic draws the greeting as one plain card. */
    @Test fun greeting() {
        assumeTrue(look.design == DesignStyle.Expressive)
        screen.setContent {
            ExpressiveGreeting(
                "Good evening",
                listOf(
                    "15 of 16 categories on budget", "2 bills due this week",
                    "11 transactions added this week", "3 transactions need a category",
                ),
                inset = 16.dp,
            )
        }
        screen.capture("greeting")
    }

    /** Classic lists upcoming rows with the posted ones' look, in italics. */
    @Test fun upcoming() {
        assumeTrue(look.design == DesignStyle.Expressive)
        fun schedule(name: String, date: String, cents: Long, missed: Boolean = false) = Transaction(
            id = name, date = date, payee = name, category = "", account = "Everyday account",
            amount = (cents / 100).toInt(), cleared = false, amountCents = cents, isUpcoming = true, isMissed = missed,
        )
        val upcoming = listOf(
            schedule("Northwind Payroll", "20260415", 320_000), schedule("Rent", "20260319", -95_000),
            schedule("Internet", "20260315", -4_500, missed = true),
        )
        screen.setContent {
            LazyColumn {
                expressiveUpcomingSection(upcoming, expanded = true, hideDecimalPlaces = false, showAccount = false,
                    today = DayDate(2026, 3, 18), onToggle = {}, onClick = {})
                item { ActuaSectionHeader("Posted") }
                itemsIndexed(SampleBudget.transactions.take(2)) { index, transaction ->
                    ActuaGroupedItem(GroupPosition.of(index, 2)) {
                        TransactionRow(transaction, hideDecimalPlaces = false, showDate = true, showAccount = false,
                            onClick = {}, onLongClick = {}, tagColors = emptyMap(), showDivider = false)
                    }
                }
            }
        }
        screen.capture("upcoming")
    }

    /** Classic names the category without its icon. */
    @Test fun rowIcons() {
        assumeTrue(look.design == DesignStyle.Expressive)
        val icons = mapOf("groceries" to "lucide:shopping-cart", "dining" to "lucide:utensils")
        screen.setContent {
            CompositionLocalProvider(LocalCategoryEmojis provides icons) {
                Column {
                    SampleBudget.transactions.take(3).forEachIndexed { index, transaction ->
                        ActuaGroupedItem(GroupPosition.of(index, 3)) {
                            TransactionRow(transaction, hideDecimalPlaces = false, showDate = true, showAccount = false,
                                onClick = {}, onLongClick = {}, tagColors = emptyMap(), showDivider = false)
                        }
                    }
                }
            }
        }
        screen.capture("transaction-row-icons")
    }

    @Test fun rows() {
        screen.setContent {
            Column {
                ActuaScreenHeader("Screen title", onBack = {})
                ActuaSectionHeader("Section")
                ActuaSectionCard {
                    ActuaFormRow(Icons.Outlined.CalendarMonth, "Date", "18 Mar 2026", onClick = {})
                    ActuaCardDivider()
                    ActuaFormRow(Icons.Outlined.Payments, "Amount", "Being edited", active = true, onClick = {})
                    ActuaCardDivider()
                    ActuaFormRow(Icons.AutoMirrored.Outlined.Notes, "Show notes", null, checked = true, onClick = {})
                    ActuaCardDivider()
                    ActuaFormRow(Icons.Outlined.Edit, "Unavailable", "Off", enabled = false)
                }
                ActuaSectionHeader("Grouped list")
                repeat(3) { index ->
                    ActuaGroupedItem(GroupPosition.of(index, 3)) {
                        ActuaFormRow(Icons.Outlined.Home, "Item ${index + 1}", null, onClick = {})
                    }
                }
            }
        }
        screen.capture("components-rows")
    }

    @Test fun controls() {
        screen.setContent {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Button(onClick = {}, shape = actuaButtonShape()) { Text("Primary") }
                    OutlinedButton(onClick = {}, shape = actuaButtonShape()) { Text("Outlined") }
                    TextButton(onClick = {}) { Text("Text") }
                    Button(onClick = {}, enabled = false, shape = actuaButtonShape()) { Text("Disabled") }
                }
                ActuaSecondaryButton("Secondary", onClick = {})
                ActuaPrimaryActionBar("Save", onClick = {})
                ActuaChoiceGroup(listOf("One", "Two", "Three").map { it to it }, selected = "One", onSelect = {})
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.Center) {
                    FilterChip(selected = true, onClick = {}, label = { Text("Selected") })
                    FilterChip(selected = false, onClick = {}, label = { Text("Not selected") })
                    Checkbox(checked = true, onCheckedChange = {}, modifier = Modifier.align(Alignment.CenterVertically))
                }
                OutlinedTextField("Typed text", onValueChange = {}, label = { Text("Label") }, modifier = Modifier.fillMaxWidth())
                LinearProgressIndicator(progress = { 0.6f }, modifier = Modifier.fillMaxWidth())
                CircularProgressIndicator(progress = { 0.6f })
            }
        }
        screen.capture("components-controls")
    }

    /** Classic has the month as underlined text, which the Budget pictures show. */
    @Test fun monthPicker() {
        assumeTrue(look.design == DesignStyle.Expressive)
        val december = YearMonth.of(2026, 12)
        screen.setContent {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                listOf("Dec 2026" to null, "Dec 2026" to "Dec 24 – Jan 23", "Oct 2026 – Dec 2026" to null).forEach { (month, dates) ->
                    MonthSwitcher(
                        label = month, detail = dates, previousLabel = "Previous", nextLabel = "Next", pickerLabel = "Choose month",
                        onPrevious = {}, onNext = {}, onOpenPicker = {}, tag = "month", nextEnabled = dates != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // About the room Budget's toolbar leaves on a 360 dp phone.
                MonthSwitcher(
                    label = "Dec 2026", detail = "Dec 24 – Jan 23", previousLabel = "Previous", nextLabel = "Next",
                    pickerLabel = "Choose month", onPrevious = {}, onNext = {}, onOpenPicker = {}, tag = "narrow",
                    modifier = Modifier.width(200.dp),
                )
                MonthGrid(2026, YearMonth.of(2026, 10), december, isAvailable = { it <= december && it.monthValue > 1 }, onPick = {})
            }
        }
        screen.capture("month-picker")
    }

    @Test fun floatingTabBar() = tabBar("tab-bar-floating", regular = false)

    @Test fun regularTabBar() = tabBar("tab-bar-regular", regular = true)

    private fun tabBar(name: String, regular: Boolean) {
        screen.setContent {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Bottom)) {
                // The Expressive floating bar has the button beside it instead of above it.
                if (regular || look.design == DesignStyle.Classic) {
                    TransactionFab(
                        onClick = {}, contentDescription = "Add", backdrop = null,
                        modifier = Modifier.align(Alignment.End).padding(end = 16.dp),
                    )
                }
                BottomTabBar(
                    regular = regular, showLabels = true, backdrop = null, selectedIndex = 1, tabCount = 4,
                    button = { ExpressiveAddButton(AddMenuState(), onQuickAdd = {}) },
                ) {
                    listOf("Home", "Budget", "Accounts", "Manage").forEachIndexed { index, label ->
                        BottomTabBarItem(
                            regular = regular, selected = index == 1, onClick = {}, index = index,
                            icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
        screen.capture(name)
    }

    @Test fun dialog() {
        screen.setContent { BudgetTypeConfirmDialog("tracking", onConfirm = {}, onDismiss = {}) }
        screen.captureWithDialogs("dialog")
    }

    @Test fun sheet() {
        screen.setContent {
            TransactionDetailsSheet(
                SampleBudget.transactions[2], hideDecimalPlaces = false, onDismiss = {}, onEdit = {}, onDelete = {},
            )
        }
        screen.captureWithDialogs("sheet")
    }

    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks() = ScreenshotLook.all()
    }
}
