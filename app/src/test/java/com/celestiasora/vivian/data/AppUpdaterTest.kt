package com.celestiasora.vivian.data

import com.sun.net.httpserver.HttpServer
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class AppUpdaterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class InMemoryUpdateStore : UpdateMetadataStore {
        override var lastUpdateCheckAt: Long = 0L
        override var updateBackoffUntil: Long = 0L
        override var updateEtag: String? = null
        override var cachedReleaseJson: String? = null
        override var updateMetadataEndpoint: String? = null
        override var pendingUpdateApkPath: String? = null
        override var pendingUpdateVersion: String? = null
        override var pendingUpdateSha256: String? = null
        override var pendingUpdateJson: String? = null
        override var awaitingInstallPermission: Boolean = false

        override fun clearPendingUpdate() {
            pendingUpdateApkPath = null
            pendingUpdateVersion = null
            pendingUpdateSha256 = null
            pendingUpdateJson = null
            awaitingInstallPermission = false
        }
    }

    private val publicTag = "v1.1.2"
    private val publicName = "vivian-$publicTag.apk"
    private val publicAsset = "https://github.com/celestia-sora/vivianapp-releases/releases/download/$publicTag/$publicName"
    private val fakeDigest = "0123456789abcdef".repeat(4)

    private fun response(request: Request, status: Int, text: String, etag: String? = null): Response =
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(status)
            .message("Fixture").body(text.toResponseBody()).apply { if (etag != null) header("ETag", etag) }.build()

    private fun releaseJson(url: String = publicAsset, digest: String? = fakeDigest, size: Long = 1024): String =
        JSONObject().put("tag_name", publicTag)
            .put("assets", JSONArray().put(
                JSONObject().put("name", publicName).put("browser_download_url", url).put("size", size)
                    .apply { if (digest != null) put("digest", "sha256:$digest") },
            )).toString()

    @Test
    fun acceptsOnlyExactVivianPublicReleasePathsAndGitHubCdn() {
        assertTrue(AppUpdater.isVivianReleaseUrl(publicAsset, publicTag))
        assertFalse(AppUpdater.isVivianReleaseUrl(publicAsset, "v1.2.4"))
        assertFalse(AppUpdater.isVivianReleaseUrl(publicAsset + "?redirect=elsewhere", publicTag))
        assertFalse(AppUpdater.isVivianReleaseUrl(publicAsset.replace("github.com/", "github.com.example/"), publicTag))
        assertFalse(AppUpdater.isVivianReleaseUrl(publicAsset.replace("vivianapp-releases", "vivianapp"), publicTag))
        assertTrue(AppUpdater.isGitHubAssetRedirect("https://release-assets.githubusercontent.com/path?token=fixture"))
        for (bad in listOf("http://release-assets.githubusercontent.com/path", "https://release-assets.githubusercontent.com.evil/path",
            "https://user@release-assets.githubusercontent.com/path", "https://release-assets.githubusercontent.com:8443/path")) {
            assertFalse(AppUpdater.isGitHubAssetRedirect(bad))
        }
    }

    @Test
    fun publicCheckUsesNoCredentialsAndValidatesDigestOnFreshAndCachedMetadata() {
        val store = InMemoryUpdateStore()
        var phase = 0
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            assertEquals("https://api.github.com/repos/celestia-sora/vivianapp-releases/releases/latest", req.url.toString())
            assertNull(req.header("Authorization"))
            assertNull(req.header("Cookie"))
            if (phase++ == 0) {
                assertNull(req.header("If-None-Match"))
                response(req, 200, releaseJson(), "\"public-etag\"")
            } else {
                assertEquals("\"public-etag\"", req.header("If-None-Match"))
                response(req, 304, "")
            }
        }.build()
        val updater = AppUpdater(store, apiClient = client)
        val result = updater.checkForUpdate("1.1.1", manual = true) as UpdateCheckResult.Available
        assertEquals(publicAsset, result.release.downloadUrl)
        assertEquals(fakeDigest, result.release.sha256)
        assertEquals(result, updater.checkForUpdate("1.1.1", manual = true))
        store.cachedReleaseJson = releaseJson(digest = null)
        assertEquals(UpdateCheckResult.Error(UpdateErrorKind.NO_APK_ASSET), updater.checkForUpdate("1.1.1", manual = true))
    }

    @Test
    fun missingPublicChannelIsNotReportedAsUpToDateAndUnsignedAssetsAreRejected() {
        val store = InMemoryUpdateStore()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            assertNull(chain.request().header("Authorization"))
            response(chain.request(), 404, "{}")
        }.build()
        assertEquals(UpdateCheckResult.Error(UpdateErrorKind.CHANNEL_UNAVAILABLE),
            AppUpdater(store, apiClient = client).checkForUpdate("1.1.1", manual = true))
        assertEquals(0L, store.lastUpdateCheckAt)
        val wrongSource = publicAsset.replace("vivianapp-releases", "vivianapp")
        for (fixture in listOf(releaseJson(url = wrongSource), releaseJson(digest = null),
              releaseJson(digest = "invalid"), releaseJson(size = 151 * 1024 * 1024))) {
            assertNull(AppUpdater.parseReleaseMetadata(fixture, requirePublic = true)?.release)
        }
    }

    @Test
    fun publicDownloadFollowsOnlyAuthorizedHttpsCdnAndChecksDigest() {
        val store = InMemoryUpdateStore()
        val payload = "test-apk-payload".toByteArray()
        val hash = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }
        val cdn = "https://release-assets.githubusercontent.com/fixture?key=dummy"
        val calls = mutableListOf<String>()
        var redirect = cdn
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            assertNull(req.header("Authorization"))
            assertNull(req.header("Cookie"))
            calls.add(req.url.toString())
            when (req.url.toString()) {
                publicAsset -> response(req, 302, "").newBuilder().header("Location", redirect).build()
                cdn -> response(req, 200, payload.toString(Charsets.UTF_8))
                else -> error("Unexpected host")
            }
        }.build()
        val updater = AppUpdater(store, downloadClient = client)
        val release = AppReleaseInfo(publicTag, "1.1.2", "", publicAsset, publicName, payload.size.toLong(), hash)
        val cache = tempFolder.newFolder("verified")
        val downloaded = updater.downloadApk(release, cache, { _, _ -> }, currentVersion = "1.1.1")
        assertTrue(payload.contentEquals(downloaded.readBytes()))
        assertEquals(listOf(publicAsset, cdn), calls)
        assertNotNull(updater.recoverPendingUpdate("1.1.1", cache))
        store.pendingUpdateSha256 = null
        assertNull(updater.recoverPendingUpdate("1.1.1", cache))

        redirect = "https://unsafe.invalid/update.apk"
        calls.clear()
        val failed = runCatching { updater.downloadApk(release, cache, { _, _ -> }, currentVersion = "1.1.1") }.exceptionOrNull()
        assertEquals(UpdateErrorKind.HTTP, (failed as UpdateDownloadException).kind)
        assertEquals(listOf(publicAsset), calls)
        assertTrue(cache.listFiles().orEmpty().isEmpty())
    }

    private val alphaEndpoint = "https://api.github.com/repos/celestia-sora/vivianapp-releases/releases/tags/Alpha"
    private val alphaDownloads = "https://github.com/celestia-sora/vivianapp-releases/releases/download/Alpha"

    private fun alphaAsset(sequence: Int, url: String = "$alphaDownloads/vivianlab-alpha.$sequence.apk",
        digest: String = fakeDigest, size: Long = 1_024L): JSONObject =
        JSONObject().put("name", "vivianlab-alpha.$sequence.apk").put("browser_download_url", url)
            .put("size", size).put("digest", "sha256:$digest")

    private fun alphaJson(vararg assets: JSONObject, tag: String = "Alpha", draft: Boolean = false,
        prerelease: Boolean = true): String =
        JSONObject().put("tag_name", tag).put("draft", draft).put("prerelease", prerelease)
            .put("assets", JSONArray().apply { assets.forEach { put(it) } }).toString()

    @Test
    fun alphaChoosesHighestNumericSequenceAndKeepsItsMetadataSeparateFromStable() {
        val store = InMemoryUpdateStore().apply {
            // Simulate an old app that persisted legacy stable metadata and a 24h throttle.
            cachedReleaseJson = releaseJson()
            updateEtag = "\"stable-legacy\""
            lastUpdateCheckAt = 10_000L
        }
        val endpoints = mutableListOf<String>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            endpoints += request.url.toString()
            assertNull(request.header("Authorization"))
            assertNull(request.header("Cookie"))
            if (request.url.toString() == alphaEndpoint) {
                if (request.header("If-None-Match") == "\"alpha\"") {
                    response(request, 304, "")
                } else {
                    assertNull(request.header("If-None-Match"))
                    response(request, 200, alphaJson(alphaAsset(10), alphaAsset(2), alphaAsset(9)), "\"alpha\"")
                }
            } else {
                assertEquals(AppUpdater.DEFAULT_LATEST_RELEASE_URL, request.url.toString())
                assertNull(request.header("If-None-Match"))
                response(request, 200, releaseJson(), "\"stable\"")
            }
        }.build()
        val updater = AppUpdater(store, apiClient = client)
        val result = updater.checkForUpdate("1.2.0-alpha.9", manual = false, nowMs = 10_001L) as UpdateCheckResult.Available
        assertEquals("Alpha", result.release.tagName)
        assertEquals("1.2.0-alpha.10", result.release.versionName)
        assertEquals("vivianlab-alpha.10.apk", result.release.assetName)
        assertEquals(result, updater.checkForUpdate("1.2.0-alpha.9", manual = true, nowMs = 10_002L))
        assertEquals(UpdateCheckResult.UpToDate, updater.checkForUpdate("1.2.0-alpha.11", manual = true, nowMs = 10_003L))
        val stable = updater.checkForUpdate("1.1.1", manual = false, nowMs = 10_004L) as UpdateCheckResult.Available
        assertEquals("1.1.2", stable.release.versionName)
        assertEquals(listOf(alphaEndpoint, alphaEndpoint, alphaEndpoint, AppUpdater.DEFAULT_LATEST_RELEASE_URL), endpoints)
    }

    @Test
    fun alphaRejectsWrongReleaseStateAndMalformedNewestAssetWithoutFallback() {
        val fixtures = listOf(
            alphaJson(alphaAsset(3), tag = "alpha") to UpdateErrorKind.HTTP,
            alphaJson(alphaAsset(3), tag = "v1.2.0") to UpdateErrorKind.HTTP,
            alphaJson(alphaAsset(3), draft = true) to UpdateErrorKind.HTTP,
            alphaJson(alphaAsset(3), prerelease = false) to UpdateErrorKind.HTTP,
            alphaJson(alphaAsset(3, digest = "invalid"), alphaAsset(2)) to UpdateErrorKind.NO_APK_ASSET,
            alphaJson(alphaAsset(3, url = "$alphaDownloads/vivianlab-alpha.2.apk"), alphaAsset(2)) to UpdateErrorKind.NO_APK_ASSET,
            alphaJson(alphaAsset(3, url = "https://elsewhere.invalid/vivianlab-alpha.3.apk")) to UpdateErrorKind.NO_APK_ASSET,
            alphaJson(alphaAsset(3, size = 151L * 1_024 * 1_024)) to UpdateErrorKind.NO_APK_ASSET,
            alphaJson(JSONObject().put("name", "vivianlab.apk")) to UpdateErrorKind.NO_APK_ASSET,
        )
        for ((fixture, expected) in fixtures) {
            val api = OkHttpClient.Builder().addInterceptor { chain ->
                assertEquals(alphaEndpoint, chain.request().url.toString())
                response(chain.request(), 200, fixture)
            }.build()
            val result = AppUpdater(InMemoryUpdateStore(), apiClient = api)
                .checkForUpdate("1.2.0-alpha.1", manual = true) as UpdateCheckResult.Error
            assertEquals(expected, result.kind)
        }
    }

    @Test
    fun alphaDownloadAndRecoveredInstallCannotCrossChannels() {
        val payload = "alpha-payload"
        val hash = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray()).joinToString("") { "%02x".format(it) }
        val name = "vivianlab-alpha.2.apk"
        val url = "$alphaDownloads/$name"
        val release = AppReleaseInfo("Alpha", "1.2.0-alpha.2", "", url, name, payload.length.toLong(), hash)
        var requests = 0
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requests++
            assertEquals(url, chain.request().url.toString())
            response(chain.request(), 200, payload)
        }.build()
        val updater = AppUpdater(InMemoryUpdateStore(), downloadClient = client)
        val cache = tempFolder.newFolder("alpha")
        val stable = AppReleaseInfo(publicTag, "1.1.2", "", publicAsset, publicName, payload.length.toLong(), hash)
        for ((installed, candidate) in listOf("1.1.1" to release, "1.2.0-alpha.1" to stable,
            "1.2.0-alpha.2" to release, "1.2.0-alpha.1" to release.copy(versionName = "1.2.0-alpha.3"))) {
            val rejected = runCatching {
                updater.downloadApk(candidate, cache, { _, _ -> }, currentVersion = installed)
            }.exceptionOrNull() as UpdateDownloadException
            assertEquals(UpdateErrorKind.HTTP, rejected.kind)
        }
        assertEquals(0, requests)
        val file = updater.downloadApk(release, cache, { _, _ -> }, currentVersion = "1.2.0-alpha.1")
        assertEquals(payload, file.readText())
        assertNotNull(updater.recoverPendingUpdate("1.2.0-alpha.1", cache))
        assertNull(updater.recoverPendingUpdate("1.1.1", cache))
        assertFalse(file.exists())
        assertTrue(AppUpdater.matchesUpdateVersionNames("1.2.0-alpha.9", "1.2.0-alpha.10", "1.2.0-alpha.10"))
        assertFalse(AppUpdater.matchesUpdateVersionNames("1.2.0-alpha.9", "1.2.0-alpha.11", "1.2.0-alpha.10"))
        assertFalse(AppUpdater.matchesUpdateVersionNames("1.2.0-alpha.9", "1.2.1", "1.2.1"))
    }
    @Test
    fun rcSelectsHighestNumericBuildAndDoesNotReuseAlphaMetadata() {
        val endpoint = alphaEndpoint.removeSuffix("Alpha") + "RC"
        val downloads = alphaDownloads.removeSuffix("Alpha") + "RC"
        fun asset(n: Int) = alphaAsset(n, url = "$downloads/vivianlab-rc.$n.apk").put("name", "vivianlab-rc.$n.apk")
        val store = InMemoryUpdateStore().apply {
            updateMetadataEndpoint = alphaEndpoint
            updateEtag = "alpha-etag"
            cachedReleaseJson = alphaJson(alphaAsset(99))
            updateBackoffUntil = 100_000L
        }
        var body = alphaJson(asset(3), asset(10), asset(9), alphaAsset(99), tag = "RC")
        var requests = 0
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            assertEquals(endpoint, req.url.toString())
            assertNull(req.header("Authorization"))
            assertNull(req.header("Cookie"))
            if (++requests == 2) {
                assertEquals("rc-etag", req.header("If-None-Match"))
                response(req, 304, "")
            } else {
                if (requests == 1) assertNull(req.header("If-None-Match"))
                response(req, 200, body, "rc-etag")
            }
        }.build()
        val updater = AppUpdater(store, apiClient = client)
        val result = updater.checkForUpdate("2.0.0-rc.9", true, 1000L) as UpdateCheckResult.Available
        assertEquals("2.0.0-rc.10", result.release.versionName)
        assertEquals("$downloads/vivianlab-rc.10.apk", result.release.downloadUrl)
        assertEquals(result, updater.checkForUpdate("2.0.0-rc.9", true, 1001L))
        assertEquals(UpdateCheckResult.UpToDate, updater.checkForUpdate("2.0.0-rc.10", true, 1002L))
        for (bad in listOf(alphaJson(asset(10)), alphaJson(asset(10), tag = "RC", draft = true),
            alphaJson(asset(10), tag = "RC", prerelease = false),
            alphaJson(asset(10).put("digest", "invalid"), asset(9), tag = "RC"),
            alphaJson(alphaAsset(11), tag = "RC"))) {
            body = bad
            assertTrue(updater.checkForUpdate("2.0.0-rc.1", true, 1003L) is UpdateCheckResult.Error)
        }
    }

    @Test
    fun rcRecoveryAndInstallerRequireSameLaneAndExactArchiveVersion() {
        val payload = "rc payload"
        val sha = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray()).joinToString("") { "%02x".format(it) }
        val name = "vivianlab-rc.2.apk"
        val url = alphaDownloads.removeSuffix("Alpha") + "RC/$name"
        val release = AppReleaseInfo("RC", "2.0.0-rc.2", "", url, name, payload.length.toLong(), sha)
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            assertEquals(url, chain.request().url.toString())
            response(chain.request(), 200, payload)
        }.build()
        val updater = AppUpdater(InMemoryUpdateStore(), downloadClient = client)
        val cache = tempFolder.newFolder("rc")
        for (other in listOf("1.2.0-alpha.4", "1.1.1")) {
            assertFalse(AppUpdater.matchesUpdateVersionNames(other, release.versionName, release.versionName))
            assertFalse(AppUpdater.matchesUpdateVersionNames("2.0.0-rc.1", other, other))
            updater.downloadApk(release, cache, { _, _ -> }, currentVersion = "2.0.0-rc.1")
            assertNotNull(updater.recoverPendingUpdate("2.0.0-rc.1", cache))
            assertNull(updater.recoverPendingUpdate(other, cache))
        }
        assertFalse(AppUpdater.matchesUpdateVersionNames("2.0.0-rc.1", "2.0.0-rc.3", release.versionName))
        assertTrue(AppUpdater.matchesUpdateVersionNames("2.0.0-rc.1", release.versionName, release.versionName))
    }

    @Test
    fun semverComparisonHandlesMultiDigitAndPrefixes() {
        assertTrue(AppUpdater.isNewerVersion("1.0.0", "v1.0.1"))
        assertTrue(AppUpdater.isNewerVersion("1.0.2", "v1.0.10"))
        assertTrue(AppUpdater.isNewerVersion("1.0.9", "1.1.0"))
        assertTrue(AppUpdater.isNewerVersion("1.0.1-rc1", "v1.0.1"))

        assertFalse(AppUpdater.isNewerVersion("1.0.1", "v1.0.1"))
        assertFalse(AppUpdater.isNewerVersion("1.1.0", "v1.0.9"))
        assertFalse(AppUpdater.isNewerVersion("1.0.1", "v1.0.1-beta"))
        assertFalse(AppUpdater.isNewerVersion("1.0.0", "invalid-tag"))
    }

    @Test
    fun assetSelectionPrefersReleaseApkAndSkipsDebug() {
        val assets = JSONArray()
            .put(
                JSONObject()
                    .put("name", "app-debug.apk")
                    .put("browser_download_url", "https://github.com/celestia-sora/vivianapp/releases/download/v1.0.1/app-debug.apk")
                    .put("size", 24_000_000L)
            )
            .put(
                JSONObject()
                    .put("name", "vivian-v1.0.1.apk")
                    .put("browser_download_url", "https://github.com/celestia-sora/vivianapp/releases/download/v1.0.1/vivian-v1.0.1.apk")
                    .put("size", 16_800_000L)
                    .put("digest", "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef")
            )

        val selected = AppUpdater.selectApkAsset(assets)
        assertNotNull(selected)
        assertEquals("vivian-v1.0.1.apk", selected?.name)
        assertEquals(16_800_000L, selected?.sizeBytes)
        assertEquals("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", selected?.sha256)
    }

    @Test
    fun throttleRespects24HoursAndCachesWithEtag() {
        val store = InMemoryUpdateStore()
        val requestCount = AtomicInteger(0)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val releaseJson = JSONObject()
            .put("tag_name", "v1.0.1")
            .put("body", "Bug fixes")
            .put("draft", false)
            .put("prerelease", false)
            .put(
                "assets",
                JSONArray().put(
                    JSONObject()
                        .put("name", "vivian-v1.0.1.apk")
                        .put("browser_download_url", "https://github.com/celestia-sora/vivianapp/releases/download/v1.0.1/vivian-v1.0.1.apk")
                        .put("size", 1024L)
                )
            )
            .toString()

        server.createContext("/releases/latest") { exchange ->
            requestCount.incrementAndGet()
            val ifNoneMatch = exchange.requestHeaders.getFirst("If-None-Match")
            if (ifNoneMatch == "\"etag-101\"") {
                exchange.sendResponseHeaders(304, -1)
                exchange.close()
                return@createContext
            }
            val bytes = releaseJson.toByteArray()
            exchange.responseHeaders.add("ETag", "\"etag-101\"")
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()

        try {
            val url = "http://127.0.0.1:${server.address.port}/releases/latest"
            val updater = AppUpdater(store = store, latestReleaseUrl = url)

            val t0 = 1_700_000_000_000L
            val first = updater.checkForUpdate("1.0.0", manual = false, nowMs = t0)
            assertTrue(first is UpdateCheckResult.Available)
            assertEquals(1, requestCount.get())
            assertEquals("\"etag-101\"", store.updateEtag)

            // Auto check 1 hour later must be throttled without hitting the network.
            val throttled = updater.checkForUpdate("1.0.0", manual = false, nowMs = t0 + 3_600_000L)
            assertEquals(UpdateCheckResult.Throttled, throttled)
            assertEquals(1, requestCount.get())

            // Manual check bypasses throttle, sends If-None-Match, and reads cached release on 304.
            val manualCheck = updater.checkForUpdate("1.0.0", manual = true, nowMs = t0 + 3_600_000L)
            assertTrue(manualCheck is UpdateCheckResult.Available)
            assertEquals(2, requestCount.get())

            // Same version returns UpToDate.
            val upToDate = updater.checkForUpdate("1.0.1", manual = true, nowMs = t0 + 4_000_000L)
            assertEquals(UpdateCheckResult.UpToDate, upToDate)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun rateLimitUsesSeparateBackoffWithoutConsumingSuccessWindow() {
        val store = InMemoryUpdateStore()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val attempts = AtomicInteger(0)
        server.createContext("/releases/latest") { exchange ->
            attempts.incrementAndGet()
            exchange.responseHeaders.add("Retry-After", "120")
            val msg = "rate limit".toByteArray()
            exchange.sendResponseHeaders(403, msg.size.toLong())
            exchange.responseBody.use { it.write(msg) }
        }
        server.start()

        try {
            val updater = AppUpdater(
                store = store,
                latestReleaseUrl = "http://127.0.0.1:${server.address.port}/releases/latest",
            )
            val result = updater.checkForUpdate("1.0.0", manual = true, nowMs = 1_700_000_000_000L)
            assertTrue(result is UpdateCheckResult.Error)
            assertEquals(UpdateErrorKind.RATE_LIMITED, (result as UpdateCheckResult.Error).kind)
            assertEquals(0L, store.lastUpdateCheckAt)
            assertEquals(1_700_000_120_000L, store.updateBackoffUntil)
            assertEquals(UpdateCheckResult.Throttled, updater.checkForUpdate("1.0.0", false, 1_700_000_119_000L))
            assertEquals(UpdateCheckResult.Error(UpdateErrorKind.RATE_LIMITED), updater.checkForUpdate("1.0.0", true, 1_700_000_119_000L))
            assertEquals(1, attempts.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun downloadApkVerifiesSha256AndCleansUpOnIncompleteTransfer() {
        val store = InMemoryUpdateStore()
        val payload = ByteArray(64 * 1024) { (it % 251).toByte() }
        val sha256 = MessageDigest.getInstance("SHA-256")
            .digest(payload)
            .joinToString("") { "%02x".format(it) }

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/good.apk") { exchange ->
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
        }
        server.start()

        val truncatedServer = ServerSocket(0, 1, InetSocketAddress("127.0.0.1", 0).address)
        val truncatedThread = thread(start = true) {
            truncatedServer.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader()
                while (reader.readLine().orEmpty().isNotEmpty()) {
                    // Consume HTTP request headers.
                }
                val out = socket.getOutputStream()
                out.write("HTTP/1.1 200 OK\r\nContent-Length: 4096\r\n\r\n".toByteArray())
                out.write(ByteArray(128) { 1 })
                out.flush()
            }
        }

        try {
            val updater = AppUpdater(store = store, latestReleaseUrl = "http://127.0.0.1:${server.address.port}/releases/latest")
            val updatesDir = tempFolder.newFolder("updates")

            val goodRelease = AppReleaseInfo(
                tagName = "v1.0.1",
                versionName = "1.0.1",
                notes = "Release",
                downloadUrl = "http://127.0.0.1:${server.address.port}/good.apk",
                assetName = "vivian-v1.0.1.apk",
                sizeBytes = payload.size.toLong(),
                sha256 = sha256,
            )
            var lastProgress = 0L
            val apkFile = updater.downloadApk(
                release = goodRelease,
                updatesDir = updatesDir,
                onProgress = { downloaded, _ -> lastProgress = downloaded },
                currentVersion = "1.0.0",
            )
            assertTrue(apkFile.isFile)
            assertEquals(payload.size.toLong(), lastProgress)
            assertEquals(apkFile.absolutePath, store.pendingUpdateApkPath)

            // Recovering on old version returns pending update; recovering on 1.0.1 cleans it up.
            assertNotNull(updater.recoverPendingUpdate("1.0.0", updatesDir))
            assertNull(updater.recoverPendingUpdate("1.0.1", updatesDir))
            assertFalse(apkFile.exists())

            // Truncated transfer fails cleanly and leaves no .part file behind.
            val badRelease = goodRelease.copy(
                tagName = "v1.0.2",
                versionName = "1.0.2",
                downloadUrl = "http://127.0.0.1:${truncatedServer.localPort}/truncated.apk",
                sizeBytes = 4096L,
                sha256 = null,
            )
            var threw = false
            try {
                updater.downloadApk(badRelease, updatesDir, onProgress = { _, _ -> }, currentVersion = "1.0.0")
            } catch (error: UpdateDownloadException) {
                threw = true
                assertTrue(
                    error.kind == UpdateErrorKind.INCOMPLETE ||
                        error.kind == UpdateErrorKind.DOWNLOAD_FAILED
                )
            }
            assertTrue(threw)
            assertEquals(0, updatesDir.listFiles()?.size ?: 0)
        } finally {
            server.stop(0)
            runCatching { truncatedServer.close() }
            truncatedThread.join(2000)
        }
    }
}
