package com.joegec.joycon2android.diagnostics

class SaveProblemReportUseCase(private val repository: ProblemReportRepository) {
    suspend operator fun invoke(): String? = repository.saveToDownloads()
}
