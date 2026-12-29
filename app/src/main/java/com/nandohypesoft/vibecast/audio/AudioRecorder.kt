package com.nandohypesoft.vibecast.audio

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.*

class AudioRecorder(private val context: Context) {
    private var outputStream: FileOutputStream? = null
    private var file: File? = null
    var isRecording = false
        private set

    private var sampleRate = 44100
    private var channels = 1
    private var totalAudioLen: Long = 0
    private var totalDataLen: Long = 0

    fun startRecording(): String? {
        if (isRecording) return null
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "VibeCast_Rec_$timeStamp.wav"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/VibeCast")
                }
                val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    outputStream = resolver.openOutputStream(uri) as FileOutputStream?
                }
            } else {
                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val vibeDir = File(musicDir, "VibeCast")
                if (!vibeDir.exists()) vibeDir.mkdirs()
                file = File(vibeDir, fileName)
                outputStream = FileOutputStream(file)
            }

            if (outputStream != null) {
                writeWavHeader(outputStream!!, 0, sampleRate, channels)
                isRecording = true
                totalAudioLen = 0
                totalDataLen = 0
                Log.d("AudioRecorder", "Started recording to WAV")
                return fileName
            }
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error starting recording", e)
        }
        return null
    }

    fun writeData(data: ShortArray, length: Int) {
        if (!isRecording || outputStream == null) return
        try {
            val byteBuffer = ByteBuffer.allocate(length * 2)
            byteBuffer.order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until length) {
                byteBuffer.putShort(data[i])
            }
            outputStream?.write(byteBuffer.array())
            totalAudioLen += (length * 2)
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error writing audio data", e)
        }
    }

    fun stopRecording() {
        if (!isRecording) return
        isRecording = false
        try {
            outputStream?.close()
            outputStream = null

            if (file != null && file!!.exists()) {
                totalDataLen = totalAudioLen + 36
                val raf = java.io.RandomAccessFile(file, "rw")
                raf.seek(4)
                raf.write(intToByteArray(totalDataLen.toInt()))
                raf.seek(40)
                raf.write(intToByteArray(totalAudioLen.toInt()))
                raf.close()
            }
            Log.d("AudioRecorder", "Stopped recording. Total audio len: $totalAudioLen")
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error stopping recording", e)
        }
    }

    private fun writeWavHeader(out: FileOutputStream, totalAudioLen: Long, sampleRate: Int, channels: Int) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * channels * 16 / 8

        val header = ByteArray(44)
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        header[16] = 16
        header[17] = 0
        header[18] = 0
        header[19] = 0
        header[20] = 1
        header[21] = 0
        header[22] = channels.toByte()
        header[23] = 0
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (channels * 16 / 8).toByte()
        header[33] = 0
        header[34] = 16
        header[35] = 0
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'e'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

        out.write(header, 0, 44)
    }

    private fun intToByteArray(i: Int): ByteArray {
        val b = ByteArray(4)
        b[0] = (i and 0xff).toByte()
        b[1] = ((i shr 8) and 0xff).toByte()
        b[2] = ((i shr 16) and 0xff).toByte()
        b[3] = ((i shr 24) and 0xff).toByte()
        return b
    }
}
