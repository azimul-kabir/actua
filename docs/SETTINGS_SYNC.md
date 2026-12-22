# Settings sync

A few settings Actua and Actuali both have are stored in Actual's synced `preferences` table, so they follow the budget across devices and between the two apps. Actual ignores ids it doesn't know. See also [ICON_SYNC.md](ICON_SYNC.md).

## Rows

One row per setting, so edits to different settings on different devices converge: `actuali:setting:<key>`, value `"true"` or `"false"` except for `monthStart`.

| Key | Actua | Actuali |
| --- | --- | --- |
| `showHiddenCategories` | Budget display: Show hidden categories | same |
| `showBudgetProgressBars` | Budget display: progress bars | same |
| `showGroupTotals` | Budget display: group totals | same |
| `showBalancePills` | Budget display: balance pills | same |
| `showGoalIcons` | Budget display: goal icons | same |
| `hideIncomeGroup` | Hide income group in Budget | same |
| `showAccountRunningBalance` | Running balance in an account | same |
| `conventionalAmountEntry` | Conventional amount entry | same |
| `monthStart` | Dates & schedules: month start day, working day adjustment and weekend days | not read yet |

`monthStart` holds all three in one value, so two devices never end up with a mix of each other's rule:

```json
{"day":25,"adjustment":"previousWorkingDay","weekend":["fri","sat"]}
```

- `day`: 1 to 31.
- `adjustment`: `none`, `previousWorkingDay` or `nextWorkingDay`.
- `weekend`: any of `mon`, `tue`, `wed`, `thu`, `fri`, `sat`, `sun`, written in that order. Names, because Actua counts weekdays from Monday and Actuali from Sunday.

The holiday list stays on the device: the apps store it differently. Values are compared after parsing, so key order and spacing don't matter.

Not shared: server and login, encryption, app lock, privacy mode, widgets, theme, tab bar and layout, and anything only one app has. Add a key only when both apps have the same setting with the same meaning.

## On the device

The settings are kept per budget (`<key>@<budgetId>` in `display_preferences`; the month start in `home_preferences`), so a change in one budget never reaches another. A budget with no value of its own starts from the older app-wide one.

## Reconciling

Each device keeps the value it last synced per setting (device-bound, per budget). On open, on a budget data change and after a local change:

- no row yet: write this device's value only once it changes here, so opening a budget writes nothing
- a row and no history here: take the row
- only this device changed: write it
- only the row changed: take it
- both changed: this device wins
- a row that isn't valid for its key is ignored and never overwritten

Writes go through the normal synced writer. Unknown keys are left alone.
