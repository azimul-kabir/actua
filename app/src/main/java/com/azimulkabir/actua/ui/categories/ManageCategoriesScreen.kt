package com.azimulkabir.actua.ui.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.ui.navigation.floatingBarClearance
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.budget.CategoryDeletePlan
import com.azimulkabir.actua.data.budget.CategoryDragReorder
import com.azimulkabir.actua.data.budget.CategoryReorderPlanner
import com.azimulkabir.actua.data.budget.model.ActualCategory
import com.azimulkabir.actua.data.budget.model.ActualCategoryGroup
import com.azimulkabir.actua.ui.components.ActuaGroupedItem
import com.azimulkabir.actua.ui.components.ActuaScreenHeader
import com.azimulkabir.actua.ui.components.GroupPosition
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.components.MoveCategoryDialog
import com.azimulkabir.actua.ui.components.NewCategoryDialog
import com.azimulkabir.actua.ui.components.RenameDialog
import com.azimulkabir.actua.ui.components.dragReorderHandle
import com.azimulkabir.actua.ui.components.CategoryIconLabel
import com.azimulkabir.actua.ui.components.EditCategoryDialog
import com.azimulkabir.actua.ui.components.EditCategoryIconSheet
import com.azimulkabir.actua.ui.components.LocalCategoryIconEditor
import com.azimulkabir.actua.ui.components.LocalCategoryEmojis
import com.azimulkabir.actua.data.preferences.reservesCategoryIconSlot

private sealed interface ManageRow {
    data class GroupHeader(val group: ActualCategoryGroup) : ManageRow
    data class CategoryItem(val groupId: String, val category: ActualCategory) : ManageRow
}

private fun flatten(groups: List<ActualCategoryGroup>): List<ManageRow> = groups.flatMap { group ->
    listOf(ManageRow.GroupHeader(group)) + group.categories.map { ManageRow.CategoryItem(group.id, it) }
}

