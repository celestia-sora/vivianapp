package com.celestiasora.vivian.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.CancellationException
import java.util.concurrent.TimeUnit

interface UpdateMetadataStore {
    var lastUpdateCheckAt: Long
    var updateBackoffUntil: Long
    var updateEtag: String?
    var cachedReleaseJson: String?
    var updateMetadataEndpoint: String?
    var pendingUpdateApkPath: String?
    var pendingUpdateVersion: String?
    var pendingUpdateSha256: String?
    var pendingUpdateJson: String?
    var awaitingInstallPermission: Boolean
    fun clearPendingUpdate()
}

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val notes: String,
    val downloadUrl: String,
    val assetName: String,
    val sizeBytes: Long,
    val sha256: String?,
) {
    fun toJsonString(): String = JSONObject()
        .put("tagName", tagName)
        .put("versionName", versionName)
        .put("notes", notes)
        .put("downloadUrl", downloadUrl)
        .put("assetName", assetName)
        .put("sizeBytes", sizeBytes)
        .put("sha256", sha256 ?: "")
        .toString()

    companion object {
        fun fromJsonString(raw: String): AppReleaseInfo? = runCatching {
            val obj = JSONObject(raw)
            val tagName = obj.optString("tagName")
            val versionName = obj.optString("versionName")
            val downloadUrl = obj.optString("downloadUrl")
            val assetName = obj.optString("assetName")
            if (tagName.isBlank() || versionName.isBlank() || downloadUrl.isBlank()) return@runCatching null
            AppReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                notes = obj.optString("notes"),
                downloadUrl = downloadUrl,
                assetName = assetName,
                sizeBytes = obj.optLong("sizeBytes", -1L),
                sha256 = obj.optString("sha256").takeIf { it.isNotBlank() },
            )
        }.getOrNull()
    }
}

enum class UpdateErrorKind {
    OFFLINE,
    CHANNEL_UNAVAILABLE,
    PREVIEW_BUILD,
    RATE_LIMITED,
    NO_APK_ASSET,
    DOWNLOAD_FAILED,
    INCOMPLETE,
    CHECKSUM_MISMATCH,
    HTTP,
}

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data object Throttled : UpdateCheckResult
    data class Available(val release: AppReleaseInfo) : UpdateCheckResult
    data class Error(val kind: UpdateErrorKind, val detail: String? = null) : UpdateCheckResult
}

class UpdateDownloadException(
    val kind: UpdateErrorKind,
    override val message: String,
) : Exception(message)

