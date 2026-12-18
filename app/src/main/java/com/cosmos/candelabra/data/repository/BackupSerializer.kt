package com.cosmos.candelabra.data.repository

import com.cosmos.candelabra.data.model.backup.Backup
import com.cosmos.candelabra.data.model.backup.BackupQuote
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import okio.BufferedSink
import okio.BufferedSource
import java.util.Locale
import javax.inject.Inject

class BackupSerializer @Inject constructor(moshi: Moshi) {

    private val adapter = moshi.adapter(Backup::class.java).indent("  ")

    fun write(sink: BufferedSink, backup: Backup) {
        adapter.toJson(sink, backup)
    }

    /**
     * @throws java.io.IOException if the source cannot be read or is not JSON
     * @throws JsonDataException if the source is not a supported backup
     */
    fun read(source: BufferedSource): Backup {
        val backup = adapter.fromJson(source) ?: throw JsonDataException("Empty backup")

        if (backup.version !in 1..Backup.VERSION) {
            throw JsonDataException("Unsupported version ${backup.version}")
        }
        if (!backup.quotes.all { it.isValid() }) {
            throw JsonDataException("Invalid symbol")
        }

        // Symbols are case insensitive in the database
        return backup.copy(quotes = backup.quotes.distinctBy { it.symbol.uppercase(Locale.ROOT) })
    }

    // Lists of symbols are comma-separated
    private fun BackupQuote.isValid(): Boolean = symbol.isNotBlank() && ',' !in symbol
}
