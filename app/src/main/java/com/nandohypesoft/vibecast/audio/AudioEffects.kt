package com.nandohypesoft.vibecast.audio

import kotlin.math.abs

class AudioEffects {
    private var delayBuffer = ShortArray(44100)
    private var writePos = 0
    var echoEnabled = false
    var echoFeedback = 0.4f
    var delayMs = 250

    var boostEnabled = false
    var boostLevel = 1.5f

    var gateEnabled = false
    var gateThreshold = 500

    // Equalizador 3 Bandas (Bass, Mid, Treble)
    var eqEnabled = false
    var bassGain = 1.0f   // 0.5f até 2.0f
    var midGain = 1.0f    // 0.5f até 2.0f
    var trebleGain = 1.0f // 0.5f até 2.0f

    private var lowVal = 0f
    private var highVal = 0f

    fun process(buffer: ShortArray, length: Int) {
        for (i in 0 until length) {
            var sample = buffer[i].toFloat()

            if (gateEnabled && abs(sample) < gateThreshold) {
                sample = 0f
            }

            if (boostEnabled) {
                sample *= boostLevel
            }

            // Equalizador Simples (Baixos, Médios, Agudos)
            if (eqEnabled) {
                // Filtro passa-baixo simples para graves
                lowVal = lowVal + 0.1f * (sample - lowVal)
                // Filtro passa-alta simples para agudos
                val high = sample - lowVal
                highVal = highVal + 0.3f * (high - highVal)
                // Médios é o restante
                val mid = sample - lowVal - highVal

                sample = (lowVal * bassGain) + (mid * midGain) + (highVal * trebleGain)
            }

            var intSample = sample.toInt().coerceIn(-32768, 32767)

            if (echoEnabled) {
                val delaySamples = (delayMs * 44.1f).toInt().coerceIn(1, delayBuffer.size - 1)
                val readPos = (writePos - delaySamples + delayBuffer.size) % delayBuffer.size
                val delayedSample = delayBuffer[readPos]
                
                val newSample = (intSample + (delayedSample * echoFeedback)).toInt().coerceIn(-32768, 32767)
                intSample = newSample
                
                delayBuffer[writePos] = newSample.toShort()
            } else {
                delayBuffer[writePos] = 0
            }

            writePos = (writePos + 1) % delayBuffer.size
            buffer[i] = intSample.toShort()
        }
    }
}
