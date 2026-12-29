package com.joegec.joycon2android.tvpointer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.tvPointerDataStore: DataStore<Preferences> by preferencesDataStore(name = "tv_pointer")

class UnfinishedMoveDataStore(context: Context, key: String) : UnfinishedMove {

    private val dataStore = context.applicationContext.tvPointerDataStore
    private val pendingKey = booleanPreferencesKey(key)

    override suspend fun isPending(): Boolean = dataStore.data.first()[pendingKey] ?: false

    override suspend fun setPending(pending: Boolean) {
        dataStore.edit { it[pendingKey] = pending }
    }
}
