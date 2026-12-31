package com.azimulkabir.actua.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.model.Type
import com.azimulkabir.actua.ui.components.rememberActuaHaptics
import com.azimulkabir.actua.ui.theme.MotionSpeed
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isFlatLayout
import kotlin.math.roundToInt

/** Material's floating button size, which is also what the floating toolbar gives the button beside it. */
private val AddButtonSize = 56.dp
/** The room Material's menu keeps around its button, which has to be taken off to land on the real one. */
private val MenuPadding = 16.dp
private const val ScrimAlpha = 0.4f

/** The + button's menu in Expressive: whether it is open, where its button is, and what it asked other screens to do. */
@Stable
internal class AddMenuState {
    var open by mutableStateOf(false)
        private set
    /** The + button in root coordinates; the menu opens from there. */
    var button by mutableStateOf(Rect.Zero)
    /** Set until the editor has opened its receipt scan. */
    var scanRequested by mutableStateOf(false)
    /** What the user said after "Say it", until the editor has read it. */
    var spokenText by mutableStateOf<String?>(null)
    /** Set until the Accounts screen has opened its New account form. */
    var newAccountRequested by mutableStateOf(false)

    fun show() { open = true }
    fun dismiss() { open = false }
}

@Composable
internal fun rememberAddMenuState(): AddMenuState = remember { AddMenuState() }

/** The Expressive + button. A tap opens [menu]; holding it goes straight to a new expense through [onQuickAdd]. */
@Composable
internal fun ExpressiveAddButton(menu: AddMenuState, onQuickAdd: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberActuaHaptics()
    val label = stringResource(R.string.transaction_add)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        if (pressed) 24.dp else 16.dp, actuaMotion().spatial(0, MotionSpeed.Fast), label = "addButtonCorner",
    )
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .size(AddButtonSize)
            .testTag("transactionFab")
            .onGloballyPositioned { menu.button = it.boundsInRoot() }
            // The open menu draws the button itself, above the dimmed page.
            .alpha(if (menu.open) 0f else 1f)
            .shadow(if (isFlatLayout()) 0.dp else 6.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.add_menu_quick_expense),
                onLongClick = { haptics.pickUp(); onQuickAdd() },
                hapticFeedbackEnabled = false,
                onClick = menu::show,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
    }
}

/**
 * The open menu, drawn over the whole screen with everything behind it dimmed. Tapping outside or going back closes
 * it. [onAdd] opens the editor for a kind of transaction; [canScan], [canAddAccount] and [onCheckPrice] add their own
 * items.
 */
