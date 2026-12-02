package com.joegec.joycon2android.diagnostics

class NeedsStoragePermissionUseCase(private val repository: ProblemReportRepository) {
    operator fun invoke(): Boolean = repository.needsStoragePermission
}
