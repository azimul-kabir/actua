package com.azimulkabir.actua.data.rules

/**
 * The type a rule's "set type" action gives a transaction. The type isn't stored: the amount's sign
 * decides it. Actual rejects a rule with an action op or field it doesn't know, so the action is an
 * ordinary `set amount` with a formula both apps run.
 */
enum class RuleTransactionType(val formula: String) {
    INCOME("=ABS(amount)"),
    EXPENSE("=-ABS(amount)"),
    ;

    fun action() = Rule.Action(
        "set", "amount", RuleValue.Number(0.0), mapOf(FORMULA to RuleValue.Text(formula)),
    )

    companion object {
        private const val FORMULA = "formula"

        /** The type [action] sets, or null when it is any other action, including one for a split line. */
        fun of(action: Rule.Action): RuleTransactionType? {
            if (action.op != "set" || action.field != "amount") return null
            if ((action.options["splitIndex"]?.number ?: 0.0) != 0.0) return null
            val formula = action.options[FORMULA]?.text?.filterNot(Char::isWhitespace) ?: return null
            return entries.firstOrNull { it.formula.equals(formula, ignoreCase = true) }
        }
    }
}
