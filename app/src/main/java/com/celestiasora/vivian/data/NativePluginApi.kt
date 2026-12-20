package com.celestiasora.vivian.data

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

internal enum class VivianPlugin(val key: String, val label: String, val webPath: String, val maxRows: Int) {
    TASKS("tasks", "Google Tasks", "/integrations/google-tasks", 5),
    CALENDAR("calendar", "Google Calendar", "/integrations/workspace/calendar", 10),
    GMAIL("gmail", "Gmail", "/integrations/workspace/gmail", 5),
}

internal enum class PluginRange(val wireName: String, val days: Long) {
    TODAY("today", 1), NEXT7("next7", 7), NEXT30("next30", 30), NEXT90("next90", 90), PAST30("past30", 30),
}

internal enum class PluginStatus { CONNECTED, DISCONNECTED, UNAVAILABLE, SIGN_IN, RETRY }

internal data class PluginRow(val title: String, val dates: String?)
internal data class PluginWindow(val firstDay: LocalDate, val lastDay: LocalDate, val zone: ZoneId)
internal sealed interface PluginRead {
    data class Results(val rows: List<PluginRow>, val more: Boolean, val window: PluginWindow?) : PluginRead
    data class Error(val status: PluginStatus) : PluginRead
}

internal object NativePluginApi {
    const val ORIGIN = "https://vivianlabs.vercel.app"
    private const val MAX_BYTES = 24L * 1024
    private val jsonType = "application/json".toMediaType()
    private val hasBearer = Regex("[!-~]{1,4096}")
    private val unsafeText = Regex("[\\u0000-\\u001f\\u007f\\u202a-\\u202e\\u2066-\\u2069]")

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .connectTimeout(8, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun status(token: String?, plugin: VivianPlugin): PluginStatus {
        if (token == null || !hasBearer.matches(token)) return PluginStatus.SIGN_IN
        val reply = request(token, plugin, false, null)
        if (reply.code != 200) return errorStatus(reply.code)
        return when (reply.body?.opt("connected")) {
            true -> PluginStatus.CONNECTED
            false -> PluginStatus.DISCONNECTED
            else -> PluginStatus.RETRY
        }
    }

    suspend fun read(token: String?, plugin: VivianPlugin, range: PluginRange, zone: ZoneId): PluginRead {
        if (token == null || !hasBearer.matches(token)) return PluginRead.Error(PluginStatus.SIGN_IN)
        val input = if (plugin == VivianPlugin.CALENDAR) JSONObject().put("range", range.wireName).put("timeZone", zone.id) else null
        val reply = request(token, plugin, true, input)
        if (reply.code != 200) return PluginRead.Error(errorStatus(reply.code))
        return parseRead(reply.body, plugin, range, zone) ?: PluginRead.Error(PluginStatus.RETRY)
    }

    internal fun parseRead(body: JSONObject?, plugin: VivianPlugin, range: PluginRange, zone: ZoneId): PluginRead.Results? {
        if (body?.opt("connected") != true) return null
        val isCalendar = plugin == VivianPlugin.CALENDAR
        val window = if (isCalendar) {
            val info = body.optJSONObject("calendarWindow") ?: return null
            if (info.optString("calendar") != "primary" || info.optString("range") != range.wireName) return null
            val effective = runCatching { ZoneId.of(info.optString("timeZone")) }.getOrNull() ?: return null
            if (zone.rules != effective.rules) return null
            val first = day(info.opt("firstDay")) ?: return null
            val last = day(info.opt("lastDay")) ?: return null
            if (first.plusDays(range.days - 1) != last) return null
            PluginWindow(first, last, effective)
        } else null
        val array = body.optJSONArray(if (plugin == VivianPlugin.TASKS) "tasks" else "items") ?: return null
        if (array.length() > plugin.maxRows) return null
        val rows = (0 until array.length()).map { index ->
            val item = array.optJSONObject(index) ?: return null
            val rawTitle = item.opt("title") as? String ?: return null
            val title = rawTitle.replace(unsafeText, " ").trim().take(180)
            val dates = when (plugin) {
                VivianPlugin.TASKS -> {
                    val scheduled = day(item.opt("scheduledDate"))
                    val due = day(item.opt("dueDate"))
                    scheduled?.let { d ->
                        val time = (item.opt("scheduledTime") as? String)?.takeIf { it.matches(Regex("[0-9]{2}:[0-9]{2}(?::[0-9]{2})?")) }
                        listOfNotNull(d.toString(), time).joinToString(" ")
                    } ?: due?.toString()
                }
                VivianPlugin.CALENDAR -> calendarDates(item, window!!.zone)
                VivianPlugin.GMAIL -> stamp(item.opt("date"), zone)
            }
            PluginRow(title, dates)
        }
        return PluginRead.Results(rows, body.opt("moreAvailable") == true, window)
    }

    private fun day(raw: Any?) = (raw as? String)?.let {
        if (!it.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) null else runCatching { LocalDate.parse(it) }.getOrNull()
    }
    private fun stamp(raw: Any?, zone: ZoneId): String? {
        val value = (raw as? String)?.takeIf { it.length <= 64 } ?: return null
        day(value)?.let { return it.toString() }
        val parsed = runCatching { OffsetDateTime.parse(value).atZoneSameInstant(zone).toLocalDateTime() }.getOrNull()
            ?: runCatching { java.time.LocalDateTime.parse(value) }.getOrNull()
        return parsed?.let { it.toLocalDate().toString() + " " + it.toLocalTime().toString().take(5) }
    }
    private fun calendarDates(item: JSONObject, zone: ZoneId): String? {
        val allDay = day(item.opt("start"))
        if (allDay != null) {
            val last = day(item.opt("end"))?.takeIf { it.isAfter(allDay) }?.minusDays(1) ?: allDay
            return if (allDay == last) allDay.toString() else "$allDay – $last"
        }
        val start = stamp(item.opt("start"), zone) ?: return null
        val end = stamp(item.opt("end"), zone)
        return if (end == null || end == start) start else "$start – $end"
    }

    private fun errorStatus(code: Int) = when (code) {
        401 -> PluginStatus.SIGN_IN
        403, 404 -> PluginStatus.UNAVAILABLE
        409 -> PluginStatus.DISCONNECTED
        else -> PluginStatus.RETRY
    }

    private data class Reply(val code: Int, val body: JSONObject?)

    private suspend fun request(token: String, plugin: VivianPlugin, read: Boolean, payload: JSONObject?): Reply =
        suspendCancellableCoroutine { continuation ->
            val action = if (read) "read" else "status"
            val request = Request.Builder()
                .url("$ORIGIN/api/android/plugins/${plugin.key}/$action")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .post((payload?.toString() ?: "").toRequestBody(if (payload != null) jsonType else null))
                .build()
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resume(Reply(503, null))
                }
                override fun onResponse(call: Call, response: Response) {
                    val result = response.use {
                        if (it.code != 200) Reply(it.code, null) else Reply(it.code, runCatching {
                            val body = it.body ?: return@runCatching null
                            if (body.contentLength() > MAX_BYTES) return@runCatching null
                            val source = body.source()
                            val buffer = Buffer()
                            while (buffer.size <= MAX_BYTES) {
                                if (source.read(buffer, minOf(4096L, MAX_BYTES + 1 - buffer.size)) < 0L) break
                            }
                            if (buffer.size > MAX_BYTES) null else JSONObject(buffer.readUtf8())
                        }.getOrNull())
                    }
                    if (continuation.isActive) continuation.resume(result)
                }
            })
        }
}
