# Insights

Insights is a second view of the Reports tab: ready-made reports worked out on the device, with nothing to set up. Actual's dashboards and custom reports are still there, and the Reports tab shows one or the other.

- **Switch:** Show Insights in the dashboard picker, ⋮ → Show Actual dashboards in Insights, or Manage → Appearance → Reports tab. Actual dashboards is the default.
- **Storage:** the choice is a device setting (`reports_show_insights` in `display_preferences`). It isn't synced, so each device can show a different view.
- **Writes:** none. Insights reads the budget and never changes it, including Actual's `dashboard`, `dashboard_pages` and `custom_reports` tables.

Code: `data/insights/Insights.kt` (the calculations, `InsightsEngine`), `ActuaRepository.insightsData()` (one read of transactions, accounts, categories, this month's budget and schedules) and `ui/reports/insights/InsightsScreen.kt`. Tests: `src/test/.../data/insights/InsightsEngineTest.kt`.

## What counts

Amounts are integer cents. Transactions come from `fetchTransactionsForReports`, the same source as Actual's reports, so split parents and deleted rows are left out.

- **Accounts in scope:** every budget (on-budget) account, or the accounts chosen in the account chip.
- **Spent:** money out in expense categories, net of refunds, for the accounts in scope.
- **Income:** income categories, plus uncategorized money in.
- **Transfers:** a transfer between two accounts in scope counts as neither. A transfer that leaves the scope counts only when it has a category, as a categorized payment into an off-budget loan does. Starting balances never count.
- **Months:** follow the month start setting (Manage → Dates & schedules). Periods, the six months, the 12-month trend, the spending calendar, net worth history and the month-end forecast all use it. Budget pace stays on the budget's calendar month, because budget amounts are stored per calendar month.
- **Last period:** the same span one period earlier. This month to day 19 compares with last month to day 19, Last 3 months with the three months before, and Year to date with last year to the same day.

## Tabs

- **Overview:** this period's cash flow with six months of income and spending, the savings rate and daily average spending against the last period, budget pace and highlights.
  - Budget pace lists budgeted categories this month: overspent first, then everyday ones (three or more payments this month) by how much they've used, then bills.
  - A highlight warns that a category is on pace to go over only for everyday spending, so a bill paid in full early isn't flagged.
  - The other highlights are overspent categories, payments due in the next 7 days, and the category whose spending rose most.
- **Spending:** a donut of the period's spending by category, group, payee, tag or account, with the top five and Other, and the biggest changes against the last period. A tag group is the exact set of `#tags` in the note, so the groups add up to the total. Tapping a row or slice opens its transactions.
- **Trends:** 12 months of spending for one category, or all spending, with this month dashed because it isn't over. Also a calendar of this month's spending by day (tap a day for its income and spending, then the summary for its transactions), and the period's top payees.
- **Net worth:** every open account (plus closed ones with a balance). The line walks back from today's balances by later transactions, so it agrees with the balances shown. The balance forecast adds this month's remaining scheduled transactions to the budget accounts' balance. A transfer between two budget accounts moves nothing. Accounts fold into the groups the Accounts tab uses (or On budget and Off budget when none are grouped), each with its total and share of assets; tap a group to see its accounts.

## Not yet

- Cards can't be customized, and there are no saved Insights reports.
- Report setups don't sync. Syncing them through the budget's `preferences` table, in a format shared with Actuali, is tracked in [#2204](https://github.com/azimul-kabir/actua/issues/2204).