@Composable
internal fun AddMenuOverlay(
    menu: AddMenuState,
    canScan: Boolean,
    canAddAccount: Boolean,
    onAdd: (Type) -> Unit,
    onCheckPrice: (() -> Unit)? = null,
) {
    if (!menu.open) return
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { expanded = true }
    val close = { expanded = false }
    BackHandler(onBack = close)
    val dim by animateFloatAsState(
        targetValue = if (expanded) ScrimAlpha else 0f,
        // The slowest of the menu's own animations, so it is gone by the time this ends.
        animationSpec = actuaMotion().effects(0, MotionSpeed.Slow),
        label = "addMenuDim",
        finishedListener = { if (!expanded) menu.dismiss() },
    )
    // The editor takes the whole screen, so the menu leaves at once instead of closing on top of it.
    fun add(type: Type, scan: Boolean = false) {
        menu.dismiss()
        onAdd(type)
        menu.scanRequested = scan
    }
    val scrimColor = MaterialTheme.colorScheme.scrim
    val title = stringResource(R.string.transaction_add)
    var overlay by remember { mutableStateOf(Rect.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .testTag("addMenu")
            .semantics { paneTitle = title }
            .onGloballyPositioned { overlay = it.boundsInRoot() }
            .drawBehind { drawRect(scrimColor.copy(alpha = dim.coerceIn(0f, 1f))) }
            .pointerInput(Unit) { detectTapGestures { close() } },
    ) {
        if (overlay.width <= 0f) return@Box
        val onLeft = menu.button.center.x - overlay.left < overlay.width / 2
        val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
        FloatingActionButtonMenu(
            expanded = expanded,
            horizontalAlignment = if (onLeft) AbsoluteAlignment.Left else AbsoluteAlignment.Right,
            button = { AddMenuButton(expanded, onClick = { expanded = !expanded }) },
            modifier = Modifier.layout { measurable, constraints ->
                val padding = MenuPadding.roundToPx()
                val left = (menu.button.left - overlay.left).roundToInt() - padding
                val right = (menu.button.right - overlay.left).roundToInt() + padding
                val bottom = (menu.button.bottom - overlay.top).roundToInt() + padding
                val placeable = measurable.measure(
                    Constraints(
                        maxWidth = (if (onLeft) constraints.maxWidth - left else right).coerceAtLeast(0),
                        maxHeight = (bottom - statusBar).coerceAtLeast(0),
                    ),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(if (onLeft) left else right - placeable.width, bottom - placeable.height)
                }
            },
        ) {
            if (canAddAccount) {
                FloatingActionButtonMenuItem(
                    onClick = { close(); menu.newAccountRequested = true },
                    text = { Text(stringResource(R.string.add_menu_new_account)) },
                    icon = { AddMenuIcon(Icons.Outlined.CreditCard) },
                )
            }
            if (onCheckPrice != null) {
                FloatingActionButtonMenuItem(
                    onClick = { menu.dismiss(); onCheckPrice() },
                    text = { Text(stringResource(R.string.purchase_menu)) },
                    icon = { AddMenuIcon(Icons.Outlined.Sell) },
                )
            }
            if (canScan) {
                FloatingActionButtonMenuItem(
                    onClick = { add(Type.EXPENSE, scan = true) },
                    text = { Text(stringResource(R.string.scan_receipt)) },
                    icon = { AddMenuIcon(Icons.Outlined.CameraAlt) },
                )
            }
            FloatingActionButtonMenuItem(
                onClick = { add(Type.TRANSFER) },
                text = { Text(stringResource(R.string.transaction_type_transfer)) },
                icon = { AddMenuIcon(Icons.Outlined.SwapHoriz) },
            )
            FloatingActionButtonMenuItem(
                onClick = { add(Type.INCOME) },
                text = { Text(stringResource(R.string.transaction_type_income)) },
                icon = { AddMenuIcon(Icons.Outlined.ArrowDownward) },
            )
            FloatingActionButtonMenuItem(
                onClick = { add(Type.EXPENSE) },
                text = { Text(stringResource(R.string.transaction_type_expense)) },
                icon = { AddMenuIcon(Icons.Outlined.ArrowUpward) },
            )
        }
    }
}

@Composable
private fun AddMenuIcon(icon: ImageVector) = Icon(icon, contentDescription = null)

/** The + while its menu is open: it turns into a round close button. */
@Composable
private fun AddMenuButton(expanded: Boolean, onClick: () -> Unit) {
    val label = stringResource(if (expanded) R.string.add_menu_close else R.string.transaction_add)
    val primary = MaterialTheme.colorScheme.primary
    ToggleFloatingActionButton(
        checked = expanded,
        onCheckedChange = { onClick() },
        modifier = Modifier.testTag("addMenuButton").semantics { contentDescription = label },
        containerColor = { primary },
        containerSize = ToggleFloatingActionButtonDefaults.containerSize(AddButtonSize, AddButtonSize),
        containerCornerRadius = ToggleFloatingActionButtonDefaults.containerCornerRadius(16.dp, AddButtonSize / 2),
    ) {
        Icon(
            Icons.Outlined.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.graphicsLayer { rotationZ = 45f * checkedProgress },
        )
    }
}
