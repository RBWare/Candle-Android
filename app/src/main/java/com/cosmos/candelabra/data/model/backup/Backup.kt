package com.cosmos.candelabra.data.model.backup

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Backup(
    @Json(name = "version")
    val version: Int,

    /** Name of a [com.cosmos.candelabra.data.model.preferences.UiPreferences.NightMode] */
    @Json(name = "theme")
    val theme: String?,

    /** Quotes of the watchlist, in the order chosen by the user */
    @Json(name = "quotes")
    val quotes: List<BackupQuote>
) {
    companion object {
        const val VERSION = 1
    }
}
