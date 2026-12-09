package com.example.decibelmeter.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * 基于 AudioRecord 的实时环境分贝采集与估算器。
 *
 * 注意：不同 Android 设备的麦克风硬件灵敏度、自动增益控制（AGC）及频响特性存在差异，
 * 在未经专业声级计（SPL Meter）逐台校准的情况下，本类输出的数值属于「相对/估算分贝」，
 * 适合日常环境噪音趋势参考，不可替代专业声学测量仪器。
 */
class AudioDecibelMonitor(
    private val sampleRate: Int = 44100,
    private val calibrationOffsetDb: Float = 94f,
    private val smoothingAlpha: Float = 0.22f
) {

    /**
     * 持续采集 PCM 音频流并输出平滑后的估算分贝值（范围 0f ~ 120f）。
     * 调用方需确保已获得 android.permission.RECORD_AUDIO 权限。
     */
    @SuppressLint("MissingPermission")
    fun observeDecibels(): Flow<Float> = flow {
        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufferSize == AudioRecord.ERROR || minBufferSize == AudioRecord.ERROR_BAD_VALUE) {
            throw IllegalStateException("无法获取有效的 AudioRecord 缓冲区大小")
        }

        // 取较大缓冲区以保证读取稳定，每次读取约 1024~2048 样本
        val bufferSizeInBytes = maxOf(minBufferSize, 4096)
        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSizeInBytes
        )

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            throw IllegalStateException("AudioRecord 初始化失败，请检查麦克风是否被占用")
        }

        val buffer = ShortArray(bufferSizeInBytes / 2)
        var smoothedDb = 30f
        var hasInitialSample = false

        try {
            audioRecord.startRecording()
            while (currentCoroutineContext().isActive) {
                val readCount = audioRecord.read(buffer, 0, buffer.size)
                if (readCount > 0) {
                    val rawDb = calculateRelativeDb(buffer, readCount)
                    smoothedDb = if (!hasInitialSample) {
                        hasInitialSample = true
                        rawDb
                    } else {
                        smoothingAlpha * rawDb + (1f - smoothingAlpha) * smoothedDb
                    }
                    emit(smoothedDb.coerceIn(0f, 120f))
                }
            }
        } finally {
            try {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            } catch (_: IllegalStateException) {
                // 忽略停止时的状态异常，确保资源释放
            }
            audioRecord.release()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * 计算一帧 16-bit PCM 数据的均方根振幅（RMS），并映射为相对分贝值。
     */
    private fun calculateRelativeDb(samples: ShortArray, count: Int): Float {
        var sumSquares = 0.0
        for (i in 0 until count) {
            val sample = samples[i].toDouble()
            sumSquares += sample * sample
        }
        val rms = sqrt(sumSquares / count)
        // 16-bit PCM 满刻度最大值为 32767，加入下限保护防止 log10(0)
        val normalizedRms = (rms / 32767.0).coerceAtLeast(1e-6)
        val dbFs = 20.0 * log10(normalizedRms)
        return (dbFs.toFloat() + calibrationOffsetDb).coerceIn(0f, 120f)
    }
}
