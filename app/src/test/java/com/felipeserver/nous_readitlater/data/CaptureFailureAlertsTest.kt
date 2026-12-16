package com.felipeserver.nous_readitlater.data

import org.junit.Assert.*
import org.junit.Test
import com.felipeserver.nous_readitlater.data.CaptureFailureAlerts.Action

class CaptureFailureAlertsTest {
    @Test fun disabledDeniedAndEmptyAlwaysCancel() {
        assertEquals(Action.Cancel, CaptureFailureAlerts.decide(2, false, true, 0, false))
        assertEquals(Action.Cancel, CaptureFailureAlerts.decide(2, true, false, 0, false))
        assertEquals(Action.Cancel, CaptureFailureAlerts.decide(0, true, true, 2, true))
    }

    @Test fun oneAggregateUpdatesWithoutRepostingDismissedUnchangedAlerts() {
        assertEquals(Action.Post, CaptureFailureAlerts.decide(1, true, true, 0, false))
        assertEquals(Action.Keep, CaptureFailureAlerts.decide(1, true, true, 1, false))
        assertEquals(Action.Keep, CaptureFailureAlerts.decide(1, true, true, 1, true))
        assertEquals(Action.Post, CaptureFailureAlerts.decide(2, true, true, 1, false))
        assertEquals(Action.Post, CaptureFailureAlerts.decide(1, true, true, 2, true))
        assertEquals(Action.Keep, CaptureFailureAlerts.decide(1, true, true, 2, false))
        assertEquals(Action.Post, CaptureFailureAlerts.decide(1, true, true, 1, false, force = true))
    }

    @Test fun notificationCopyOnlyContainsAggregateCount() {
        assertEquals("1 captura precisa de atenção. Toque para revisar.", CaptureFailureAlerts.message(1))
        assertEquals("3 capturas precisam de atenção. Toque para revisar.", CaptureFailureAlerts.message(3))
    }
}
