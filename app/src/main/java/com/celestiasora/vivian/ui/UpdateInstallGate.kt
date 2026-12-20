package com.celestiasora.vivian.ui

/**
 * Main-thread state for a single off-thread install validation and one external installer handoff.
 * A cancelled validation retains its slot until the blocking archive call returns.
 */
internal class UpdateInstallGate<S : Any> {
    class Ticket<S : Any> internal constructor(internal val expected: S) {
        internal var invalidated = false
    }

    private var active: Ticket<S>? = null
    private var installerOpen = false
    val busy: Boolean get() = active != null || installerOpen

    fun begin(expected: S): Ticket<S>? {
        if (busy) return null
        return Ticket(expected).also { active = it }
    }

    fun accepts(ticket: Ticket<S>, current: S): Boolean =
        active === ticket && !ticket.invalidated && ticket.expected === current

    fun finish(ticket: Ticket<S>) {
        if (active === ticket) active = null
    }

    fun invalidate() {
        active?.invalidated = true
    }

    fun installerOpened(): Boolean {
        if (busy) return false
        installerOpen = true
        return true
    }

    fun installerReturned() {
        installerOpen = false
    }
}
