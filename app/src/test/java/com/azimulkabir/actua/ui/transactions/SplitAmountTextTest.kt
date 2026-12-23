package com.azimulkabir.actua.ui.transactions

import com.azimulkabir.actua.ui.components.CurrencyDisplay
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitAmountTextTest {
    @After fun resetCurrencyDisplay() {
        CurrencyDisplay.decimalPlaces = 2
        CurrencyDisplay.symbolAfterAmount = false
        CurrencyDisplay.spaceBetweenAmountAndSymbol = false
    }

    @Test
    fun activeBlankAmountShowsZero() {
        assertEquals("0.00", splitAmountText("", active = true, conventionalAmountEntry = false, currencySymbol = "", emptyLabel = "Add amount"))
        assertEquals("৳0.00", splitAmountText("", active = true, conventionalAmountEntry = false, currencySymbol = "৳", emptyLabel = "Add amount"))
    }

    @Test
    fun activeBlankAmountHasNoCentsInACurrencyWithoutDecimals() {
        CurrencyDisplay.decimalPlaces = 0

        assertEquals("0", splitAmountText("", active = true, conventionalAmountEntry = false, currencySymbol = "", emptyLabel = "Add amount"))
    }

    @Test
    fun activeBlankAmountHasNoCentsInConventionalEntry() {
        assertEquals(
            "0",
            splitAmountText("", active = true, conventionalAmountEntry = true, currencySymbol = "", emptyLabel = "Add amount"),
        )
    }

    @Test
    fun inactiveBlankAmountShowsTheEmptyLabel() {
        assertEquals("Add amount", splitAmountText("", active = false, conventionalAmountEntry = false, currencySymbol = "৳", emptyLabel = "Add amount"))
    }

    @Test
    fun enteredAmountReadsTheSameWhetherOrNotItIsActive() {
        assertEquals("৳12.34", splitAmountText("12.34", active = true, conventionalAmountEntry = false, currencySymbol = "৳", emptyLabel = "Add amount"))
        assertEquals("৳12.34", splitAmountText("12.34", active = false, conventionalAmountEntry = false, currencySymbol = "৳", emptyLabel = "Add amount"))
    }

    @Test
    fun enteredAmountKeepsTheSymbolPlacement() {
        CurrencyDisplay.symbolAfterAmount = true
        CurrencyDisplay.spaceBetweenAmountAndSymbol = true

        assertEquals("12.34\u202F€", splitAmountText("12.34", active = true, conventionalAmountEntry = false, currencySymbol = "€", emptyLabel = "Add amount"))
    }
}
