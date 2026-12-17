package com.liasse.mobile.model.repository.game

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : IGameRepository {

    private object Keys {
        val BOOK_FLIGHT_BEST_SCORE = intPreferencesKey("book_flight_best_score")
    }

    override val bookFlightBestScore: Flow<Int> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs[Keys.BOOK_FLIGHT_BEST_SCORE] ?: 0 }
        .distinctUntilChanged()

    override suspend fun submitBookFlightScore(score: Int) {
        dataStore.edit { prefs ->
            if (score > (prefs[Keys.BOOK_FLIGHT_BEST_SCORE] ?: 0)) {
                prefs[Keys.BOOK_FLIGHT_BEST_SCORE] = score
            }
        }
    }
}
