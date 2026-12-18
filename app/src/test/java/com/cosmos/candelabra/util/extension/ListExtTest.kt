package com.cosmos.candelabra.util.extension

import org.junit.Assert.assertEquals
import org.junit.Test

class ListExtTest {

    private val symbols = listOf("AAPL", "GOOG", "TSLA", "MSFT")

    @Test
    fun sortedByOrder_withoutOrder_keepsOriginalOrder() {
        assertEquals(symbols, symbols.sortedByOrder(emptyList()) { it })
    }

    @Test
    fun sortedByOrder_putsUnknownSymbolsLast() {
        assertEquals(
            listOf("MSFT", "GOOG", "AAPL", "TSLA"),
            symbols.sortedByOrder(listOf("MSFT", "REMOVED", "GOOG")) { it }
        )
    }

    @Test
    fun reorderedWith_appliesNewOrder() {
        val newOrder = listOf("TSLA", "MSFT", "AAPL", "GOOG")
        assertEquals(newOrder, symbols.reorderedWith(newOrder))
    }

    @Test
    fun reorderedWith_keepsPositionOfMissingSymbols() {
        assertEquals(
            listOf("MSFT", "GOOG", "AAPL", "TSLA"),
            symbols.reorderedWith(listOf("MSFT", "AAPL", "TSLA"))
        )
    }
}
