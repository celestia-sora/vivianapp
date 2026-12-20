package com.celestiasora.vivian.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class NativePluginApiTest {
    private val zone = ZoneId.of("Asia/Bangkok")

    @Test
    fun tasksReadKeepsOnlyBoundedPlainTitlesAndDates() {
        val body = JSONObject().put("connected", true).put("moreAvailable", true).put("tasks", JSONArray()
            .put(JSONObject().put("id", "never-display").put("title", "Inbox\u202e\n item")
                .put("dueDate", "2026-12-20").put("description", "never-display")))
        val result = NativePluginApi.parseRead(body, VivianPlugin.TASKS, PluginRange.NEXT30, zone)!!
        assertEquals(listOf(PluginRow("Inbox   item", "2026-12-20")), result.rows)
        assertTrue(result.more)
        assertNull(result.window)
    }

    @Test
    fun rejectsUnexpectedOrOversizedRowsInsteadOfReportingEmpty() {
        val mail = JSONObject().put("title", "Subject")
        val oversized = JSONArray(List(6) { mail })
        assertNull(NativePluginApi.parseRead(JSONObject().put("connected", true).put("items", oversized),
            VivianPlugin.GMAIL, PluginRange.NEXT30, zone))
        assertNull(NativePluginApi.parseRead(JSONObject().put("connected", false).put("items", JSONArray()),
            VivianPlugin.GMAIL, PluginRange.NEXT30, zone))
    }

    @Test
    fun calendarRequiresPrimaryAndAConsistentWindow() {
        val window = JSONObject().put("calendar", "primary").put("range", "next7")
            .put("timeZone", zone.id).put("firstDay", "2026-12-20").put("lastDay", "2026-12-26")
        val body = JSONObject().put("connected", true).put("calendarWindow", window).put("items", JSONArray()
            .put(JSONObject().put("title", "All day").put("start", "2026-12-20").put("end", "2026-12-21"))
            .put(JSONObject().put("title", "Timed").put("start", "2026-12-20T00:30:00Z")))
        val result = NativePluginApi.parseRead(body, VivianPlugin.CALENDAR, PluginRange.NEXT7, zone)!!
        assertEquals(PluginWindow(LocalDate.parse("2026-12-20"), LocalDate.parse("2026-12-26"), zone), result.window)
        assertEquals(listOf(PluginRow("All day", "2026-12-20"), PluginRow("Timed", "2026-12-20 07:30")), result.rows)
        assertNull(NativePluginApi.parseRead(body, VivianPlugin.CALENDAR, PluginRange.NEXT30, zone))
        window.put("calendar", "unexpected")
        assertNull(NativePluginApi.parseRead(body, VivianPlugin.CALENDAR, PluginRange.NEXT7, zone))
    }
}
