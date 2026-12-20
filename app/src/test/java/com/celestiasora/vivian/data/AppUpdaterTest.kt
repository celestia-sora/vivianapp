package com.celestiasora.vivian.data

import com.sun.net.httpserver.HttpServer
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
        override var updateEtag: String? = null
        override var cachedReleaseJson: String? = null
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

    @Test
    fun authenticatesOnlyExactVivianUpdatePaths() {
        val canonical = "https://vivianlabs.vercel.app/api/android/releases/download/v1.2.3"
        assertTrue(AppUpdater.isVivianReleaseUrl(canonical, "v1.2.3"))
        assertFalse(AppUpdater.isVivianReleaseUrl(canonical, "v1.2.4"))
        assertFalse(AppUpdater.isVivianReleaseUrl(canonical + "?redirect=elsewhere", "v1.2.3"))
        assertFalse(AppUpdater.isVivianReleaseUrl(canonical.replace(".app/", ".app.example/"), "v1.2.3"))
    }

    @Test
    fun privateChannelFailureIsNotReportedAsUpToDate() {
        val store = InMemoryUpdateStore()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            assertEquals(AppUpdater.DEFAULT_LATEST_RELEASE_URL, request.url.toString())
            assertEquals("Bearer test-fixture-token", request.header("Authorization"))
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(404)
                .message("Not found").body("{}".toResponseBody()).build()
        }.build()
        val result = AppUpdater(store, apiClient = client, vivianSession = { "test-fixture-token" })
            .checkForUpdate("1.1.0", manual = true)
        assertEquals(UpdateCheckResult.Error(UpdateErrorKind.CHANNEL_UNAVAILABLE), result)
        assertEquals(0L, store.lastUpdateCheckAt)
        assertEquals(UpdateCheckResult.Error(UpdateErrorKind.SIGN_IN_REQUIRED),
            AppUpdater(store).checkForUpdate("1.1.0", manual = true))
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
    fun rateLimitDoesNotConsumeThrottleWindow() {
        val store = InMemoryUpdateStore()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/releases/latest") { exchange ->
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
                updater.downloadApk(badRelease, updatesDir, onProgress = { _, _ -> })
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
