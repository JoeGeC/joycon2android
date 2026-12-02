package com.joegec.joycon2android.diagnostics

class GetNewIssueUrlUseCase(private val repository: ProblemReportRepository) {
    suspend operator fun invoke(): String = repository.newIssueUrl()
}
