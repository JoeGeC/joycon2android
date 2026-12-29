package com.joegec.joycon2android.tvpointer

class FakeUnfinishedMove(var pending: Boolean = false) : UnfinishedMove {
    override suspend fun isPending() = pending
    override suspend fun setPending(pending: Boolean) {
        this.pending = pending
    }
}
