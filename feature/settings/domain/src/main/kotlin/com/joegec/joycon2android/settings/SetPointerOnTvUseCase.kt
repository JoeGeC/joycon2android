package com.joegec.joycon2android.settings

class SetPointerOnTvUseCase(private val repository: OutputSettingsRepository) {
    suspend operator fun invoke(enabled: Boolean) = repository.setPointerOnTv(enabled)
}
