package com.example.voice

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

private const val TAG = "VoiceCloneEngine"

data class VoiceAcousticAnalysis(
    val durationSec: Float,
    val estimatedPitchHz: Float,
    val pitchMultiplier: Float,
    val rateMultiplier: Float,
    val rmsDb: Float,
    val recommendedGeminiVoice: String
)

fun estimatePitchHzFromPcm(samples: ShortArray, sampleRate: Int): Float {
    if (samples.size < sampleRate / 10 || sampleRate <= 0) return 155f
    val minLag = (sampleRate / 340).coerceAtLeast(20)
    val maxLag = (sampleRate / 75).coerceAtMost(samples.size / 2)
    if (maxLag <= minLag) return 155f

    val windowSize = minOf(samples.size - maxLag, sampleRate / 4)
    if (windowSize <= 0) return 155f

    var energy = 0.0
    for (i in 0 until windowSize) {
        val v = samples[i].toDouble()
        energy += v * v
    }
    if (energy < 1e5) return 155f

    var bestLag = -1
    var bestCorr = 0.0
    for (lag in minLag..maxLag) {
        var corr = 0.0
        for (i in 0 until windowSize step 2) {
            corr += samples[i].toDouble() * samples[i + lag].toDouble()
        }
        if (corr > bestCorr) {
            bestCorr = corr
            bestLag = lag
        }
    }
    if (bestLag <= 0) return 155f
    return (sampleRate.toFloat() / bestLag.toFloat()).coerceIn(75f, 340f)
}

fun selectRecommendedGeminiVoiceForPitch(pitchHz: Float): String = when {
    pitchHz < 118f -> "Charon"
    pitchHz < 142f -> "Fenrir"
    pitchHz < 168f -> "Puck"
    pitchHz < 195f -> "Zephyr"
    else -> "Aoede"
}

fun createWavBytesFromPcm(
    pcmData: ByteArray,
    sampleRate: Int = 24000,
    channels: Int = 1,
    bitsPerSample: Int = 16
): ByteArray {
    val byteRate = sampleRate * channels * bitsPerSample / 8
    val blockAlign = channels * bitsPerSample / 8
    val dataSize = pcmData.size
    val totalDataLen = 36 + dataSize

    val out = ByteArrayOutputStream(44 + dataSize)
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(totalDataLen)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16) // Subchunk1Size for PCM
    header.putShort(1.toShort()) // AudioFormat PCM = 1
    header.putShort(channels.toShort())
    header.putInt(sampleRate)
    header.putInt(byteRate)
    header.putShort(blockAlign.toShort())
    header.putShort(bitsPerSample.toShort())
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(dataSize)
    out.write(header.array())
    out.write(pcmData)
    return out.toByteArray()
}

fun parsePcmRateFromMime(mimeType: String, defaultRate: Int = 24000): Int {
    val match = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
    return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 8000..96000 } ?: defaultRate
}

