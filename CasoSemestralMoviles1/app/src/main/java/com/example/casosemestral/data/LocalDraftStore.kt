package com.example.casosemestral.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.localDataStore by preferencesDataStore(name = "corpaliv_local")

object LocalDraftStore {
    private val draftCount = intPreferencesKey("interest_draft_count")
    private val lastDraft = stringPreferencesKey("last_interest_draft")

    suspend fun saveInterestDraft(context: Context, registration: InterestRegistration) {
        try {
            context.localDataStore.edit { preferences ->
                preferences[draftCount] = preferences[draftCount]?.plus(1) ?: 1
                preferences[lastDraft] =
                    "${registration.fullName}|${registration.email}|${registration.phone}|${registration.organization}|${registration.type.name}|${registration.message}"
            }
        } catch (_: Throwable) {
            // La persistencia local es opcional si el contexto no permite abrir DataStore.
        }
    }

    /** Nombre de quien hizo el último registro enviado desde este dispositivo. */
    suspend fun getLastDraftName(context: Context): String? {
        return try {
            context.localDataStore.data.first()[lastDraft]?.substringBefore("|")
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun getDraftCount(context: Context): Int {
        return try {
            context.localDataStore.data.first()[draftCount] ?: 0
        } catch (_: Throwable) {
            0
        }
    }
}
