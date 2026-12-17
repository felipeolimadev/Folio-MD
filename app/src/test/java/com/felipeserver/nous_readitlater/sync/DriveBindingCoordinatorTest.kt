package com.felipeserver.nous_readitlater.sync

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DriveBindingCoordinatorTest {
    private val a = DriveAccount("account-a", "a@example.test")
    private val b = DriveAccount("account-b", "b@example.test")

    private class Fixture(var session: DriveAccount?, var binding: String?) {
        val calls = mutableListOf<String>()
        val durableLibrary = listOf("article", "note", "pending-operation")
        var failActivation = false
        var failClear = false
        fun reopen() = DriveBindingTransition(
            readSession = { session },
            readBinding = { binding },
            bind = { id -> calls += "bind:$id"; binding = id },
            unbind = { id -> calls += "unbind:$id"; if (binding == id) binding = null },
            activate = { account ->
                calls += "activate"
                if (failActivation) error("interrupted activation")
                session = account
            },
            clearSession = {
                calls += "clear"
                if (failClear) error("interrupted disconnect")
                session = null
            },
        )
    }

    @Test fun matchingBindingRemainsUntouched() = runBlocking {
        val fixture = Fixture(a, a.id)
        assertEquals(a, fixture.reopen().reconcile())
        assertTrue(fixture.calls.isEmpty())
    }

    @Test fun splitBindingsFailClosedWithoutAutomaticallyBindingEitherAccount() = runBlocking {
        for (fixture in listOf(Fixture(null, a.id), Fixture(a, null), Fixture(a, b.id))) {
            assertNull(fixture.reopen().reconcile())
            assertNull(fixture.binding)
            assertNull(fixture.session)
            assertTrue(fixture.calls.none { it.startsWith("bind:") || it == "activate" })
            assertEquals(listOf("article", "note", "pending-operation"), fixture.durableLibrary)
        }
    }

    @Test fun interruptionDuringConnectRequiresExplicitReconnection() = runBlocking {
        val fixture = Fixture(null, null)
        fixture.failActivation = true
        assertTrue(runCatching { fixture.reopen().connect(a) }.isFailure)
        assertEquals(a.id, fixture.binding)
        assertNull(fixture.session)
        fixture.failActivation = false
        assertNull(fixture.reopen().reconcile())
        fixture.reopen().connect(a)
        assertEquals(a, fixture.session)
        assertEquals(a.id, fixture.binding)
    }

    @Test fun disconnectUnbindsFirstAndReopenRepairsInterruptedClear() = runBlocking {
        val fixture = Fixture(a, a.id)
        fixture.failClear = true
        assertTrue(runCatching { fixture.reopen().disconnect(a.id) }.isFailure)
        assertEquals(listOf("unbind:account-a", "clear"), fixture.calls)
        assertNull(fixture.binding)
        assertEquals(a, fixture.session)
        fixture.failClear = false
        assertNull(fixture.reopen().reconcile())
        assertNull(fixture.session)
    }

    @Test fun staleDisconnectAndUnconfirmedSwitchCannotReplaceValidBinding() = runBlocking {
        val fixture = Fixture(a, a.id)
        fixture.reopen().disconnect(b.id)
        assertTrue(runCatching { fixture.reopen().connect(b) }.isFailure)
        assertEquals(a, fixture.session)
        assertEquals(a.id, fixture.binding)
        assertTrue(fixture.calls.isEmpty())
    }
}