class AppUpdater(
    private val store: UpdateMetadataStore,
    private val latestReleaseUrl: String = DEFAULT_LATEST_RELEASE_URL,
    private val apiClient: OkHttpClient = defaultApiClient(),
    private val downloadClient: OkHttpClient = defaultDownloadClient(),
) {
    private val publicChannel = latestReleaseUrl == DEFAULT_LATEST_RELEASE_URL

    fun checkForUpdate(
        currentVersion: String,
        manual: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): UpdateCheckResult {
        val lane = if (publicChannel) PrereleaseLane.forVersion(currentVersion) else null
        val endpoint = lane?.endpoint ?: latestReleaseUrl
        prepareMetadataStore(endpoint)
        if ((store.updateBackoffUntil - nowMs) in 1..CHECK_INTERVAL_MS) {
            return if (manual) UpdateCheckResult.Error(UpdateErrorKind.RATE_LIMITED) else UpdateCheckResult.Throttled
        }
        val lastCheck = store.lastUpdateCheckAt
        if (!manual && lastCheck > 0L && (nowMs - lastCheck) in 0 until CHECK_INTERVAL_MS) {
            return UpdateCheckResult.Throttled
        }

        val cachedJson = store.cachedReleaseJson
        val etag = store.updateEtag
        val firstResult = fetchLatest(currentVersion, endpoint, etag.takeIf { !cachedJson.isNullOrBlank() }, nowMs)

        // 304 with missing/corrupt local cache -> retry without etag
        if (firstResult == FetchOutcome.RetryWithoutEtag) {
            store.updateEtag = null
            store.cachedReleaseJson = null
            return when (val retry = fetchLatest(currentVersion, endpoint, null, nowMs)) {
                is FetchOutcome.Done -> retry.result
                FetchOutcome.RetryWithoutEtag -> UpdateCheckResult.Error(UpdateErrorKind.HTTP, "Unexpected 304")
            }
        }
        return (firstResult as FetchOutcome.Done).result
    }

    private fun prepareMetadataStore(endpoint: String) {
        val previous = store.updateMetadataEndpoint
        if (previous == endpoint) return
        // Unlabelled caches from older builds were all fetched from the stable endpoint.
        if (previous != null || endpoint != DEFAULT_LATEST_RELEASE_URL) {
            store.updateEtag = null
            store.cachedReleaseJson = null
            store.lastUpdateCheckAt = 0L
            store.updateBackoffUntil = 0L
        }
        store.updateMetadataEndpoint = endpoint
    }

    private sealed interface FetchOutcome {
        data class Done(val result: UpdateCheckResult) : FetchOutcome
        data object RetryWithoutEtag : FetchOutcome
    }

    private fun fetchLatest(
        currentVersion: String,
        endpoint: String,
        etag: String?,
        nowMs: Long,
    ): FetchOutcome {
        val lane = PrereleaseLane.values().firstOrNull { it.endpoint == endpoint }
        fun parse(body: String): ParsedRelease? =
            if (lane != null) parsePrereleaseMetadata(body, lane) else parseReleaseMetadata(body, publicChannel)
        val requestBuilder = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Vivian-Android/$currentVersion")
        if (!etag.isNullOrBlank()) {
            requestBuilder.header("If-None-Match", etag)
        }

        val response = try {
            val client = apiClient.newBuilder().followRedirects(false).followSslRedirects(false).build()
            client.newCall(requestBuilder.build()).execute()
        } catch (error: IOException) {
            return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.OFFLINE, error.message))
        }

        response.use { res ->
            if (res.code == 304) {
                val cached = store.cachedReleaseJson ?: return FetchOutcome.RetryWithoutEtag
                val parsed = parse(cached) ?: return FetchOutcome.RetryWithoutEtag
                store.lastUpdateCheckAt = nowMs
                return FetchOutcome.Done(evaluateParsedRelease(currentVersion, parsed, lane != null))
            }

            if (res.code == 404) {
                return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.CHANNEL_UNAVAILABLE))
            }
            if (res.code == 403 || res.code == 429) {
                val delay = res.header("Retry-After")?.toLongOrNull()?.coerceIn(60L, 86_400L)?.times(1000L)
                    ?: res.header("X-RateLimit-Reset")?.toLongOrNull()?.let { (it - nowMs / 1000L).coerceIn(60L, 86_400L) * 1000L }
                    ?: 15L * 60L * 1000L
                store.updateBackoffUntil = nowMs + delay
                return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.RATE_LIMITED, "HTTP ${res.code}"))
            }

            if (!res.isSuccessful) {
                return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.HTTP, "HTTP ${res.code}"))
            }

            val body = try {
                val bytes = res.peekBody(MAX_METADATA_BYTES + 1).bytes()
                if (bytes.size.toLong() > MAX_METADATA_BYTES) return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.HTTP, "Oversized release metadata"))
                bytes.toString(Charsets.UTF_8)
            } catch (error: IOException) {
                return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.OFFLINE, error.message))
            }
            val parsed = parse(body)
                ?: return FetchOutcome.Done(UpdateCheckResult.Error(UpdateErrorKind.HTTP, "Invalid release JSON"))

            val evaluated = evaluateParsedRelease(currentVersion, parsed, lane != null)
            if (evaluated !is UpdateCheckResult.Error) {
                store.updateBackoffUntil = 0L
                store.updateEtag = res.header("ETag")
                store.cachedReleaseJson = body
                store.lastUpdateCheckAt = nowMs
            }
            return FetchOutcome.Done(evaluated)
        }
    }

    private fun evaluateParsedRelease(
        currentVersion: String,
        parsed: ParsedRelease,
        prereleaseLane: Boolean,
    ): UpdateCheckResult {
        if (!prereleaseLane && (parsed.isDraft || parsed.isPrerelease)) return UpdateCheckResult.UpToDate
        if (prereleaseLane && parsed.versionName.isBlank()) return UpdateCheckResult.Error(UpdateErrorKind.NO_APK_ASSET)
        if (!isNewerUpdateVersion(currentVersion, parsed.versionName)) return UpdateCheckResult.UpToDate
        val release = parsed.release ?: return UpdateCheckResult.Error(UpdateErrorKind.NO_APK_ASSET)
        return UpdateCheckResult.Available(release)
    }

    @Throws(Exception::class)
    fun downloadApk(
        release: AppReleaseInfo,
        updatesDir: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        currentVersion: String,
        onCallCreated: (Call) -> Unit = {},
    ): File {
        if (publicChannel && !isPublicRelease(release, currentVersion)) {
            throw UpdateDownloadException(UpdateErrorKind.HTTP, "Invalid Vivian release asset")
        }
        updatesDir.mkdirs()
        val safeVersion = sanitizeSegment(release.versionName)
        val targetFile = File(updatesDir, "vivian-$safeVersion.apk")
        if (targetFile.isFile && isVerifiedApkFile(targetFile, release.sizeBytes, release.sha256)) {
            persistPending(release, targetFile)
            onProgress(targetFile.length(), targetFile.length())
            return targetFile
        }

        updatesDir.listFiles()?.forEach { it.delete() }

        val partFile = File(updatesDir, "${targetFile.name}.part")
        val client = downloadClient.newBuilder().followRedirects(false).followSslRedirects(false).build()
        fun newCall(url: String) = client.newCall(
            Request.Builder().url(url)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "Vivian-Android")
                .build()
        ).also(onCallCreated)
        var call = newCall(release.downloadUrl)
        val response = try {
            val initial = call.execute()
            if (publicChannel && initial.code in REDIRECT_CODES) {
                val target = initial.use { it.header("Location") }
                if (call.isCanceled()) throw CancellationException("Update download cancelled")
                if (target == null || !isGitHubAssetRedirect(target)) {
                    throw UpdateDownloadException(UpdateErrorKind.HTTP, "Unexpected APK download redirect")
                }
                call = newCall(target)
                call.execute()
            } else initial
        } catch (error: IOException) {
            partFile.delete()
            if (call.isCanceled()) throw CancellationException("Update download cancelled")
            throw UpdateDownloadException(UpdateErrorKind.OFFLINE, error.message ?: "Network error")
        }

        response.use { res ->
            if (!res.isSuccessful) {
                partFile.delete()
                throw UpdateDownloadException(UpdateErrorKind.HTTP, "HTTP ${res.code}")
            }

            val body = res.body
            val headerLength = body.contentLength()
            val expectedTotal = when {
                headerLength > 0L -> headerLength
                release.sizeBytes > 0L -> release.sizeBytes
                else -> -1L
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastPercent = -1
            var lastReportedBytes = 0L

            try {
                body.byteStream().use { input ->
                    partFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (call.isCanceled()) {
                                throw CancellationException("Update download cancelled")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (downloaded + read > MAX_APK_BYTES || (release.sizeBytes > 0 && downloaded + read > release.sizeBytes)) {
                                throw IOException("APK is larger than declared")
                            }
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read

                            val percent = if (expectedTotal > 0L) {
                                ((downloaded * 100L) / expectedTotal).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            if (percent != lastPercent || downloaded - lastReportedBytes >= 131_072L) {
                                lastPercent = percent
                                lastReportedBytes = downloaded
                                onProgress(downloaded, expectedTotal)
                            }
                        }
                        output.flush()
                    }
                }
            } catch (cancelled: CancellationException) {
                partFile.delete()
                throw cancelled
            } catch (error: IOException) {
                partFile.delete()
                if (call.isCanceled()) throw CancellationException("Update download cancelled")
                throw UpdateDownloadException(UpdateErrorKind.DOWNLOAD_FAILED, error.message ?: "Stream error")
            }

            if (downloaded <= 0L) {
                partFile.delete()
                throw UpdateDownloadException(UpdateErrorKind.DOWNLOAD_FAILED, "Empty APK payload")
            }
            if (headerLength > 0L && downloaded != headerLength) {
                partFile.delete()
                throw UpdateDownloadException(UpdateErrorKind.INCOMPLETE, "Truncated transfer")
            }
            if (release.sizeBytes > 0L && downloaded != release.sizeBytes) {
                partFile.delete()
                throw UpdateDownloadException(UpdateErrorKind.INCOMPLETE, "Size mismatch")
            }

            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (!release.sha256.isNullOrBlank() && !actualSha256.equals(release.sha256, ignoreCase = true)) {
                partFile.delete()
                throw UpdateDownloadException(UpdateErrorKind.CHECKSUM_MISMATCH, "SHA-256 mismatch")
            }

            onProgress(downloaded, if (expectedTotal > 0L) expectedTotal else downloaded)

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            persistPending(release, targetFile)
            return targetFile
        }
    }

    fun recoverPendingUpdate(currentVersion: String, updatesDir: File): Pair<AppReleaseInfo, File>? {
        val path = store.pendingUpdateApkPath
        val version = store.pendingUpdateVersion
        val rawJson = store.pendingUpdateJson
        if (path.isNullOrBlank() || version.isNullOrBlank() || rawJson.isNullOrBlank()) {
            if (updatesDir.isDirectory) {
                updatesDir.listFiles()?.forEach { it.delete() }
            }
            return null
        }

        if (!isNewerUpdateVersion(currentVersion, version)) {
            store.clearPendingUpdate()
            updatesDir.listFiles()?.forEach { it.delete() }
            return null
        }

        val file = File(path)
        val release = AppReleaseInfo.fromJsonString(rawJson)
        val contained = runCatching { file.canonicalFile.parentFile == updatesDir.canonicalFile }.getOrDefault(false)
        if (!contained || !file.isFile || release == null || release.versionName != version ||
            (publicChannel && !isPublicRelease(release, currentVersion)) || release.sha256 != store.pendingUpdateSha256 ||
            !isVerifiedApkFile(file, release.sizeBytes, release.sha256)) {
            store.clearPendingUpdate()
            updatesDir.listFiles()?.forEach { it.delete() }
            return null
        }
        return release to file
    }

    private fun persistPending(release: AppReleaseInfo, file: File) {
        store.pendingUpdateApkPath = file.absolutePath
        store.pendingUpdateVersion = release.versionName
        store.pendingUpdateSha256 = release.sha256
        store.pendingUpdateJson = release.toJsonString()
    }

    companion object {
        const val DEFAULT_LATEST_RELEASE_URL =
            "https://api.github.com/repos/celestia-sora/vivianapp-releases/releases/latest"
        private const val MAX_APK_BYTES = 150L * 1024 * 1024
        private const val MAX_METADATA_BYTES = 256L * 1024
        private const val PUBLIC_REPO_RELEASES = "https://github.com/celestia-sora/vivianapp-releases/releases/download"
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        private val GITHUB_ASSET_HOSTS = setOf("release-assets.githubusercontent.com", "objects.githubusercontent.com", "github-releases.githubusercontent.com")
        private val SHA256 = Regex("[0-9a-fA-F]{64}")
        private val RELEASE_TAG = Regex("v[0-9]+\\.[0-9]+\\.[0-9]+")
        private enum class PrereleaseLane(val tag: String, val versionPrefix: String, assetPrefix: String) {
            ALPHA("Alpha", "1.2.0-alpha.", "vivianlab-alpha."),
            RC("RC", "2.0.0-rc.", "vivianlab-rc.");

            val endpoint = "https://api.github.com/repos/celestia-sora/vivianapp-releases/releases/tags/$tag"
            private val versionPattern = Regex(Regex.escape(versionPrefix) + "([1-9][0-9]*)")
            private val assetPattern = Regex(Regex.escape(assetPrefix) + "([1-9][0-9]*)" + Regex.escape(".apk"))
            fun versionNumber(value: String) = versionPattern.matchEntire(value)?.groupValues?.get(1)?.toIntOrNull()
            fun assetNumber(value: String) = assetPattern.matchEntire(value)?.groupValues?.get(1)?.toIntOrNull()

            companion object {
                fun forVersion(value: String) = values().firstOrNull { it.versionNumber(value) != null }
            }
        }

        internal fun isNewerUpdateVersion(current: String, latest: String): Boolean {
            val installedLane = PrereleaseLane.forVersion(current)
            val availableLane = PrereleaseLane.forVersion(latest)
            return if (installedLane == null) availableLane == null && isNewerVersion(current, latest)
            else installedLane == availableLane && installedLane.versionNumber(latest)!! > installedLane.versionNumber(current)!!
        }

        internal fun isVivianReleaseUrl(url: String, tag: String): Boolean =
            RELEASE_TAG.matches(tag) && url == "$PUBLIC_REPO_RELEASES/$tag/vivian-$tag.apk"

        internal fun isGitHubAssetRedirect(url: String): Boolean = runCatching {
            val uri = URI(url)
            uri.scheme == "https" && uri.host in GITHUB_ASSET_HOSTS &&
                (uri.port == -1 || uri.port == 443) && uri.rawUserInfo == null && uri.rawFragment == null
        }.getOrDefault(false)

        private fun isPublicRelease(release: AppReleaseInfo, currentVersion: String): Boolean {
            if (!isNewerUpdateVersion(currentVersion, release.versionName) ||
                release.sha256?.let(SHA256::matches) != true || release.sizeBytes !in 1L..MAX_APK_BYTES
            ) return false
            val lane = PrereleaseLane.forVersion(currentVersion)
            return if (lane != null) {
                val sequence = lane.assetNumber(release.assetName) ?: return false
                release.tagName == lane.tag && lane.versionNumber(release.versionName) == sequence &&
                    release.downloadUrl == "$PUBLIC_REPO_RELEASES/${lane.tag}/${release.assetName}"
            } else {
                isVivianReleaseUrl(release.downloadUrl, release.tagName) &&
                    release.assetName == "vivian-${release.tagName}.apk" &&
                    release.versionName == normalizeVersion(release.tagName)
            }
        }

        private fun parsePrereleaseMetadata(rawJson: String, lane: PrereleaseLane): ParsedRelease? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            if (root.optString("tag_name") != lane.tag ||
                root.opt("prerelease") != true || root.opt("draft") != false
            ) return null
            val assets = root.optJSONArray("assets") ?: JSONArray()
            var latestSequence = 0
            var latest: JSONObject? = null
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val sequence = lane.assetNumber(asset.optString("name")) ?: continue
                if (sequence > latestSequence) {
                    latest = asset
                    latestSequence = sequence
                }
            }
            val versionName = if (latestSequence > 0) "${lane.versionPrefix}$latestSequence" else ""
            val release = latest?.let { asset ->
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                val size = asset.optLong("size", -1L)
                val digest = asset.optString("digest").removePrefix("sha256:")
                if (url == "$PUBLIC_REPO_RELEASES/${lane.tag}/$name" &&
                    size in 1L..MAX_APK_BYTES && asset.optString("digest").startsWith("sha256:") && SHA256.matches(digest)
                ) AppReleaseInfo(lane.tag, versionName, root.optString("body").trim(), url, name, size, digest)
                else null
            }
            // Don't silently fall back to an older APK if the newest asset's metadata is invalid.
            return ParsedRelease(versionName, isDraft = false, isPrerelease = true, release = release)
        }

        internal fun matchesUpdateVersionNames(installed: String?, candidate: String?, expected: String): Boolean =
            installed != null && candidate == expected && isNewerUpdateVersion(installed, expected)

        /** The OS checks again, but reject wrong-package or different-signer files before showing install. */
        @Suppress("DEPRECATION")
        fun matchesInstalledPackage(context: Context, apk: File, expectedVersion: String): Boolean = runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
            val installed = pm.getPackageInfo(context.packageName, flags)
            val candidate = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false
            val baseline = if (Build.VERSION.SDK_INT >= 28) installed.signingInfo?.apkContentsSigners else installed.signatures
            val incoming = if (Build.VERSION.SDK_INT >= 28) candidate.signingInfo?.apkContentsSigners else candidate.signatures
            val installedVersion = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
            val candidateVersion = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
            candidate.packageName == context.packageName && candidateVersion > installedVersion &&
                matchesUpdateVersionNames(installed.versionName, candidate.versionName, expectedVersion) &&
                !baseline.isNullOrEmpty() && !incoming.isNullOrEmpty() && baseline.toSet() == incoming.toSet()
        }.getOrDefault(false)
        const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

        fun updatesDir(context: Context): File = File(context.cacheDir, "updates")

        fun canRequestPackageInstalls(context: Context): Boolean =
            context.packageManager.canRequestPackageInstalls()

        fun unknownSourcesIntent(context: Context): Intent =
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        fun installApkIntent(context: Context, apkFile: File): Intent {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        internal data class ParsedRelease(
            val versionName: String,
            val isDraft: Boolean,
            val isPrerelease: Boolean,
            val release: AppReleaseInfo?,
        )

        internal fun parseReleaseMetadata(rawJson: String, requirePublic: Boolean = false): ParsedRelease? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val tagName = root.optString("tag_name").trim()
            if (tagName.isBlank() || (requirePublic && !RELEASE_TAG.matches(tagName))) return null
            val versionName = normalizeVersion(tagName)
            val isDraft = root.optBoolean("draft", false)
            val isPrerelease = root.optBoolean("prerelease", false)
            val notes = root.optString("body").trim()
            val assets = root.optJSONArray("assets") ?: JSONArray()
            val asset = selectApkAsset(assets, tagName.takeIf { requirePublic })
            val release = asset?.let {
                AppReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    notes = notes,
                    downloadUrl = it.downloadUrl,
                    assetName = it.name,
                    sizeBytes = it.sizeBytes,
                    sha256 = it.sha256,
                )
            }
            return ParsedRelease(
                versionName = versionName,
                isDraft = isDraft,
                isPrerelease = isPrerelease,
                release = release,
            )
        }

        internal fun selectApkAsset(assets: JSONArray, publicTag: String? = null): AppReleaseInfoAsset? {
            val candidates = buildList {
                for (i in 0 until assets.length()) {
                    val item = assets.optJSONObject(i) ?: continue
                    val name = item.optString("name").trim()
                    val url = item.optString("browser_download_url").trim()
                    if (!name.endsWith(".apk", ignoreCase = true)) continue
                    if (!isAllowedDownloadUrl(url)) continue
                    if (name.contains("debug", ignoreCase = true)) continue
                    if (name.contains("unsigned", ignoreCase = true)) continue
                    val size = item.optLong("size", -1L)
                    val digestRaw = item.optString("digest").trim()
                    val sha256 = digestRaw
                        .takeIf { it.startsWith("sha256:", ignoreCase = true) }
                        ?.substringAfter(':')
                        ?.trim()
                        ?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' } }
                    if (publicTag != null && (!isVivianReleaseUrl(url, publicTag) || name != "vivian-$publicTag.apk" ||
                            sha256 == null || size !in 1L..MAX_APK_BYTES)) continue
                    add(AppReleaseInfoAsset(name, url, size, sha256))
                }
            }
            if (candidates.isEmpty()) return null
            return candidates.firstOrNull { it.name.startsWith("vivian", ignoreCase = true) }
                ?: candidates.firstOrNull { it.name.contains("release", ignoreCase = true) }
                ?: candidates.first()
        }

        internal data class AppReleaseInfoAsset(
            val name: String,
            val downloadUrl: String,
            val sizeBytes: Long,
            val sha256: String?,
        )

        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").trim()

        fun isNewerVersion(current: String, latest: String): Boolean {
            val cur = parseSemver(current) ?: return false
            val lat = parseSemver(latest) ?: return false
            return compareParsedSemver(lat, cur) > 0
        }

        fun compareSemver(a: String, b: String): Int {
            val parsedA = parseSemver(a) ?: return 0
            val parsedB = parseSemver(b) ?: return 0
            return compareParsedSemver(parsedA, parsedB)
        }

        private data class Semver(val numbers: List<Int>, val preRelease: String)

        private fun parseSemver(raw: String): Semver? {
            val clean = normalizeVersion(raw).substringBefore('+')
            if (clean.isBlank()) return null
            val core = clean.substringBefore('-')
            val pre = clean.substringAfter('-', missingDelimiterValue = "")
            val rawParts = core.split('.')
            if (rawParts.isEmpty() || rawParts.any { it.isBlank() || it.toIntOrNull() == null }) {
                return null
            }
            return Semver(rawParts.map { it.toInt() }, pre)
        }

        private fun compareParsedSemver(a: Semver, b: Semver): Int {
            val count = maxOf(a.numbers.size, b.numbers.size)
            for (i in 0 until count) {
                val va = a.numbers.getOrElse(i) { 0 }
                val vb = b.numbers.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            if (a.preRelease.isEmpty() && b.preRelease.isEmpty()) return 0
            if (a.preRelease.isEmpty()) return 1
            if (b.preRelease.isEmpty()) return -1
            return a.preRelease.compareTo(b.preRelease, ignoreCase = true)
        }

        internal fun isVerifiedApkFile(file: File, expectedSize: Long, expectedSha256: String?): Boolean {
            if (!file.isFile || file.length() <= 0L) return false
            if (expectedSize > 0L && file.length() != expectedSize) return false
            if (!expectedSha256.isNullOrBlank()) {
                val actual = sha256Hex(file)
                if (!actual.equals(expectedSha256, ignoreCase = true)) return false
            }
            return true
        }

        internal fun sha256Hex(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            file.inputStream().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        private fun isAllowedDownloadUrl(url: String): Boolean {
            val parsed = runCatching { URI(url) }.getOrNull() ?: return false
            val scheme = parsed.scheme?.lowercase() ?: return false
            val host = parsed.host?.lowercase() ?: return false
            if (scheme == "https") return true
            return scheme == "http" && (host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2")
        }

        private fun sanitizeSegment(raw: String): String =
            raw.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }

        private fun defaultApiClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        private fun defaultDownloadClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
