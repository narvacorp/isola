package com.example.launcher.live

/** Le espressioni degli occhi della Island. */
enum class EyeMood { HAPPY, LOVE, LAUGH, CURIOUS, WOW, SLEEPY, WINK }

/** Un'occhiata a chi sta usando il telefono; [look] e la direzione, -1 a sinistra e 1 a destra. */
data class EyeCue(val mood: EyeMood, val look: Int, val at: Long)

/** Al massimo una ogni tanto: devono fare compagnia, non distrarre. */
const val EYE_CUE_PAUSE = 45_000L

fun eyeCue(last: Long, now: Long, hour: Int, look: Int, dice: Int): EyeCue? {
    if (last != 0L && now - last < EYE_CUE_PAUSE) return null
    val mood = when {
        hour >= 23 || hour < 6 -> EyeMood.SLEEPY
        look != 0 -> EyeMood.HAPPY
        else -> listOf(EyeMood.HAPPY, EyeMood.WINK, EyeMood.CURIOUS, EyeMood.HAPPY)[Math.floorMod(dice, 4)]
    }
    return EyeCue(mood, look, now)
}

private val Love = Regex("❤|💕|💖|💗|💓|💞|💘|😍|🥰|😘|♥|\\bti amo\\b|\\bbaci\\b|\\btesoro\\b|\\bamore\\b|\\b(?:love you|love|kisses|sweetheart)\\b", RegexOption.IGNORE_CASE)
private val Laugh = Regex("😂|🤣|😆|😹|\\b(?:ah|ha){2,}h?\\b|\\blol\\b", RegexOption.IGNORE_CASE)
private val Wow = Regex("😱|😮|🤯|🎉|\\bauguri\\b|\\b(?:congrats|congratulations|surprise)\\b|\\bwow\\b|!!", RegexOption.IGNORE_CASE)

/** Prima quello che dice il messaggio, poi l'ora: di notte gli occhi hanno sonno. */
fun eyeMood(text: String, hour: Int): EyeMood = when {
    Love.containsMatchIn(text) -> EyeMood.LOVE
    Laugh.containsMatchIn(text) -> EyeMood.LAUGH
    Wow.containsMatchIn(text) -> EyeMood.WOW
    hour >= 23 || hour < 6 -> EyeMood.SLEEPY
    '?' in text -> EyeMood.CURIOUS
    else -> EyeMood.HAPPY
}