@Composable
fun ManageCategoriesScreen(
    groups: List<ActualCategoryGroup>,
    onBack: () -> Unit,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onSetGroupHidden: (String, Boolean) -> Unit,
    onCreateCategory: (String, String) -> Unit,
    onRenameCategory: (String, String, String) -> Unit,
    onSetCategoryHidden: (String, String, Boolean) -> Unit,
    onDeleteCategory: (group: String, category: String, transferToId: String?) -> Unit,
    /** What deleting a category needs ([CategoryDeletePlan]); null when it can't be determined. */
    loadCategoryDeletePlan: suspend (group: String, category: String) -> CategoryDeletePlan?,
    onDeleteGroup: (group: ActualCategoryGroup, targetGroupId: String) -> Unit = { _, _ -> },
    onSortCategories: (groupId: String, descending: Boolean) -> Unit = { _, _ -> },
    onMoveCategory: (CategoryReorderPlanner.CategoryMove) -> Boolean,
    /** Optional handler for a Move to group selection without a local preview; falls back to [onMoveCategory]. */
    onMoveCategoryToGroup: ((CategoryReorderPlanner.CategoryMove) -> Unit)? = null,
    modifier: Modifier = Modifier,
    onMoveGroup: (CategoryReorderPlanner.GroupMove) -> Boolean,
) {
    val listState = rememberLazyListState()
    var editingGroupOrder by rememberSaveable { mutableStateOf(false) }
    if (editingGroupOrder) {
        CategoryOrderList(groups, onDone = { editingGroupOrder = false }, modifier, onMoveGroup = onMoveGroup)
        return
    }

    var preview by remember(groups) { mutableStateOf<List<ActualCategoryGroup>?>(null) }
    val localGroups = preview ?: groups
    val (drag, moveDrag) = rememberCategoryOrderDrag(listState) { key, direction ->
        preview?.let { CategoryDragReorder.step(it, key.removePrefix("category:"), direction) }?.let {
            preview = it
            true
        } ?: false
    }

    var renamingGroup by remember { mutableStateOf<ActualCategoryGroup?>(null) }
    var editingCategoryIconId by remember { mutableStateOf<String?>(null) }
    val showCategoryIcons = LocalCategoryIconEditor.current?.showIcons == true
    var renamingCategory by remember { mutableStateOf<Pair<ActualCategoryGroup, ActualCategory>?>(null) }
    var addingCategoryTo by remember { mutableStateOf<ActualCategoryGroup?>(null) }
    var addingGroup by remember { mutableStateOf(false) }
    var movingCategory by remember { mutableStateOf<Pair<ActualCategoryGroup, ActualCategory>?>(null) }
    var deletingCategory by remember { mutableStateOf<Pair<ActualCategoryGroup, ActualCategory>?>(null) }
    var deletingGroup by remember { mutableStateOf<ActualCategoryGroup?>(null) }

    val rows = remember(localGroups) { flatten(localGroups) }
    val categoryEmojis = LocalCategoryEmojis.current
    val reserveCategoryIconSlot = remember(categoryEmojis, localGroups) {
        reservesCategoryIconSlot(categoryEmojis, localGroups.asSequence()
            .flatMap { group -> group.categories.asSequence().map { it.id } })
    }

    fun onDragFinished(id: String, commit: Boolean) {
        if (!drag.end("category:$id")) return
        val result = preview
        preview = null
        if (commit && result != null && CategoryDragReorder.hasMoved(groups, result, id)) {
            CategoryDragReorder.finalMove(result, id)?.let(onMoveCategory)
        }
    }

    fun stepByButton(id: String, direction: Int) {
        if (drag.key != null) return
        val stepped = CategoryDragReorder.step(groups, id, direction) ?: return
        CategoryDragReorder.finalMove(stepped, id)?.let(onMoveCategory)
    }

    Column(modifier.fillMaxSize()) {
        ActuaScreenHeader(title = stringResource(R.string.budget_manage_categories), onBack = onBack) {
            IconButton(onClick = { editingGroupOrder = true }) {
                Icon(Icons.Outlined.SwapVert, contentDescription = stringResource(R.string.category_order_groups))
            }
            IconButton(onClick = { addingGroup = true }) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.categories_add_group))
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = floatingBarClearance() + Spacing.xl),
        ) {
            if (localGroups.isEmpty() || localGroups.all { it.categories.isEmpty() }) {
                item(key = "empty-categories-hint") {
                    Text(
                        stringResource(
                            if (localGroups.isEmpty()) R.string.categories_no_groups else R.string.categories_no_categories,
                        ),
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(rows.size, key = { index ->
                when (val row = rows[index]) {
                    is ManageRow.GroupHeader -> "group:${row.group.id}"
                    is ManageRow.CategoryItem -> "category:${row.category.id}"
                }
            }) { index ->
                when (val row = rows[index]) {
                    is ManageRow.GroupHeader -> GroupManageRow(
                        group = row.group,
                        onRename = { renamingGroup = row.group },
                        onAddCategory = { addingCategoryTo = row.group },
                        onToggleHidden = { onSetGroupHidden(row.group.name, !row.group.hidden) },
                        onSort = { descending -> onSortCategories(row.group.id, descending) },
                        onDelete = { deletingGroup = row.group },
                    )
                    is ManageRow.CategoryItem -> {
                        val group = localGroups.first { it.id == row.groupId }
                        val category = row.category
                        val key = "category:${category.id}"
                        val indexInGroup = group.categories.indexOfFirst { it.id == category.id }
                        ActuaGroupedItem(
                            position = GroupPosition.of(indexInGroup.coerceAtLeast(0), group.categories.size.coerceAtLeast(1)),
                            modifier = with(drag) { itemModifier(key) },
                        ) {
                            val itemContainer = LocalPinnableContainer.current
                            CategoryManageRow(
                                category = category,
                                emoji = categoryEmojis[category.id],
                                reserveIconSlot = reserveCategoryIconSlot,
                                isFirstInGroup = indexInGroup == 0,
                                isLastInGroup = indexInGroup == group.categories.lastIndex,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(CategoryOrderRowHeight),
                                onDragStart = { if (drag.start(key, itemContainer)) preview = groups },
                                onDrag = { moveDrag(key, it) },
                                onDragEnd = { onDragFinished(category.id, commit = true) },
                                onDragCancel = { onDragFinished(category.id, commit = false) },
                                onMoveUp = { stepByButton(category.id, -1) },
                                onMoveDown = { stepByButton(category.id, +1) },
                                onRename = { renamingCategory = group to category },
                                onEditIcon = if (showCategoryIcons) ({ editingCategoryIconId = category.id }) else null,
                                onMoveToGroup = { movingCategory = group to category },
                                onToggleHidden = { onSetCategoryHidden(group.name, category.name, !category.hidden) },
                                onDelete = { deletingCategory = group to category },
                            )
                        }
                    }
                }
            }
        }
    }

    editingCategoryIconId?.let { EditCategoryIconSheet(it) { editingCategoryIconId = null } }
    renamingGroup?.let { group ->
        RenameDialog(
            title = stringResource(R.string.budget_rename_group),
            currentName = group.name,
            onDismiss = { renamingGroup = null },
            onSave = { name -> onRenameGroup(group.name, name); renamingGroup = null },
        )
    }
    renamingCategory?.let { (group, category) ->
        EditCategoryDialog(
            title = stringResource(R.string.budget_rename_category),
            categoryId = category.id,
            currentName = category.name,
            onDismiss = { renamingCategory = null },
            onRename = { name -> onRenameCategory(group.name, category.name, name); renamingCategory = null },
        )
    }
    addingCategoryTo?.let { group ->
        NewCategoryDialog(
            groups = listOf(group.name),
            onDismiss = { addingCategoryTo = null },
            onSave = { groupName, name -> onCreateCategory(groupName, name); addingCategoryTo = null },
        )
    }
    if (addingGroup) {
        RenameDialog(
            title = stringResource(R.string.categories_new_group),
            currentName = "",
            onDismiss = { addingGroup = false },
            onSave = { name -> onCreateGroup(name); addingGroup = false },
        )
    }
    movingCategory?.let { (group, category) ->
        MoveCategoryDialog(
            categoryName = category.name,
            groups = localGroups.filterNot { it.isIncome }.map { it.name },
            currentGroup = group.name,
            onDismiss = { movingCategory = null },
            onMove = { targetGroupName ->
                val targetGroup = localGroups.first { it.name == targetGroupName }
                val move = CategoryReorderPlanner.CategoryMove(category.id, targetGroup.id, null)
                onMoveCategoryToGroup?.invoke(move) ?: onMoveCategory(move)
                movingCategory = null
            },
        )
    }
    deletingCategory?.let { (group, category) ->
        CategoryDeleteDialog(
            categoryName = category.name,
            loadPlan = { loadCategoryDeletePlan(group.name, category.name) },
            onDismiss = { deletingCategory = null },
            onDelete = { transferToId ->
                onDeleteCategory(group.name, category.name, transferToId)
                deletingCategory = null
            },
        )
    }
    deletingGroup?.let { group ->
        CategoryGroupDeleteDialog(
            group = group,
            targetGroups = localGroups.filterNot { it.isIncome || it.id == group.id },
            onDismiss = { deletingGroup = null },
            onDelete = { targetGroupId ->
                onDeleteGroup(group, targetGroupId)
                deletingGroup = null
            },
        )
    }
}

@Composable
private fun GroupManageRow(
    group: ActualCategoryGroup,
    onRename: () -> Unit,
    onAddCategory: () -> Unit,
    onToggleHidden: () -> Unit,
    onSort: (descending: Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    // A section label above the group's card, the same height as a category row so drag
    // reordering steps stay one row per move.
    Row(
        Modifier.fillMaxWidth().height(CategoryOrderRowHeight)
            .padding(start = Spacing.screenHorizontal + Spacing.xs, end = Spacing.screenHorizontal - Spacing.sm),
        verticalAlignment = Alignment.Bottom,
    ) {
        Row(Modifier.weight(1f).padding(bottom = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Text(
                group.name,
                style = MaterialTheme.typography.labelLarge,
                color = if (group.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (group.hidden) {
                Icon(Icons.Outlined.VisibilityOff, stringResource(R.string.categories_hidden_group),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.sm).size(16.dp))
            }
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.categories_group_options, group.name)) }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.fs_rename)) }, onClick = { menuExpanded = false; onRename() })
                DropdownMenuItem(text = { Text(stringResource(R.string.categories_add_category)) }, onClick = { menuExpanded = false; onAddCategory() })
                if (group.categories.size > 1) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.categories_sort_ascending)) }, onClick = { menuExpanded = false; onSort(false) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.categories_sort_descending)) }, onClick = { menuExpanded = false; onSort(true) })
                }
                if (!group.isIncome) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (group.hidden) R.string.budget_unhide_group else R.string.budget_hide_group)) },
                        onClick = { menuExpanded = false; onToggleHidden() },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.categories_delete_group)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                        onClick = { menuExpanded = false; onDelete() },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryManageRow(
    category: ActualCategory,
    emoji: String?,
    reserveIconSlot: Boolean,
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRename: () -> Unit,
    onEditIcon: (() -> Unit)?,
    onMoveToGroup: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(modifier.padding(start = Spacing.xs, end = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.DragHandle,
            contentDescription = stringResource(R.string.categories_drag, category.name),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(48.dp)
                .dragReorderHandle(
                    key = category.id,
                    onDragStart = onDragStart,
                    onDrag = onDrag,
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragCancel,
                )
                .padding(12.dp),
        )
        CategoryIconLabel(
            category.name,
            emoji = emoji,
            reserveSlot = reserveIconSlot,
            style = MaterialTheme.typography.bodyLarge,
            overflow = TextOverflow.Ellipsis,
            color = if (category.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
                .combinedClickable(onClick = onRename, onLongClick = if (onEditIcon != null) ({ menuExpanded = true }) else onRename)
                .padding(start = 8.dp),
        )
        if (category.hidden) {
            Icon(Icons.Outlined.VisibilityOff, stringResource(R.string.categories_hidden_category),
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.categories_category_options, category.name)) }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                if (onEditIcon != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.category_icon)) },
                        onClick = { menuExpanded = false; onEditIcon() },
                    )
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.fs_rename)) }, onClick = { menuExpanded = false; onRename() })
                DropdownMenuItem(text = { Text(stringResource(R.string.categories_move_to_group)) }, onClick = { menuExpanded = false; onMoveToGroup() })
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.categories_move_up)) },
                    enabled = !isFirstInGroup,
                    onClick = { menuExpanded = false; onMoveUp() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.categories_move_down)) },
                    enabled = !isLastInGroup,
                    onClick = { menuExpanded = false; onMoveDown() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(if (category.hidden) R.string.budget_unhide_category else R.string.budget_hide_category)) },
                    leadingIcon = { Icon(if (category.hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, null) },
                    onClick = { menuExpanded = false; onToggleHidden() },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_delete)) },
                    leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                    onClick = { menuExpanded = false; onDelete() },
                )
            }
        }
    }
}
