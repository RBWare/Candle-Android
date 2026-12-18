package com.cosmos.candelabra.data.repository

import com.cosmos.candelabra.data.model.backup.Backup
import com.cosmos.candelabra.data.model.backup.BackupQuote
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class BackupSerializerTest {

    private val serializer = BackupSerializer(Moshi.Builder().build())

    private fun read(json: String): Backup = serializer.read(Buffer().writeUtf8(json))

    private fun quote(symbol: String) = """{"symbol":"$symbol","name":"Name","currency":"USD"}"""

    @Test
    fun writeThenRead_keepsDataAndOrder() {
        val backup = Backup(
            Backup.VERSION,
            "DARK",
            listOf(
                BackupQuote("^GSPC", "S&P 500", "USD"),
                BackupQuote("AAPL", "Apple \"Inc.\"", "USD"),
                BackupQuote("MC.PA", "LVMH Moët", "EUR")
            )
        )
        val buffer = Buffer()
        serializer.write(buffer, backup)

        assertEquals(backup, serializer.read(buffer))
    }

    @Test
    fun read_withoutTheme_isAccepted() {
        val backup = read("""{"version":1,"quotes":[]}""")
        assertEquals(Backup(1, null, emptyList()), backup)
    }

    @Test
    fun read_removesDuplicatedSymbols() {
        val backup = read("""{"version":1,"quotes":[${quote("AAPL")},${quote("aapl")}]}""")
        assertEquals(listOf("AAPL"), backup.quotes.map { it.symbol })
    }

    @Test
    fun read_rejectsOtherFiles() {
        assertThrows(IOException::class.java) { read("") }
        assertThrows(IOException::class.java) { read("not a backup") }
        assertThrows(JsonDataException::class.java) { read("[]") }
        assertThrows(JsonDataException::class.java) { read("""{"name":"other"}""") }
        assertThrows(JsonDataException::class.java) { read("""{"version":1}""") }
    }

    @Test
    fun read_rejectsNewerVersion() {
        assertThrows(JsonDataException::class.java) { read("""{"version":2,"quotes":[]}""") }
    }

    @Test
    fun read_rejectsInvalidSymbols() {
        for (symbol in listOf("", " ", "A,B")) {
            assertThrows(JsonDataException::class.java) {
                read("""{"version":1,"quotes":[${quote(symbol)}]}""")
            }
        }
    }
}
