package app.ytaudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioPickTest {
    private data class S(val kbps: Int, val original: Boolean = true)
    private fun pick(list: List<S>, saver: Boolean) = AudioPick.choose(list, { it.kbps }, { it.original }, saver)

    @Test fun bestQualityTakesTheHighestBitrate() =
        assertEquals(S(160), pick(listOf(S(48), S(128), S(160)), saver = false))

    @Test fun dataSaverTakesTheLowestKnownBitrate() =
        assertEquals(S(48), pick(listOf(S(160), S(48), S(128)), saver = true))

    @Test fun dataSaverIgnoresUnknownBitrates() =
        assertEquals(S(70), pick(listOf(S(-1), S(70), S(128)), saver = true))

    @Test fun prefersTheOriginalTrackOverBetterDubs() =
        assertEquals(S(128), pick(listOf(S(128, true), S(256, false)), saver = false))

    @Test fun fallsBackToDubsWhenNothingIsMarkedOriginal() =
        assertEquals(S(256, false), pick(listOf(S(128, false), S(256, false)), saver = false))

    @Test fun nothingPlayableGivesNull() = assertNull(pick(emptyList(), saver = false))
}

class AudioPickCompatTest {
    /** A stream with a codec flag: [aac] = AAC in M4A (plays everywhere), otherwise WebM/Opus. */
    private data class S(val kbps: Int, val aac: Boolean)
    private fun pick(list: List<S>, saver: Boolean = false, compat: Boolean) =
        AudioPick.choose(list, { it.kbps }, { true }, saver, universal = { it.aac }, universalOnly = compat)

    private val streams = listOf(S(160, aac = false), S(128, aac = true), S(70, aac = false), S(48, aac = true))

    @Test fun normalModeStillTakesTheBestStream() = assertEquals(S(160, false), pick(streams, compat = false))

    @Test fun compatModeTakesTheBestAac() = assertEquals(S(128, true), pick(streams, compat = true))

    @Test fun compatModeWithSaverTakesTheLowestAac() = assertEquals(S(48, true), pick(streams, saver = true, compat = true))

    @Test fun compatModeNeverLeavesYouWithNothing() =
        assertEquals(S(160, false), pick(listOf(S(160, false), S(70, false)), compat = true))   // no AAC offered: use what exists
}
