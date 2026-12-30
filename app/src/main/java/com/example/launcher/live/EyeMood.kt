package com.example.launcher.live

/** Le espressioni degli occhi della Island. */
enum class EyeMood { CALM, TENDER, HAPPY, LOVE, LAUGH, CURIOUS, WOW, SLEEPY, WINK }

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

/** Il ritmo che un'app racconta nella sua notifica: [start] e un primo battito della misura, in SystemClock.elapsedRealtime(). */
data class Pulse(val bpm: Int, val beats: Int, val start: Long)

/** I numeri arrivano da altre app: quelli impossibili non fanno ballare nessuno. */
fun pulseOf(bpm: Int, beats: Int, start: Long, now: Long): Pulse? =
    if (bpm in 20..400 && start in 0..now + 60_000L) Pulse(bpm, beats.coerceIn(1, 16), start) else null

/** Fra quanti millisecondi cade il prossimo battito e che posto ha nella misura, 0 il primo. */
fun Pulse.next(now: Long): Pair<Long, Int> {
    val period = 60_000.0 / bpm
    val index = Math.floor((now - start) / period).toLong() + 1
    return Math.ceil(start + index * period - now).toLong().coerceAtLeast(1L) to Math.floorMod(index, beats.toLong()).toInt()
}

/** L'espressione a riposo: racconta come sta il telefono e cambia solo quando cambia lui. */
fun restingMood(quiet: Boolean, charging: Boolean, hour: Int, tired: Boolean = false): EyeMood = when {
    tired && !charging -> EyeMood.TENDER
    quiet || charging -> EyeMood.SLEEPY
    hour >= 23 || hour < 6 -> EyeMood.SLEEPY
    else -> EyeMood.CALM
}

/** Una volta al giorno, solo fra le 5 e le 11: chi si sveglia piu tardi non ha voglia di scherzi. */
fun isNewMorning(lastDay: Long, today: Long, hour: Int): Boolean = lastDay != today && hour in 5..10

/** Quello che ogni tanto si mettono addosso. */
enum class EyeProp { MAGNIFIER, DETECTIVE, SUNGLASSES, READING, DISGUISE }

/** Che cosa portano finche dura quello che stai facendo. La torcia accesa vince: e quella che conviene non scordare. */
fun steadyProp(torchOn: Boolean, reading: Boolean): EyeProp? = when {
    torchOn -> EyeProp.SUNGLASSES
    reading -> EyeProp.READING
    else -> null
}

/** Quattro tocchi in due secondi e mezzo non capitano per caso. [taps] sono gli ultimi istanti, dal piu vecchio. */
fun insisting(taps: List<Long>): Boolean = taps.size >= 4 && taps.last() - taps[taps.size - 4] <= 2_500L

/** Con che cosa giocano quando la Home e ferma da un po'. */
enum class Toy(val millis: Int) { YOYO(9_500), PLANE(7_500) }

/** Quanto e srotolato lo yo-yo, da 0 in mano a 1 in fondo: tre lanci, l'ultimo resta giu a girare. */
fun yoyo(time: Float): Float {
    val throws = time.coerceIn(0f, 1f) * 4
    return when {
        throws < 2 -> Math.sin(Math.PI * (throws % 1)).toFloat()
        throws < 2.5f -> Math.sin(Math.PI * (throws - 2)).toFloat()
        throws < 3.5f -> 1f
        else -> Math.sin(Math.PI * (throws - 3)).toFloat().coerceAtLeast(0f)
    }
}

/** I capricci di chi non ha nulla da fare. */
enum class EyeWhim { BLINK, BLINK_TWICE, LOOK_AROUND, PEEK_DOWN, TILT, HOP, WINK, TENDER }

/** Quasi sempre un battito di ciglia: il resto fa sorridere solo se e raro. [dice] da 0 a 99. */
fun eyeWhim(dice: Int): EyeWhim = when {
    dice < 40 -> EyeWhim.BLINK
    dice < 52 -> EyeWhim.BLINK_TWICE
    dice < 68 -> EyeWhim.LOOK_AROUND
    dice < 78 -> EyeWhim.PEEK_DOWN
    dice < 88 -> EyeWhim.TILT
    dice < 93 -> EyeWhim.HOP
    dice < 96 -> EyeWhim.TENDER
    else -> EyeWhim.WINK
}
