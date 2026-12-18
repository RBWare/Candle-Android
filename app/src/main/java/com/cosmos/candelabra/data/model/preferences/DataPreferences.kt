package com.cosmos.candelabra.data.model.preferences

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

data class DataPreferences(
    val quotesLastRefresh: Long,
    val chartLastRefresh: Long,
    val chartsLastRefresh: Long,
    val quotesOrder: String
) {
    object PreferenceKeys {
        val QUOTES_LAST_REFRESH = longPreferencesKey("quotes_last_refresh")
        val CHART_LAST_REFRESH = longPreferencesKey("chart_last_refresh")
        val CHARTS_LAST_REFRESH = longPreferencesKey("charts_last_refresh")
        val QUOTES_ORDER = stringPreferencesKey("quotes_order")
    }
}
