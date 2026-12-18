package com.cosmos.candelabra.data.repository

import com.cosmos.candelabra.data.local.StockDatabase
import com.cosmos.candelabra.data.model.db.Quote
import com.cosmos.candelabra.util.extension.reorderedWith
import com.cosmos.candelabra.util.extension.sortedByOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StockRepository @Inject constructor(
    private val stockDatabase: StockDatabase,
    private val preferencesRepository: PreferencesRepository
) : BaseRepository() {

    fun getAllQuotes(): Flow<List<Quote>> = stockDatabase.quoteDao().getAllQuotes()

    suspend fun insertQuote(quote: Quote) {
        stockDatabase.quoteDao().insert(quote)
    }

    suspend fun deleteQuote(symbol: String) {
        stockDatabase.quoteDao().deleteQuoteFromSymbol(symbol)
    }

    /**
     * Replace all the quotes, and use the order of the list as the new order.
     */
    suspend fun replaceQuotes(quotes: List<Quote>) {
        stockDatabase.quoteDao().replaceAll(quotes)
        preferencesRepository.setQuotesOrder(quotes.map { it.symbol })
    }

    fun getQuotesOrder(): Flow<List<String>> = preferencesRepository.getQuotesOrder()

    suspend fun reorderQuotes(symbols: List<String>) {
        // Some quotes might not be displayed, so make sure that they keep their position
        val currentOrder = getAllQuotes().first()
            .map { it.symbol }
            .sortedByOrder(getQuotesOrder().first()) { it }
        preferencesRepository.setQuotesOrder(currentOrder.reorderedWith(symbols))
    }
}
