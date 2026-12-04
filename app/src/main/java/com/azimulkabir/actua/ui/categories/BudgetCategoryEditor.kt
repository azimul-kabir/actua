package com.azimulkabir.actua.ui.categories

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.budget.CategoryDeletePlan
import com.azimulkabir.actua.data.budget.CategoryReorderPlanner
import com.azimulkabir.actua.data.budget.model.ActualCategory
import com.azimulkabir.actua.data.budget.model.ActualCategoryGroup
import com.azimulkabir.actua.ui.components.EditCategoryDialog
import com.azimulkabir.actua.ui.components.EditCategoryIconSheet
import com.azimulkabir.actua.ui.components.LocalCategoryIconEditor
import com.azimulkabir.actua.ui.components.NewCategoryDialog
import com.azimulkabir.actua.ui.components.RenameDialog

@Composable
internal fun BudgetCategoryEditor(
    groups: List<ActualCategoryGroup>,
    onDone: () -> Unit,
    extraBottomPadding: Dp,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onSetGroupHidden: (String, Boolean) -> Unit,
    onCreateCategory: (String, String) -> Unit,
    onRenameCategory: (String, String, String) -> Unit,
    onSetCategoryHidden: (String, String, Boolean) -> Unit,
    onDeleteCategory: (group: String, category: String, transferToId: String?) -> Unit,
    loadCategoryDeletePlan: suspend (group: String, category: String) -> CategoryDeletePlan?,
    onDeleteGroup: (group: ActualCategoryGroup, targetGroupId: String) -> Unit,
    onSortCategories: (groupId: String, descending: Boolean) -> Unit,
    onMoveCategory: (CategoryReorderPlanner.CategoryMove) -> Boolean,
    onMoveGroup: (CategoryReorderPlanner.GroupMove) -> Boolean,
    modifier: Modifier = Modifier,
) {
    var renamingGroup by remember { mutableStateOf<ActualCategoryGroup?>(null) }
    var editingCategoryIconId by remember { mutableStateOf<String?>(null) }
    val showCategoryIcons = LocalCategoryIconEditor.current?.showIcons == true
    var renamingCategory by remember { mutableStateOf<Pair<ActualCategoryGroup, ActualCategory>?>(null) }
    var addingCategoryTo by remember { mutableStateOf<ActualCategoryGroup?>(null) }
    var addingGroup by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<Pair<ActualCategoryGroup, ActualCategory>?>(null) }
    var deletingGroup by remember { mutableStateOf<ActualCategoryGroup?>(null) }

    CategoryOrderList(
        groups = groups,
        onDone = onDone,
        modifier = modifier,
        onMoveCategory = onMoveCategory,
        onMoveGroup = onMoveGroup,
        extraBottomPadding = extraBottomPadding,
        onAddGroup = { addingGroup = true },
        groupActions = { group, enabled ->
            GroupActionMenu(
                group = group,
                enabled = enabled,
                onRename = { renamingGroup = group },
                onAddCategory = { addingCategoryTo = group },
                onToggleHidden = { onSetGroupHidden(group.name, !group.hidden) },
                onSort = { descending -> onSortCategories(group.id, descending) },
                onDelete = { deletingGroup = group },
            )
        },
        categoryActions = { group, category, enabled, onMoveToGroup ->
            CategoryActionMenu(
                category = category,
                enabled = enabled,
                onRename = { renamingCategory = group to category },
                onEditIcon = if (showCategoryIcons) ({ editingCategoryIconId = category.id }) else null,
                onMoveToGroup = onMoveToGroup,
                onToggleHidden = { onSetCategoryHidden(group.name, category.name, !category.hidden) },
                onDelete = { deletingCategory = group to category },
            )
        },
    )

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
            targetGroups = groups.filterNot { it.isIncome || it.id == group.id },
            onDismiss = { deletingGroup = null },
            onDelete = { targetGroupId ->
                onDeleteGroup(group, targetGroupId)
                deletingGroup = null
            },
        )
    }
}

@Composable
private fun GroupActionMenu(
    group: ActualCategoryGroup,
    enabled: Boolean,
    onRename: () -> Unit,
    onAddCategory: () -> Unit,
    onToggleHidden: () -> Unit,
    onSort: (descending: Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(enabled = enabled, onClick = { menuExpanded = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.categories_group_options, group.name)) }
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

@Composable
private fun CategoryActionMenu(
    category: ActualCategory,
    enabled: Boolean,
    onRename: () -> Unit,
    onEditIcon: (() -> Unit)?,
    onMoveToGroup: (() -> Unit)?,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(enabled = enabled, onClick = { menuExpanded = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.categories_category_options, category.name)) }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (onEditIcon != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.category_icon)) },
                    onClick = { menuExpanded = false; onEditIcon() },
                )
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.fs_rename)) }, onClick = { menuExpanded = false; onRename() })
            if (onMoveToGroup != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.categories_move_to_group)) },
                    onClick = { menuExpanded = false; onMoveToGroup() },
                )
            }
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
