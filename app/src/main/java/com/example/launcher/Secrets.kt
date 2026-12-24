package com.example.launcher

private val CodeWords = Regex("codic|\\bcode\\b|\\botp\\b|\\bpin\\b|\\bpassword|verific|passcode|autenticazion|one[- ]time", RegexOption.IGNORE_CASE)
private val CodeShape = Regex("(?<![\\w.,/])(?:\\d{3}[ -]\\d{3}|(?=[A-Z0-9]*\\d)[A-Z0-9]{4,8})(?![\\w/:]|[.,]\\d)", RegexOption.IGNORE_CASE)
/** Codici che non aprono niente: coprirli sarebbe solo d'intralcio. */
private val PlainCodes = Regex("codic[ei] (?:postal|fiscal|sconto|promo|client|ordin|prodott|articol|tribut|a barre)\\w*|\\b(?:promo|zip|postal|discount|order) code", RegexOption.IGNORE_CASE)
private val BankWords = Regex("bonifico|saldo|addebit|accredit|pagament|prelievo|\\bcarta\\b|\\bconto\\b|transazione|\\b(?:balance|payment|transfer|withdrawal|deposit|debit|credit|charged|card|account|transaction)\\b", RegexOption.IGNORE_CASE)
private val Amount = Regex("(?:€|EUR|USD|GBP|\\$|£)\\s?\\d[\\d.,]*|\\d[\\d.,]*\\s?(?:€|EUR\\b|USD\\b|GBP\\b|euro\\b|\\$|£)", RegexOption.IGNORE_CASE)

/** Copre codici usa e getta e importi bancari: sullo schermo della home li potrebbe leggere chiunque. */
internal fun maskSecrets(text: String, context: String = text): String {
    var safe = text
    if (CodeWords.containsMatchIn(PlainCodes.replace(context, ""))) safe = CodeShape.replace(safe) { "•".repeat(6) }
    if (BankWords.containsMatchIn(context)) safe = Amount.replace(safe, "•••")
    return safe
}
