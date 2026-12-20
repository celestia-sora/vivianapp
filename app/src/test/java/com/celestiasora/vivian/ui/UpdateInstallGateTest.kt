package com.celestiasora.vivian.ui

import org.junit.Assert.*
import org.junit.Test

class UpdateInstallGateTest {
    private data class Dialog(val file: String)

    @Test fun duplicateTapsAreSuppressedAndIdenticalLookingNewDialogIsNotTheOriginal() {
        val gate = UpdateInstallGate<Dialog>()
        val original = Dialog("apk")
        val ticket = requireNotNull(gate.begin(original))
        assertNull(gate.begin(original))
        assertTrue(gate.accepts(ticket, original))
        assertFalse(gate.accepts(ticket, Dialog("apk")))
        gate.finish(ticket)
        assertFalse(gate.accepts(ticket, original))
    }

    @Test fun dismissInvalidatesAnInFlightResultAndRetainsSlotUntilItReturns() {
        val gate = UpdateInstallGate<Dialog>()
        val state = Dialog("apk")
        val old = requireNotNull(gate.begin(state))
        gate.invalidate()
        assertFalse(gate.accepts(old, state))
        assertNull(gate.begin(state))
        gate.finish(old)
        val fresh = requireNotNull(gate.begin(state))
        gate.finish(old)
        assertTrue(gate.accepts(fresh, state))
    }

    @Test fun claimedInstallerBlocksValidationAndDuplicateLaunchUntilAppReturns() {
        val gate = UpdateInstallGate<Dialog>()
        assertTrue(gate.installerOpened())
        assertFalse(gate.installerOpened())
        assertNull(gate.begin(Dialog("apk")))
        gate.installerReturned()
        assertNotNull(gate.begin(Dialog("apk")))
    }
}
