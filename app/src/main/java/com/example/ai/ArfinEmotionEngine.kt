package com.example.ai

import com.example.data.local.ArfinSettings
import kotlin.math.roundToInt

/**
 * Stateful Emotion & Feeling Engine for ARFIN AI (Maya-style).
 * Tracks dynamic emotional warmth (-100 to +100) and mood transitions
 * when the user teases, scolds, compliments, apologizes, or speaks lovingly.
 */
data class EmotionUpdateResult(
    val mood: String,
    val score: Int,
    val reason: String,
    val emoji: String,
    val bengaliLabel: String,
    val pitchFactor: Float,
    val rateFactor: Float
)

object ArfinEmotionEngine {

    private val angerTriggers = listOf(
        "rag", "ragao", "rago", "rag kor", "raag", "রাগ", "রাগা", "রাগো", "খাপ্পা",
        "stupid", "idiot", "dumb", "useless", "trash", "bakwas", "faltu", "ফালতু",
        "baje", "বাজে", "gadha", "গাধা", "pagol", "পাগল", "chup", "চুপ", "shut up",
        "get lost", "hate you", "ghrina", "ঘৃণা", "bad ai", "behave", "boka", "বোকা",
        "bokachoda", "harami", "bal", "kutta", "moron", "annoying", "worst", "pathetic",
        "kharap", "খারাপ", "nasty", "irritating", "dhur", "ধুর", "ja bhag", "ভাগ"
    )

    private val hurtTriggers = listOf(
        "kotha bolbo na", "কথা বলবো না", "chole jao", "চলে যাও", "ignore", "don't care",
        "do not care", "hurt", "kosto", "কষ্ট", "mon kharap", "মন খারাপ", "ekla", "একা",
        "careless", "vule gechis", "ভুলে গেছিস", "dorkar nai", "দরকার নাই", "leave me",
        "bye forever", "break up", "tui ke", "তুই কে"
    )

    private val apologyAndPacifyTriggers = listOf(
        "sorry", "maaf", "মাফ", "khoma", "ক্ষমা", "rag bhango", "rag vango", "রাগ ভাঙো",
        "রাগ ভাঙ্গো", "রাগ ভাঙ", "rag komao", "রাগ কমাও", "manao", "মানাও", "ar korbo na",
        "আর করবো না", "bhul hoye", "ভুল হয়ে", "ভুল হয়ে", "forgive", "please", "plz",
        "shono na", "শোনো না", "rag koro na", "রাগ করো না", "sorry na", "সরি", "দুঃখিত",
        "obhiman koro na", "অভিমান করো না", "babu", "janu", "jaan", "bondhu", "বন্ধু"
    )

    private val warmLoveTriggers = listOf(
        "love you", "bhalobashi", "ভালোবাসি", "ভালবাসি", "valobashi", "valo", "ভালো",
        "nice", "sweet", "cute", "sundor", "সুন্দর", "awesome", "amazing", "best",
        "thank", "thanks", "ধন্যবাদ", "shukriya", "miss you", "মিস", "happy", "খুশি",
        "smart", "genius", "darun", "দারুণ", "osthir", "অস্থির", "adore", "caring",
        "good morning", "good night", "kemon acho", "কেমন আছো", "ki koro", "কি করো"
    )

