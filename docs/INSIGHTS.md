# Insights

Insights is a second view of the Reports tab: ready-made reports worked out on the device, with nothing to set up, and reports you save yourself. Actual's dashboards and custom reports are still there, and the Reports tab shows one or the other.

- **Switch:** Show Insights in the dashboard picker, ⋮ → Show Actual dashboards in Insights, or Manage → Appearance → Reports tab. Actual dashboards is the default.
- **Storage:** the choice is a device setting (`reports_show_insights` in `display_preferences`). It isn't synced, so each device can show a different view.
- **Writes:** only saved reports, and only when you add, edit, move or delete one. Nothing else in the budget changes, including Actual's `dashboard`, `dashboard_pages` and `custom_reports` tables.

Code: `data/insights/Insights.kt` (the calculations, `InsightsEngine`) and `SavedReports.kt` (the saved report rows), `ActuaRepository.insightsData()` (one read of transactions, accounts, categories, this month's budget and schedules) and `savedInsightsReports()`, and `InsightsScreen.kt` and `SavedReportsTab.kt` in `ui/reports/insights/`. Tests: `InsightsEngineTest.kt` and `SavedReportsTest.kt` in `src/test/.../data/insights/`, and `ActuaRepositorySavedInsightsReportsTest.kt` in `src/androidTest`.

## What counts

Amounts are integer cents. Transactions come from `fetchTransactionsForReports`, the same source as Actual's reports, so split parents and deleted rows are left out.

- **Accounts in scope:** every budget (on-budget) account, or the accounts chosen in the account chip.
- **Spent:** money out in expense categories, net of refunds, for the accounts in scope.
- **Income:** income categories, plus uncategorized money in.
- **Transfers:** a transfer between two accounts in scope counts as neither. A transfer that leaves the scope counts only when it has a category, as a categorized payment into an off-budget loan does. Starting balances never count.
- **Months:** follow the month start setting (Manage → Dates & schedules). Periods, the six months, the 12-month trend, the spending calendar, net worth history and the month-end forecast all use it. Budget pace uses the budget's own month: the calendar month, or the pay period when Budget follows month start day is on.
- **Period:** the arrows and the picker above the chips go back to any month or year (or three months, with Last 3 months on), and Back to current period or a chip returns to now. An earlier period covers whole months and compares with the whole period before it. Net worth and Saved don’t follow it.
- **Last period:** the same span one period earlier. This month to day 19 compares with last month to day 19, Last 3 months with the three months before, and Year to date with last year to the same day. When month start days differ, it still has at least one day and ends before this period starts.

## Tabs

- **Overview:** this period's cash flow with six months of income and spending, the savings rate and daily average spending against the last period, budget pace and highlights.
  - Budget pace lists budgeted categories this month: overspent first, then everyday ones (three or more payments this month) by how much they've used, then bills. A category is over when its balance on the Budget tab is negative, so money carried over from earlier months counts.
  - A highlight warns that a category is on pace to go over only for everyday spending, so a bill paid in full early isn't flagged.
  - For an earlier period, budget pace and the highlights about this month are left out, and an earlier year shows its twelve months.
  - The other highlights are overspent categories, payments due in the next 7 days, and the category whose spending rose most.
- **Spending:** a donut of the period's spending by category, group, payee, tag or account, with the top five and Other, and the biggest changes against the last period. A tag group is the exact set of `#tags` in the note, so the groups add up to the total. Tapping a row or slice opens its transactions. A split shows as the lines counted, and tapping a line opens the whole split.
  - Spending / Income at the top switches the tab to where money came from: the same donut, list and changes for income, with the same grouping. A refund in an expense category counts against spending, not as income.
- **Trends:** 12 months of spending for one category, or all spending, with this month dashed because it isn't over. Also a calendar of this month's spending by day (tap a day for its income and spending, then the summary for its transactions), and the period's top payees. For an earlier period the 12 months and the calendar end with its last month.
- **Net worth:** every open account (plus closed ones with a balance). The line walks back from today's balances by later transactions, so it agrees with the balances shown. The balance forecast adds this month's remaining scheduled transactions to the budget accounts' balance, leaving out any already entered. A transfer between two budget accounts moves nothing. Accounts fold into the groups the Accounts tab uses (or On budget and Off budget when none are grouped), each with its total and share of assets; tap a group to see its accounts.

- **Saved:** your own reports, each one of eight types (cash flow, spending, category trend, spending by day, top payees, net worth, balance forecast or budget pace) with an optional name and its own period, accounts, grouping and categories, as far as the type uses them. Add one with Add report; ⋮ on a report edits, moves or deletes it.

## Saved reports

Saved reports are rows in the budget's synced `preferences` table, so they follow the budget to every device. The format is shared with Actuali: [SHARED_REPORTS_FORMAT.md](SHARED_REPORTS_FORMAT.md). Actuali doesn't read it yet. The period, account and grouping choices on the other tabs stay on the device and reset.

## Your year in money

A full-screen story of up to seven cards about one year: the year at a glance, money in and out, biggest categories, most visited payee, quietest month, net worth, and wins. It is worked out on the device and writes nothing.

- **Opens from:** Overview, for the year being looked at when it has at least three months with income or spending. Home offers last year's from December 20 to January 31, until it is dismissed for that year (`year_in_money`, a device setting that isn't in backups).
- **Figures:** `YearInMoney` in `data/insights/` asks `InsightsEngine` for the year's own period with every budget account, so they match Insights for that year without an account filter, including month start and transfer rules. A year that isn't over runs to today.
- **Left out when there is too little data:** the change from last year needs three months in that year too, a payee needs three purchases, the quietest month needs three whole months with spending, and net worth needs something recorded before the year.
- **Wins:** savings goals (a category's long-term goal) first reached this year, accounts that owed money when the year began and no longer did at its end, and finished budget months with no visible category below zero.
- **Sharing:** makes a PNG of the card in the preview, in the cache, and hands it to the app the user picks. Amounts and the payee's name are hidden until turned on there. Category names and percentages are shown. Hide balances keeps amounts hidden in both.

## Not yet

- The cards on the four ready-made tabs can't be customized.
- A saved report can't be given fixed dates in Actua. One set in another app is shown and kept.
