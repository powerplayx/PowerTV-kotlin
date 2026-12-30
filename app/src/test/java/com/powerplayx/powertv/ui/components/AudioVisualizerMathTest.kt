package com.powerplayx.powertv.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioVisualizerMathTest {
    @Test
    fun radioVisualizerDefaultsToNoneWithoutASavedChoice() {
        assertEquals(AudioVisualizerMode.NONE, resolveInitialAudioVisualizerMode(null))
        assertEquals(AudioVisualizerMode.NONE, resolveInitialAudioVisualizerMode(""))
        assertEquals(AudioVisualizerMode.NONE, resolveInitialAudioVisualizerMode("UNKNOWN"))
    }

    @Test
    fun radioVisualizerRestoresAValidSavedChoice() {
        assertEquals(AudioVisualizerMode.WAVE, resolveInitialAudioVisualizerMode("WAVE"))
        assertEquals(AudioVisualizerMode.EQ, resolveInitialAudioVisualizerMode("EQ"))
        assertEquals(AudioVisualizerMode.NONE, resolveInitialAudioVisualizerMode("NONE"))
    }

    @Test
    fun visualizerModeCyclesForwardAndBackward() {
        assertEquals(AudioVisualizerMode.EQ, AudioVisualizerMode.WAVE.next())
        assertEquals(AudioVisualizerMode.NONE, AudioVisualizerMode.EQ.next())
        assertEquals(AudioVisualizerMode.WAVE, AudioVisualizerMode.NONE.next())
        assertEquals(AudioVisualizerMode.NONE, AudioVisualizerMode.WAVE.previous())
        assertEquals(AudioVisualizerMode.WAVE, AudioVisualizerMode.EQ.previous())
        assertEquals(AudioVisualizerMode.EQ, AudioVisualizerMode.NONE.previous())
    }

    @Test
    fun waveformMapsUnsignedBytesToSignedRange() {
        val samples = AudioVisualizerMath.waveform(
            byteArrayOf(0.toByte(), 128.toByte(), 255.toByte()),
        )
        assertEquals(3, samples.size)
        assertEquals(-1f, samples[0], 0.001f)
        assertEquals(0f, samples[1], 0.001f)
        assertEquals(127f / 128f, samples[2], 0.001f)
    }

    @Test
    fun spectrumConvertsFftEnergyIntoBoundedBars() {
        val silentBars = AudioVisualizerMath.spectrum(ByteArray(512))
        assertEquals(AudioVisualizerMath.BAR_COUNT, silentBars.size)
        assertTrue(silentBars.all { it == 0f })

        val fft = ByteArray(512)
        // Real and imaginary parts for a few low/mid frequency bins.
        for (bin in 2..10) {
            fft[2 * bin] = 100.toByte()
            fft[2 * bin + 1] = 100.toByte()
        }
        val bars = AudioVisualizerMath.spectrum(fft)
        assertEquals(AudioVisualizerMath.BAR_COUNT, bars.size)
        assertTrue(bars.any { it > 0.1f })
        assertTrue(bars.all { it in 0f..1f })
    }

    @Test
    fun visualizerModeCyclesWaveEqNoneThenWave() {
        assertEquals(AudioVisualizerMode.EQ, AudioVisualizerMode.WAVE.next())
        assertEquals(AudioVisualizerMode.NONE, AudioVisualizerMode.EQ.next())
        assertEquals(AudioVisualizerMode.WAVE, AudioVisualizerMode.NONE.next())
    }
}
