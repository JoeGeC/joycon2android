package com.joegec.joycon2android.container

import android.content.Context
import com.joegec.joycon2android.diagnostics.GetNewIssueUrlUseCase
import com.joegec.joycon2android.diagnostics.NeedsStoragePermissionUseCase
import com.joegec.joycon2android.diagnostics.ProblemReports
import com.joegec.joycon2android.diagnostics.SaveProblemReportUseCase
import com.joegec.joycon2android.update.ApkDownloader
import com.joegec.joycon2android.update.ApkUpdateInstaller
import com.joegec.joycon2android.update.CheckForUpdateUseCase
import com.joegec.joycon2android.update.GitHubReleases
import com.joegec.joycon2android.update.InstallUpdateUseCase
import com.joegec.joycon2android.update.SkipUpdateUseCase
import com.joegec.joycon2android.update.SkippedVersionRepository
import com.joegec.joycon2android.update.SystemPackageInstaller
import com.joegec.joycon2android.update.UpdatePreferencesDataStore
import com.joegec.joycon2android.update.UpdateRepository
import com.joegec.joycon2android.update.installedAppVersion
import java.io.File

/** Problem reports and app updates. */
class SupportContainer(appContext: Context, runShell: suspend (String) -> String?) {

    private val problemReports = ProblemReports(appContext, runShell)
    val needsStoragePermission = NeedsStoragePermissionUseCase(problemReports)
    val saveProblemReport = SaveProblemReportUseCase(problemReports)
    val getNewIssueUrl = GetNewIssueUrlUseCase(problemReports)

    private val skippedVersions: SkippedVersionRepository = UpdatePreferencesDataStore(appContext)
    private val updateRepository: UpdateRepository = GitHubReleases(GITHUB_REPOSITORY)
    val checkForUpdate = CheckForUpdateUseCase(updateRepository, skippedVersions, installedAppVersion(appContext))
    val skipUpdate = SkipUpdateUseCase(skippedVersions)
    val installUpdate = InstallUpdateUseCase(
        ApkUpdateInstaller(
            downloadDirectory = File(appContext.cacheDir, UPDATE_CACHE_DIRECTORY),
            downloader = ApkDownloader(),
            systemInstaller = SystemPackageInstaller(appContext),
        ),
    )

    private companion object {
        const val GITHUB_REPOSITORY = "JoeGeC/joycon2android"
        const val UPDATE_CACHE_DIRECTORY = "updates"
    }
}
