package com.celestiasora.vivian.ui

import org.junit.Assert.*
import org.junit.Test

class LiveFrameRelayTest {
    @Test fun acceptsOnlyOneFrameAndSendsOnceAfterPreparation() {
        val relay = LiveFrameRelay()
        var sends = 0
        assertNull(relay.captured())
        assertTrue(relay.request({ true }) { sends++ })
        assertFalse(relay.request({ true }) { sends++ })
        val ticket = relay.captured()!!
        assertNull(relay.captured())
        assertFalse(relay.request({ true }) { sends++ })
        assertEquals(0, sends)
        assertTrue(relay.accepts(ticket))
        relay.finish(ticket, true)
        relay.finish(ticket, true)
        assertEquals(1, sends)
    }
    @Test fun closingAtAnyStageNeverSends() {
        val relay = LiveFrameRelay()
        assertTrue(relay.request({ true }) { fail() })
        relay.close()
        assertNull(relay.captured())
        assertFalse(relay.request({ true }) { fail() })

        val other = LiveFrameRelay()
        assertTrue(other.request({ true }) { fail() })
        val ticket = other.captured()!!
        other.close()
        assertFalse(other.accepts(ticket))
        other.finish(ticket, true)
    }
    @Test fun changedRecipientOrDraftAndFailedPreparationCannotSend() {
        val relay = LiveFrameRelay()
        var current = true
        assertTrue(relay.request({ current }) { fail() })
        val first = relay.captured()!!
        current = false
        assertFalse(relay.accepts(first))
        relay.finish(first, true)
        assertFalse(relay.request({ current }) { fail() })
        current = true
        assertTrue(relay.request({ current }) { fail() })
        val second = relay.captured()!!
        relay.finish(second, false)
        assertTrue(relay.request({ true }) { fail() })
        relay.failed()
        assertNull(relay.captured())
    }
}
