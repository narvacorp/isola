package com.example.launcher.live

/** Le espressioni degli occhi della Island. */
enum class EyeMood { HAPPY, LOVE, LAUGH, CURIOUS, WOW, SLEEPY }

private val Love = Regex("❤|💕|💖|💗|💓|💞|💘|😍|🥰|😘|♥|\\bti amo\\b|\\bbaci\\b|\\btesoro\\b|\\bamore\\b", RegexOption.IGNORE_CASE)
private val Laugh = Regex("😂|🤣|😆|😹|\\b(?:ah|ha){2,}h?\\b|\\blol\\b", RegexOption.IGNORE_CASE)
private val Wow = Regex("😱|😮|🤯|🎉|\\bauguri\\b|\\bwow\\b|!!", RegexOption.IGNORE_CASE)

/** Prima quello che dice il messaggio, poi l'ora: di notte gli occhi hanno sonno. */
fun eyeMood(text: String, hour: Int): EyeMood = when {
    Love.containsMatchIn(text) -> EyeMood.LOVE
    Laugh.containsMatchIn(text) -> EyeMood.LAUGH
    Wow.containsMatchIn(text) -> EyeMood.WOW
    hour >= 23 || hour < 6 -> EyeMood.SLEEPY
    '?' in text -> EyeMood.CURIOUS
    else -> EyeMood.HAPPY
}
