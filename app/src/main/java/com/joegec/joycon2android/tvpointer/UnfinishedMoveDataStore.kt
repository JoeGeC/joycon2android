package com.joegec.joycon2android.tvpointer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.tvPointerDataStore: DataStore<Preferences> by preferencesDataStore(name = "tv_pointer")

class UnfinishedMoveDataStore(context: Context) : UnfinishedMove {

    private val dataStore = context.applicationContext.tvPointerDataStore

    override suspend fun isPending(): Boolean = dataStore.data.first()[PENDING] ?: false

    override suspend fun setPending(pending: Boolean) {
        dataStore.edit { it[PENDING] = pending }
    }

    private companion object {
        val PENDING = booleanPreferencesKey("move_pending")
    }
}
