package org.schabi.newpipe.player.helper

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerHelperResumeRewindTest {
    @Test
    fun `no rewind when disabled`() {
        assertEquals(0, PlayerHelper.calculateResumeRewindMillis(0, 0))
        assertEquals(0, PlayerHelper.calculateResumeRewindMillis(3_600_000, 0))
    }

    @Test
    fun `no rewind after short pauses`() {
        assertEquals(0, PlayerHelper.calculateResumeRewindMillis(0, 30_000))
        assertEquals(0, PlayerHelper.calculateResumeRewindMillis(9_999, 30_000))
    }

    @Test
    fun `rewind grows with the pause duration`() {
        assertEquals(2_000, PlayerHelper.calculateResumeRewindMillis(10_000, 30_000))
        assertEquals(6_000, PlayerHelper.calculateResumeRewindMillis(60_000, 30_000))
        assertEquals(12_000, PlayerHelper.calculateResumeRewindMillis(120_000, 30_000))
    }

    @Test
    fun `rewind never exceeds the limit`() {
        assertEquals(30_000, PlayerHelper.calculateResumeRewindMillis(300_000, 30_000))
        assertEquals(30_000, PlayerHelper.calculateResumeRewindMillis(86_400_000, 30_000))
        assertEquals(5_000, PlayerHelper.calculateResumeRewindMillis(60_000, 5_000))
    }
}
