package com.aoimelody.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Filtro biquad de pico (RBJ cookbook) con estado por canal. */
class PeakingFilter(sampleRate: Float, freq: Float, gainDb: Float, q: Float, channels: Int) {
    private val b0: Double
    private val b1: Double
    private val b2: Double
    private val a1: Double
    private val a2: Double
    private val x1 = DoubleArray(channels)
    private val x2 = DoubleArray(channels)
    private val y1 = DoubleArray(channels)
    private val y2 = DoubleArray(channels)

    init {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2 * PI * freq / sampleRate
        val alpha = sin(w0) / (2 * q)
        val cw = cos(w0)
        val a0 = 1 + alpha / a
        b0 = (1 + alpha * a) / a0
        b1 = (-2 * cw) / a0
        b2 = (1 - alpha * a) / a0
        a1 = (-2 * cw) / a0
        a2 = (1 - alpha / a) / a0
    }

    fun process(x: Double, ch: Int): Double {
        val y = b0 * x + b1 * x1[ch] + b2 * x2[ch] - a1 * y1[ch] - a2 * y2[ch]
        x2[ch] = x1[ch]; x1[ch] = x
        y2[ch] = y1[ch]; y1[ch] = y
        return y
    }
}

class EqChain(sampleRate: Float, channels: Int, gains: FloatArray, freqs: FloatArray) {
    private val filters: Array<PeakingFilter> = gains.indices
        .filter { kotlin.math.abs(gains[it]) > 0.05f && freqs[it] < sampleRate * 0.45f }
        .map { PeakingFilter(sampleRate, freqs[it], gains[it], 1.1f, channels) }
        .toTypedArray()

    val isEmpty: Boolean get() = filters.isEmpty()

    fun process(x: Double, ch: Int): Double {
        var v = x
        for (f in filters) v = f.process(v, ch)
        return v
    }
}

/** FFT radix-2 iterativa in-place. */
class Fft(val n: Int) {
    private val levels = Integer.numberOfTrailingZeros(n)
    private val cosT = DoubleArray(n / 2) { cos(2 * PI * it / n) }
    private val sinT = DoubleArray(n / 2) { sin(2 * PI * it / n) }
    private val window = DoubleArray(n) { 0.5 - 0.5 * cos(2 * PI * it / (n - 1)) }
    val re = DoubleArray(n)
    val im = DoubleArray(n)

    fun applyWindow() { for (i in 0 until n) re[i] *= window[i] }

    fun transform() {
        for (i in 0 until n) {
            val j = Integer.reverse(i) ushr (32 - levels)
            if (j > i) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var size = 2
        while (size <= n) {
            val half = size / 2
            val step = n / size
            var i = 0
            while (i < n) {
                var k = 0
                for (j in i until i + half) {
                    val l = j + half
                    val tre = re[l] * cosT[k] + im[l] * sinT[k]
                    val tim = -re[l] * sinT[k] + im[l] * cosT[k]
                    re[l] = re[j] - tre
                    im[l] = im[j] - tim
                    re[j] += tre
                    im[j] += tim
                    k += step
                }
                i += size
            }
            size *= 2
        }
    }

    fun magnitude(i: Int): Double = sqrt(re[i] * re[i] + im[i] * im[i])
}