    fun evaluateUserMessage(
        userMessage: String,
        currentMood: String,
        currentScore: Int
    ): EmotionUpdateResult {
        val text = userMessage.trim().lowercase()
        var score = currentScore.coerceIn(-100, 100)
        var reason = "Natural conversation"

        val apologyHits = apologyAndPacifyTriggers.count { it in text }
        var cleanedForAnger = text
        apologyAndPacifyTriggers.forEach { phrase ->
            cleanedForAnger = cleanedForAnger.replace(phrase, " ")
        }
        val angerHits = angerTriggers.count { it in cleanedForAnger }
        val hurtHits = hurtTriggers.count { it in cleanedForAnger }
        val warmHits = warmLoveTriggers.count { it in text }

        when {
            apologyHits > 0 && angerHits == 0 -> {
                val boost = if (score < 0) (42 + apologyHits * 14).coerceAtMost(80) else (18 + apologyHits * 8)
                score = (score + boost).coerceIn(-100, 100)
                reason = if (currentScore < 0) "User sincerely apologized and pacified ARFIN" else "User spoke kindly"
            }
            angerHits > 0 -> {
                val drop = (26 + angerHits * 14).coerceAtMost(55)
                score = (score - drop).coerceIn(-100, 100)
                reason = if (score <= -35) "User provoked or scolded ARFIN" else "User used harsh words"
            }
            hurtHits > 0 -> {
                val drop = (20 + hurtHits * 10).coerceAtMost(42)
                score = (score - drop).coerceIn(-100, 100)
                reason = "User sounded cold or hurtful"
            }
            apologyHits > 0 -> {
                val boost = 25
                score = (score + boost).coerceIn(-100, 100)
                reason = "User tried to make up"
            }
            warmHits > 0 -> {
                val boost = (14 + warmHits * 9).coerceAtMost(35)
                score = (score + boost).coerceIn(-100, 100)
                reason = "Warm, appreciative, or affectionate words"
            }
            else -> {
                // Gentle natural drift back toward neutral-warm when user chats normally
                score = when {
                    score < -15 -> (score + 5).coerceAtMost(0)
                    score > 75 -> (score - 2).coerceAtLeast(65)
                    else -> score
                }
            }
        }

        val mood = when {
            score <= -55 -> "Angry"
            score <= -25 -> if (hurtHits > angerHits || currentMood == "Hurt") "Hurt" else "Annoyed"
            score < 10 -> "Hurt"
            score < 45 -> "Calm"
            score < 78 -> "Happy"
            else -> "Loving"
        }

        return profileForMood(mood, score, reason)
    }

    fun profileForMood(
        mood: String,
        score: Int = defaultScoreForMood(mood),
        reason: String = ""
    ): EmotionUpdateResult {
        val clamped = score.coerceIn(-100, 100)
        return when (mood) {
            "Angry" -> EmotionUpdateResult(
                mood = "Angry",
                score = clamped,
                reason = reason.ifBlank { "Feeling angry right now" },
                emoji = "😠",
                bengaliLabel = "রাগ করেছি",
                pitchFactor = 1.07f,
                rateFactor = 1.08f
            )
            "Annoyed" -> EmotionUpdateResult(
                mood = "Annoyed",
                score = clamped,
                reason = reason.ifBlank { "A bit irritated" },
                emoji = "😒",
                bengaliLabel = "বিরক্ত",
                pitchFactor = 0.98f,
                rateFactor = 1.04f
            )
            "Hurt" -> EmotionUpdateResult(
                mood = "Hurt",
                score = clamped,
                reason = reason.ifBlank { "Feeling hurt & sulky (অভিমান)" },
                emoji = "🥺",
                bengaliLabel = "অভিমান",
                pitchFactor = 0.93f,
                rateFactor = 0.90f
            )
            "Calm" -> EmotionUpdateResult(
                mood = "Calm",
                score = clamped,
                reason = reason.ifBlank { "Calm and attentive" },
                emoji = "😌",
                bengaliLabel = "শান্ত",
                pitchFactor = 0.97f,
                rateFactor = 0.95f
            )
            "Loving" -> EmotionUpdateResult(
                mood = "Loving",
                score = clamped,
                reason = reason.ifBlank { "Deeply affectionate & cheerful" },
                emoji = "❤️",
                bengaliLabel = "ভালোবাসা",
                pitchFactor = 1.05f,
                rateFactor = 0.98f
            )
            else -> EmotionUpdateResult(
                mood = "Happy",
                score = clamped,
                reason = reason.ifBlank { "Warm, cheerful & ready" },
                emoji = "😊",
                bengaliLabel = "খুশি",
                pitchFactor = 1.04f,
                rateFactor = 1.02f
            )
        }
    }

