package com.celestiasora.vivian.ui

/**
 * Main-thread, one-shot bridge between CameraX callbacks and an explicit Companion send.
 * Closing an instance permanently invalidates its callbacks. Reopening uses a new instance.
 */
internal class LiveFrameRelay {
    internal class Ticket(val matchesDraft: () -> Boolean, val send: () -> Unit)
    private var requested: Ticket? = null
    private var preparing: Ticket? = null
    var open = true
        private set

    fun request(matchesDraft: () -> Boolean, send: () -> Unit): Boolean {
        if (!open || requested != null || preparing != null || !matchesDraft()) return false
        requested = Ticket(matchesDraft, send)
        return true
    }

    fun captured(): Ticket? {
        val ticket = requested ?: return null
        requested = null
        preparing = ticket
        return ticket
    }

    fun owns(ticket: Ticket) = open && preparing === ticket

    fun accepts(ticket: Ticket) = owns(ticket) && ticket.matchesDraft()

    fun finish(ticket: Ticket, prepared: Boolean) {
        if (preparing !== ticket) return
        val dispatch = prepared && accepts(ticket)
        preparing = null
        if (dispatch) ticket.send()
    }

    fun failed() {
        requested = null
        preparing = null
    }

    fun close() {
        open = false
        failed()
    }
}
