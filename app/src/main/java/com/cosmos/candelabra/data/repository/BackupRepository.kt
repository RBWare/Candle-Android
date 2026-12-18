package com.cosmos.candelabra.data.repository

import android.content.Context
import android.net.Uri
import com.cosmos.candelabra.data.model.backup.Backup
import com.cosmos.candelabra.data.model.backup.BackupQuote
import com.cosmos.candelabra.data.model.db.Quote
import com.cosmos.candelabra.data.model.preferences.UiPreferences.NightMode
import com.cosmos.candelabra.di.DispatchersModule.IoDispatcher
import com.cosmos.candelabra.util.extension.sortedByOrder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okio.buffer
import okio.sink
import okio.source
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stockRepository: StockRepository,
    private val preferencesRepository: PreferencesRepository,
    private val backupSerializer: BackupSerializer,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {

    suspend fun exportTo(uri: Uri) = withContext(ioDispatcher) {
        val nightMode = preferencesRepository.getNightMode().first()
        val quotes = stockRepository.getAllQuotes().first()
            .sortedByOrder(stockRepository.getQuotesOrder().first()) { it.symbol }

        val backup = Backup(
            Backup.VERSION,
            NightMode.values().find { it.mode == nightMode }?.name,
            quotes.map { BackupQuote(it.symbol, it.name, it.currency) }
        )

        // Truncate the file, as the user might have chosen to overwrite a longer one
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Cannot open $uri")
        stream.sink().buffer().use { backupSerializer.write(it, backup) }
    }

    suspend fun read(uri: Uri): Backup = withContext(ioDispatcher) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open $uri")
        stream.source().buffer().use { backupSerializer.read(it) }
    }

    /**
     * Replace the current data with the content of the backup.
     *
     * @return the imported night mode, or null if the backup does not contain a known one
     */
    suspend fun restore(backup: Backup): Int? {
        // Prices are not part of the backup, they are fetched when the quotes are displayed
        stockRepository.replaceQuotes(
            backup.quotes.map { Quote(it.symbol, it.name, it.currency, 0.0, 0.0, 0.0, 0.0) }
        )

        val nightMode = NightMode.values().find { it.name == backup.theme }?.mode
        nightMode?.let { preferencesRepository.setNightMode(it) }
        return nightMode
    }
}