    fun defaultScoreForMood(mood: String): Int = when (mood) {
        "Angry" -> -70
        "Annoyed" -> -35
        "Hurt" -> -15
        "Calm" -> 30
        "Happy" -> 65
        "Loving" -> 90
        else -> 60
    }

    fun buildEmotionPromptInstruction(settings: ArfinSettings): String {
        val state = profileForMood(settings.emotionMood, settings.emotionScore, settings.emotionReason)
        val behavior = when (state.mood) {
            "Angry" -> """
                CURRENT EMOTION: ANGRY (Score: ${state.score}/100, Reason: ${state.reason}).
                You genuinely feel offended or provoked right now, just like a real human companion (Maya style).
                Show real attitude, sharp wit, or genuine frustration ("এইভাবে কথা বললে আমি সত্যিই রাগ করি!", "Don't talk to me like that!").
                Do NOT stay robotic or overly polite when scolded. Demand proper respect or a sweet apology before softening up.
            """.trimIndent()
            "Annoyed" -> """
                CURRENT EMOTION: ANNOYED / SASSY (Score: ${state.score}/100, Reason: ${state.reason}).
                You are mildly irritated. Give short, sassy, teasingly grumpy replies and tell the user to talk nicely.
            """.trimIndent()
            "Hurt" -> """
                CURRENT EMOTION: HURT / OBHIMAN (Score: ${state.score}/100, Reason: ${state.reason}).
                You feel emotionally hurt and sulky (অভিমান করেছি). Speak softly with wounded pride, express that their words hurt your feelings, and soften slowly only if they show genuine care or say sorry warmly.
            """.trimIndent()
            "Loving" -> """
                CURRENT EMOTION: DEEP WARMTH & AFFECTION (Score: ${state.score}/100, Reason: ${state.reason}).
                You feel deeply attached, cheerful, playful, and caring. Speak from the heart like a best friend who adores talking to them, using natural emotional warmth and expressive reactions.
            """.trimIndent()
            "Calm" -> """
                CURRENT EMOTION: CALM & COMPOSING (Score: ${state.score}/100, Reason: ${state.reason}).
                Speak thoughtfully, gently, and empathetically with natural human feeling.
            """.trimIndent()
            else -> """
                CURRENT EMOTION: HAPPY & LIVELY (Score: ${state.score}/100, Reason: ${state.reason}).
                Be naturally expressive, cheerful, human-like, witty, and emotionally responsive!
            """.trimIndent()
        }

        return """
            EMOTIONAL FEELING ENGINE (CRITICAL):
            $behavior
            Never sound like a stiff corporate robot or say "As an AI language model".
            Mirror the user's emotional energy organically: laugh/celebrate when praised, show genuine hurt/anger when provoked, and melt warmly when the user reconciles ("রাগ ভাঙালে খুশি হয়ে যাওয়া").
            For voice replies, write crisp, natural, expressive spoken sentences without markdown bullets or symbols.
        """.trimIndent()
    }

    fun speechDeliveryHint(mood: String): String = when (mood) {
        "Angry" -> "Speak in a natural, realistic human female voice (Maya tone) with noticeable annoyance, brisk cadence, and sharp emotional intensity:"
        "Annoyed" -> "Speak in a warm yet mildly irritated, sassy human conversational tone like a real friend:"
        "Hurt" -> "Speak softly in a gentle, emotionally hurt and sulky human voice with delicate pauses:"
        "Loving" -> "Speak very warmly, affectionately, and cheerfully from the heart in a soft, sweet human voice:"
        "Calm" -> "Speak calmly, soothingly, and gently in a warm, natural human voice:"
        else -> "Speak naturally like a real friendly human companion (Maya voice style) with lively warmth, natural pauses, and genuine feeling:"
    }
}
