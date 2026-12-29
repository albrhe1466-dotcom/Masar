package com.masar.app.data.repository

import com.masar.app.BuildConfig
import com.masar.app.data.remote.GithubReleaseService
import com.masar.app.domain.model.UpdateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UpdateChecker(
    private val githubService: GithubReleaseService
) {
    suspend fun checkForUpdates(): UpdateStatus = withContext(Dispatchers.IO) {
        try {
            val release = githubService.getLatestRelease(
                owner = BuildConfig.GITHUB_OWNER,
                repo = BuildConfig.GITHUB_REPO
            )
            val rawTag = release.tagName.orEmpty().trim()
            val latestVersion = rawTag.removePrefix("v").removePrefix("V")
            if (latestVersion.isBlank()) {
                return@withContext UpdateStatus.UpToDate
            }
            if (isNewerVersion(latestVersion, BuildConfig.VERSION_NAME)) {
                val apkAsset = release.assets.orEmpty()
                    .firstOrNull { it.name.orEmpty().lowercase().endsWith(".apk") }
                UpdateStatus.UpdateAvailable(
                    latestVersion = latestVersion,
                    releaseUrl = release.htmlUrl
                        ?: "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases",
                    apkUrl = apkAsset?.downloadUrl,
                    releaseNotes = release.body.orEmpty().take(280)
                )
            } else {
                UpdateStatus.UpToDate
            }
        } catch (_: Exception) {
            UpdateStatus.Error("تعذر التحقق من التحديثات حالياً، تأكد من اتصال الإنترنت")
        }
    }

    companion object {
        fun isNewerVersion(candidate: String, current: String): Boolean {
            val a = candidate.removePrefix("v").removePrefix("V")
                .split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            val b = current.removePrefix("v").removePrefix("V")
                .split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            val maxLen = maxOf(a.size, b.size)
            for (i in 0 until maxLen) {
                val ai = a.getOrElse(i) { 0 }
                val bi = b.getOrElse(i) { 0 }
                if (ai != bi) return ai > bi
            }
            return false
        }
    }
}
