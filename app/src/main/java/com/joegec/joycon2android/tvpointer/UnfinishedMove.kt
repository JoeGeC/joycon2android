package com.joegec.joycon2android.tvpointer

/** Remembers, across an app or device restart, a move that may have left system settings changed. */
interface UnfinishedMove {
    suspend fun isPending(): Boolean
    suspend fun setPending(pending: Boolean)
}
