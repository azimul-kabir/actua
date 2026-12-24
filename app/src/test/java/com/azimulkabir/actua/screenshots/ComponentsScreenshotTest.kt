package com.azimulkabir.actua.screenshots

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.components.ActuaCardDivider
import com.azimulkabir.actua.ui.components.ActuaFormRow
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.ActuaPrimaryActionBar
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.ActuaSecondaryButton
import com.azimulkabir.actua.ui.components.ActuaSectionCard
import com.azimulkabir.actua.ui.components.ActuaSectionHeader
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.components.RenameDialog
import com.azimulkabir.actua.ui.navigation.BottomTabBar
import com.azimulkabir.actua.ui.navigation.BottomTabBarItem
import com.azimulkabir.actua.ui.navigation.TransactionFab
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaButtonShape
import com.azimulkabir.actua.ui.transactions.TransactionDetailsSheet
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
class ComponentsScreenshotTest(look: ScreenshotLook) {
    @get:Rule val screen = ScreenshotRule(look)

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
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("One", "Two", "Three").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = index == 0, onClick = {},
                            shape = SegmentedButtonDefaults.itemShape(index, 3),
                        ) { Text(label) }
                    }
                }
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

    @Test fun floatingTabBar() = tabBar("tab-bar-floating", regular = false)

    @Test fun regularTabBar() = tabBar("tab-bar-regular", regular = true)

    private fun tabBar(name: String, regular: Boolean) {
        screen.setContent {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Bottom)) {
                TransactionFab(
                    onClick = {}, contentDescription = "Add", backdrop = null,
                    modifier = Modifier.align(Alignment.End).padding(end = 16.dp),
                )
                BottomTabBar(regular = regular, showLabels = true, backdrop = null) {
                    listOf("Home", "Budget", "Accounts", "Manage").forEachIndexed { index, label ->
                        BottomTabBarItem(
                            regular = regular, selected = index == 1, onClick = {},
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
        screen.setContent { RenameDialog("Rename account", "Everyday account", onDismiss = {}, onSave = {}) }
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