class VoiceCloneEngine(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val voiceDir: File
        get() = File(context.filesDir, "cloned_voices").apply { mkdirs() }

    private var activeRecorder: MediaRecorder? = null
    private var recordingFile: File? = null

    suspend fun copyAudioUriToPrivateFile(uri: Uri, voiceName: String): File = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri)
        val ext = displayName.substringAfterLast('.', "m4a").lowercase().takeIf { it.length in 2..5 } ?: "m4a"
        val safeBase = voiceName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "voice" }
        val outFile = File(voiceDir, "${safeBase}_${System.currentTimeMillis()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Unable to read selected audio file.")
        if (outFile.length() == 0L) {
            outFile.delete()
            throw IllegalStateException("Selected audio file is empty.")
        }
        outFile
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx) ?: "voice_sample.m4a"
            }
        }
        return uri.lastPathSegment ?: "voice_sample.m4a"
    }

    fun startRecordingSample(voiceName: String): File {
        stopRecordingSampleSafely()
        val safeBase = voiceName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "arfin_sample" }
        val outFile = File(voiceDir, "${safeBase}_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(outFile.absolutePath)
            prepare()
            start()
        }
        activeRecorder = recorder
        recordingFile = outFile
        return outFile
    }

    fun stopRecordingSample(): File? {
        val file = recordingFile
        stopRecordingSampleSafely()
        return file?.takeIf { it.exists() && it.length() > 0L }
    }

    private fun stopRecordingSampleSafely() {
        runCatching { activeRecorder?.stop() }
        runCatching { activeRecorder?.release() }
        activeRecorder = null
        recordingFile = null
    }

    suspend fun analyzeAudioSample(file: File): VoiceAcousticAnalysis = withContext(Dispatchers.IO) {
        var durationSec = 0f
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            durationSec = durMs / 1000f
            retriever.release()
        }

        val decoded = decodePcmPreview(file)
        if (decoded != null) {
            val (samples, sampleRate, decodedDurationSec) = decoded
            val finalDur = if (durationSec > 0f) durationSec else decodedDurationSec
            val pitchHz = estimatePitchHzFromPcm(samples, sampleRate)
            val rms = computeRmsDb(samples)
            val pitchMult = (pitchHz / 155f).coerceIn(0.72f, 1.38f)
            val rateMult = when {
                pitchHz > 190f -> 1.03f
                pitchHz < 120f -> 0.96f
                else -> 1.0f
            }
            return@withContext VoiceAcousticAnalysis(
                durationSec = finalDur,
                estimatedPitchHz = pitchHz,
                pitchMultiplier = pitchMult,
                rateMultiplier = rateMult,
                rmsDb = rms,
                recommendedGeminiVoice = selectRecommendedGeminiVoiceForPitch(pitchHz)
            )
        }

        VoiceAcousticAnalysis(
            durationSec = durationSec.coerceAtLeast(1f),
            estimatedPitchHz = 155f,
            pitchMultiplier = 1.0f,
            rateMultiplier = 1.0f,
            rmsDb = -18f,
            recommendedGeminiVoice = "Aoede"
        )
    }

    private fun computeRmsDb(samples: ShortArray): Float {
        if (samples.isEmpty()) return -30f
        var sumSq = 0.0
        for (s in samples) {
            val norm = s / 32768.0
            sumSq += norm * norm
        }
        val rms = sqrt(sumSq / samples.size).coerceAtLeast(1e-6)
        return (20.0 * log10(rms)).toFloat()
    }

    private fun decodePcmPreview(file: File): Triple<ShortArray, Int, Float>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val maxSamples = sampleRate * 6
            val collected = ArrayList<Short>(minOf(maxSamples, 132_300))
            var sawInputEos = false
            var sawOutputEos = false

            while (!sawOutputEos && collected.size < maxSamples) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val chunk = ShortArray(shortBuf.remaining())
                        shortBuf.get(chunk)
                        val step = channelCount.coerceAtLeast(1)
                        var idx = 0
                        while (idx < chunk.size && collected.size < maxSamples) {
                            collected.add(chunk[idx])
                            idx += step
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEos = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && sawInputEos) {
                    break
                }
            }
            Triple(collected.toShortArray(), sampleRate, durationUs / 1_000_000f)
        } catch (e: Exception) {
            Log.w(TAG, "PCM preview decode skipped: ${e.message}")
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun cloneVoiceWithElevenLabs(
        apiKey: String,
        voiceName: String,
        sampleFile: File
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotBlank()) { "ElevenLabs API key is required for neural voice cloning." }
        require(sampleFile.exists() && sampleFile.length() > 0L) { "Voice sample file not found." }

        val mediaType = when (sampleFile.extension.lowercase()) {
            "wav" -> "audio/wav".toMediaTypeOrNull()
            "mp3" -> "audio/mpeg".toMediaTypeOrNull()
            "ogg" -> "audio/ogg".toMediaTypeOrNull()
            else -> "audio/mp4".toMediaTypeOrNull()
        }

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("name", voiceName.ifBlank { "ARFIN Custom Voice" })
            .addFormDataPart("description", "Cloned voice created inside ARFIN AI Assistant")
            .addFormDataPart("files", sampleFile.name, sampleFile.asRequestBody(mediaType))
            .build()

        val req = Request.Builder()
            .url("https://api.elevenlabs.io/v1/voices/add")
            .header("xi-api-key", cleanKey)
            .post(body)
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("ElevenLabs clone failed (HTTP ${resp.code}): ${raw.take(240)}")
            }
            val voiceId = JSONObject(raw).optString("voice_id")
            if (voiceId.isBlank()) {
                throw IllegalStateException("ElevenLabs did not return a voice_id.")
            }
            voiceId
        }
    }

    suspend fun synthesizeWithElevenLabs(
        apiKey: String,
        voiceId: String,
        text: String,
        outFile: File
    ): File = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val json = JSONObject().apply {
            put("text", text.take(2500))
            put("model_id", "eleven_multilingual_v2")
            put("voice_settings", JSONObject().apply {
                put("stability", 0.45)
                put("similarity_boost", 0.86)
            })
        }
        val req = Request.Builder()
            .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
            .header("xi-api-key", cleanKey)
            .header("Accept", "audio/mpeg")
            .post(json.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty().take(220)
                throw IllegalStateException("ElevenLabs TTS failed (HTTP ${resp.code}): $err")
            }
            val bytes = resp.body?.bytes() ?: throw IllegalStateException("Empty audio response from ElevenLabs.")
            FileOutputStream(outFile).use { it.write(bytes) }
            outFile
        }
    }
}
