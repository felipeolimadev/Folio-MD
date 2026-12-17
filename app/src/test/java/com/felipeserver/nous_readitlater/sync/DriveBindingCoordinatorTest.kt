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
        var generation = 0L
        fun reopen() = DriveBindingTransition(
            readSession = { session },
            readBinding = { binding },
            readGeneration = { generation },
            bind = { id -> calls += "bind:$id"; binding = id },
            unbind = { id -> calls += "unbind:$id"; if (binding == id) binding = null },
            activate = { account ->
                calls += "activate"
                if (failActivation) error("interrupted activation")
                generation = DriveSessionGeneration.next(generation)
                session = account
            },
            schedule = { id -> calls += "schedule:$id" },
            clearSession = {
                calls += "clear"
                if (failClear) error("interrupted disconnect")
                generation = DriveSessionGeneration.next(generation)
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
        val interruptedAttempt = fixture.reopen().beginAuthorization(a, "interrupted")
        assertTrue(runCatching {
            fixture.reopen().completeAuthorization(interruptedAttempt, "interrupted")
        }.isFailure)
        assertEquals(a.id, fixture.binding)
        assertNull(fixture.session)
        fixture.failActivation = false
        assertNull(fixture.reopen().reconcile())
        val retry = fixture.reopen().beginAuthorization(a, "retry")
        fixture.reopen().completeAuthorization(retry, "retry")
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
        assertTrue(runCatching { fixture.reopen().beginAuthorization(b, "unconfirmed-switch") }.isFailure)
        assertEquals(a, fixture.session)
        assertEquals(a.id, fixture.binding)
        assertTrue(fixture.calls.isEmpty())
    }

    @Test fun delayedConsentCompletesOnlyForTheOriginalSession() = runBlocking {
        val fixture = Fixture(null, null)
        val transition = fixture.reopen()
        val attempt = transition.beginAuthorization(a, "attempt-a")
        assertEquals(0L, attempt.expectedGeneration)
        val connected = transition.completeAuthorization(attempt, "attempt-a")
        assertEquals(a, connected)
        assertEquals(a, fixture.session)
        assertEquals(a.id, fixture.binding)
    }

    @Test fun delayedConsentIsRejectedAfterDisconnectAndReconnectToSameAccount() = runBlocking {
        val fixture = Fixture(a, a.id)
        val transition = fixture.reopen()
        val attempt = transition.beginAuthorization(a, "attempt-old")
        transition.disconnect(a.id)
        val reconnect = transition.beginAuthorization(a, "reconnect")
        transition.completeAuthorization(reconnect, "reconnect")
        assertNotEquals(attempt.expectedGeneration, fixture.generation)
        assertTrue(runCatching {
            transition.completeAuthorization(attempt, "attempt-old")
        }.isFailure)
        assertEquals(a, fixture.session)
        assertEquals(a.id, fixture.binding)
    }

    @Test fun callbackFromAnotherAttemptCannotCompleteCurrentConsent() = runBlocking {
        val fixture = Fixture(null, null)
        val transition = fixture.reopen()
        val attempt = transition.beginAuthorization(a, "attempt-current")
        assertTrue(runCatching {
            transition.completeAuthorization(attempt, "attempt-stale")
        }.isFailure)
        assertNull(fixture.session)
        assertNull(fixture.binding)
    }

    @Test fun consentCannotSwitchAnAlreadyConnectedAccount() = runBlocking {
        val fixture = Fixture(a, a.id)
        val transition = fixture.reopen()
        val attempt = transition.beginAuthorization(a, "attempt-a")
        transition.disconnect(a.id)
        val reconnect = transition.beginAuthorization(b, "attempt-b")
        transition.completeAuthorization(reconnect, "attempt-b")
        assertTrue(runCatching {
            transition.completeAuthorization(attempt, "attempt-a")
        }.isFailure)
        assertEquals(b, fixture.session)
        assertEquals(b.id, fixture.binding)
    }

    @Test fun reauthorizationOfTheCurrentAccountSchedulesWithoutCreatingANewGeneration() = runBlocking {
        val fixture = Fixture(a, a.id).apply { generation = 4L }
        val transition = fixture.reopen()
        val attempt = transition.beginAuthorization(a, "reauth")
        val before = fixture.generation
        assertEquals(a, transition.completeAuthorization(attempt, "reauth"))
        assertEquals(before, fixture.generation)
        assertEquals(listOf("schedule:account-a"), fixture.calls)
    }

}
