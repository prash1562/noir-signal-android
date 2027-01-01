package com.aioutofbox.radar.platform.audio

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.Locale

/**
 * Pure Kotlin English G2P frontend and tokenizer matching KittenTTS 2 Pico's Misaki alphabet
 * (`vocab.json` + `g2p/cmu_misaki_us.json`, Apache 2.0). Zero PyTorch or GPL eSpeak-NG required.
 *
 * Includes AI/tech broadcast pronunciation overrides, currency/number/percent verbalization,
 * morphological stemming fallback, letter-by-letter acronym reading, and a lightweight
 * grapheme-to-phoneme fallback for unseen proper nouns.
 */
class KittenTextFrontend(
    private val vocab: Map<Char, Long>,
    private val lexicon: Map<String, String>,
) {
    /**
     * Converts raw briefing text into sentence-aware phoneme chunks sized safely under the
     * 510-row voice style pack limit.
     */
    fun chunkPhonemes(text: String, maxChunkChars: Int = 260): List<String> {
        val cleaned = normalizeText(text)
        if (cleaned.isBlank()) return emptyList()

        val sentences = SENTENCE_SPLIT_REGEX.split(cleaned)
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val chunks = ArrayList<String>()
        val current = StringBuilder()

        for (sentence in sentences) {
            val ph = phonemizeSegment(sentence)
            if (ph.isBlank()) continue
            if (current.isNotEmpty() && current.length + 1 + ph.length > maxChunkChars) {
                chunks.add(current.toString().trim())
                current.clear()
            }
            if (ph.length <= maxChunkChars) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(ph)
            } else {
                // Break ultra-long sentences on clause/space boundaries
                var start = 0
                while (start < ph.length) {
                    var end = minOf(ph.length, start + maxChunkChars)
                    if (end < ph.length) {
                        val sp = ph.lastIndexOf(' ', end)
                        if (sp > start + maxChunkChars / 3) end = sp
                    }
                    val piece = ph.substring(start, end).trim()
                    if (piece.isNotBlank()) chunks.add(piece)
                    start = end + 1
                }
            }
        }
        if (current.isNotEmpty()) chunks.add(current.toString().trim())
        return chunks
    }

    /**
     * Exact KittenTTS 2 Pico token framing: `[0] + phonemeIds + [END_TOKEN(10), 0]`.
     */
    fun tokenize(phonemes: String): LongArray {
        val commaId = vocab[','] ?: 3L
        val ids = ArrayList<Long>(phonemes.length + 3)
        ids.add(0L)
        for (ch in phonemes) {
            val mapped = vocab[ch]
            when {
                mapped != null -> ids.add(mapped)
                ch == '(' || ch == ')' -> ids.add(commaId)
            }
        }
        ids.add(END_TOKEN)
        ids.add(0L)
        return ids.toLongArray()
    }

    internal fun phonemizeSegment(segment: String): String {
        val out = StringBuilder()
        for (match in TOKEN_REGEX.findAll(segment)) {
            val token = match.value
            when {
                token.all { it.isWhitespace() } -> {
                    if (out.isNotEmpty() && out.last() != ' ') out.append(' ')
                }
                PUNCT_MAP.containsKey(token) -> {
                    val p = PUNCT_MAP.getValue(token)
                    if (out.isNotEmpty() && out.last() == ' ') out.deleteCharAt(out.lastIndex)
                    out.append(p)
                }
                else -> {
                    val ph = lookupWord(token)
                    if (ph.isNotBlank()) {
                        if (out.isNotEmpty() && out.last() != ' ' && out.last() !in NO_SPACE_BEFORE) {
                            // keep space between words
                        }
                        out.append(ph)
                    }
                }
            }
        }
        return out.toString()
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    internal fun lookupWord(raw: String): String {
        val lower = raw.lowercase(Locale.US)
        TECH_OVERRIDES[lower]?.let { return it }

        // Keep short uppercase acronyms letter-by-letter when unknown in dictionary
        if (raw.length in 2..4 && raw.all { it.isUpperCase() } && lower !in lexicon) {
            return raw.mapNotNull { LETTER_NAMES[it.lowercaseChar()] }.joinToString(" ")
        }

        lexicon[lower]?.let { return it }

        // Strip trailing possessive / simple English inflections
        if (lower.endsWith("'s")) {
            val base = lower.dropLast(2)
            (TECH_OVERRIDES[base] ?: lexicon[base])?.let { return "${it}z" }
        }
        if (lower.endsWith("s") && lower.length > 3) {
            val base = lower.dropLast(1)
            (TECH_OVERRIDES[base] ?: lexicon[base])?.let { return "${it}z" }
        }
        if (lower.endsWith("es") && lower.length > 4) {
            val base = lower.dropLast(2)
            (TECH_OVERRIDES[base] ?: lexicon[base])?.let { return "${it}ɪz" }
        }
        if (lower.endsWith("ed") && lower.length > 4) {
            val base = lower.dropLast(2)
            (TECH_OVERRIDES[base] ?: lexicon[base])?.let { return "${it}d" }
        }
        if (lower.endsWith("ing") && lower.length > 5) {
            val base = lower.dropLast(3)
            (TECH_OVERRIDES[base] ?: lexicon[base])?.let { return "${it}ɪŋ" }
        }
        if (lower.endsWith("ly") && lower.length > 4) {
            val base = lower.dropLast(2)
            (TECH_OVERRIDES[base] ?: lexicon[base])?.let { return "${it}li" }
        }

        return ruleBasedG2p(lower)
    }

    private fun ruleBasedG2p(word: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < word.length) {
            val c = word[i]
            val next = word.getOrNull(i + 1)
            val pair = if (next != null) "$c$next" else ""
            when (pair) {
                "sh" -> { sb.append('ʃ'); i += 2; continue }
                "ch" -> { sb.append('ʧ'); i += 2; continue }
                "th" -> { sb.append('θ'); i += 2; continue }
                "ph" -> { sb.append('f'); i += 2; continue }
                "ng" -> { sb.append('ŋ'); i += 2; continue }
                "ee", "ea" -> { sb.append('i'); i += 2; continue }
                "oo" -> { sb.append('u'); i += 2; continue }
                "ai", "ay" -> { sb.append('A'); i += 2; continue }
                "ou", "ow" -> { sb.append('O'); i += 2; continue }
                "er", "ir", "ur" -> { sb.append("əɹ"); i += 2; continue }
                "qu" -> { sb.append("kw"); i += 2; continue }
                "ck" -> { sb.append('k'); i += 2; continue }
            }
            when (c) {
                'a' -> sb.append('æ')
                'b' -> sb.append('b')
                'c' -> sb.append(if (next == 'e' || next == 'i' || next == 'y') 's' else 'k')
                'd' -> sb.append('d')
                'e' -> if (i < word.lastIndex) sb.append('ɛ')
                'f' -> sb.append('f')
                'g' -> sb.append('ɡ')
                'h' -> sb.append('h')
                'i' -> sb.append('ɪ')
                'j' -> sb.append('ʤ')
                'k' -> sb.append('k')
                'l' -> sb.append('l')
                'm' -> sb.append('m')
                'n' -> sb.append('n')
                'o' -> sb.append('ɑ')
                'p' -> sb.append('p')
                'q' -> sb.append('k')
                'r' -> sb.append('ɹ')
                's' -> sb.append('s')
                't' -> sb.append('t')
                'u' -> sb.append('ʌ')
                'v' -> sb.append('v')
                'w' -> sb.append('w')
                'x' -> sb.append("ks")
                'y' -> sb.append(if (i == 0) 'j' else 'i')
                'z' -> sb.append('z')
            }
            i++
        }
        return sb.toString()
    }

    internal fun normalizeText(raw: String): String {
        var s = raw
            .replace("’", "'")
            .replace("“", "\"")
            .replace("”", "\"")
            .replace("–", " — ")
            .replace("·", ", ")
            .replace("&", " and ")
            .replace("/", " ")
            .replace("_", " ")

        // Currency expansion ($15 -> 15 dollars, ₹250 -> 250 rupees)
        s = CURRENCY_USD_REGEX.replace(s) { m -> "${expandNumberToken(m.groupValues[1])} dollars" }
        s = CURRENCY_INR_REGEX.replace(s) { m -> "${expandNumberToken(m.groupValues[1])} rupees" }
        // Percent expansion
        s = PERCENT_REGEX.replace(s) { m -> "${expandNumberToken(m.groupValues[1])} percent" }
        // Plain decimals / integers
        s = NUMBER_REGEX.replace(s) { m -> expandNumberToken(m.value) }
        return s.replace(MULTI_SPACE_REGEX, " ").trim()
    }

    private fun expandNumberToken(token: String): String {
        val clean = token.replace(",", "")
        if (clean.contains('.')) {
            val parts = clean.split('.')
            val left = parts.getOrNull(0)?.toLongOrNull()?.let(::numberToWords) ?: clean
            val right = parts.getOrNull(1)?.mapNotNull { it.digitToIntOrNull()?.let(ONES::getOrNull) }?.joinToString(" ").orEmpty()
            return if (right.isNotBlank()) "$left point $right" else left
        }
        val n = clean.toLongOrNull() ?: return clean
        return if (n in 1990..2039) {
            val hi = (n / 100).toInt()
            val lo = (n % 100).toInt()
            when {
                lo == 0 -> "${numberToWords(hi.toLong())} hundred"
                lo in 1..9 -> "${numberToWords(hi.toLong())} oh ${ONES[lo]}"
                else -> "${numberToWords(hi.toLong())} ${numberToWords(lo.toLong())}"
            }
        } else {
            numberToWords(n)
        }
    }

    private fun numberToWords(n: Long): String {
        if (n < 0) return "minus ${numberToWords(-n)}"
        if (n < 20) return ONES[n.toInt()]
        if (n < 100) {
            val t = TENS[(n / 10).toInt()]
            val r = (n % 10).toInt()
            return if (r == 0) t else "$t ${ONES[r]}"
        }
        if (n < 1000) {
            val h = "${ONES[(n / 100).toInt()]} hundred"
            val r = n % 100
            return if (r == 0L) h else "$h ${numberToWords(r)}"
        }
        if (n < 1_000_000) {
            val th = "${numberToWords(n / 1000)} thousand"
            val r = n % 1000
            return if (r == 0L) th else "$th ${numberToWords(r)}"
        }
        if (n < 1_000_000_000) {
            val m = "${numberToWords(n / 1_000_000)} million"
            val r = n % 1_000_000
            return if (r == 0L) m else "$m ${numberToWords(r)}"
        }
        return n.toString().mapNotNull { it.digitToIntOrNull()?.let(ONES::getOrNull) }.joinToString(" ")
    }

    companion object {
        const val END_TOKEN = 10L
        const val SAMPLE_RATE = 24_000

        private val SENTENCE_SPLIT_REGEX = Regex("""(?<=[.!?…])\s+""")
        private val TOKEN_REGEX = Regex("""[A-Za-z][A-Za-z'-]*|[.,!?;:—…"]+|\s+""")
        private val MULTI_SPACE_REGEX = Regex("""\s+""")
        private val CURRENCY_USD_REGEX = Regex("""\$(\d+(?:,\d{3})*(?:\.\d+)?)""")
        private val CURRENCY_INR_REGEX = Regex("""₹(\d+(?:,\d{3})*(?:\.\d+)?)""")
        private val PERCENT_REGEX = Regex("""(\d+(?:\.\d+)?)%""")
        private val NUMBER_REGEX = Regex("""\b\d+(?:,\d{3})*(?:\.\d+)?\b""")
        private val NO_SPACE_BEFORE = setOf(',', '.', '!', '?', ';', ':', '—', '…')

        private val PUNCT_MAP = mapOf(
            "." to ".",
            "," to ",",
            "!" to "!",
            "?" to "?",
            ";" to ";",
            ":" to ":",
            "—" to "—",
            "…" to "…",
            "..." to "…",
            "\"" to "\"",
        )

        private val ONES = listOf(
            "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
        )
        private val TENS = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

        private val LETTER_NAMES = mapOf(
            'a' to "ˈA", 'b' to "bˈi", 'c' to "sˈi", 'd' to "dˈi", 'e' to "ˈi",
            'f' to "ˈɛf", 'g' to "ʤˈi", 'h' to "ˈAʧ", 'i' to "ˈI", 'j' to "ʤˈA",
            'k' to "kˈA", 'l' to "ˈɛl", 'm' to "ˈɛm", 'n' to "ˈɛn", 'o' to "ˈO",
            'p' to "pˈi", 'q' to "kjˈu", 'r' to "ˈɑɹ", 's' to "ˈɛs", 't' to "tˈi",
            'u' to "jˈu", 'v' to "vˈi", 'w' to "dˈʌbəljˌu", 'x' to "ˈɛks", 'y' to "wˈI", 'z' to "zˈi",
        )

        private val TECH_OVERRIDES = mapOf(
            "noir" to "nwˈɑɹ",
            "ai" to "ˈA ˈI",
            "api" to "ˈA pˈi ˈI",
            "apis" to "ˈA pˈi ˈIz",
            "llm" to "ˈɛl ˈɛl ˈɛm",
            "llms" to "ˈɛl ˈɛl ˈɛmz",
            "gpt" to "ʤˈi pˈi tˈi",
            "tts" to "tˈi tˈi ˈɛs",
            "onnx" to "ˈɑnɛks",
            "moe" to "ˈɛm ˈO ˈi",
            "rag" to "ɹˈæɡ",
            "sdk" to "ˈɛs dˈi kˈA",
            "gpu" to "ʤˈi pˈi jˈu",
            "cpu" to "sˈi pˈi jˈu",
            "vram" to "vˈi ɹˌæm",
            "ram" to "ɹˈæm",
            "cuda" to "kˈudə",
            "json" to "ʤˈAsɑn",
            "arxiv" to "ˈɑɹkIv",
            "github" to "ɡˈɪthˌʌb",
            "openai" to "ˈOpən ˈA ˈI",
            "anthropic" to "ænθɹˈɑpɪk",
            "deepseek" to "dˈipsˌik",
            "qwen" to "kwˈɛn",
            "nvidia" to "ɛnvˈɪdiə",
            "mistral" to "mˈɪstɹəl",
            "grok" to "ɡɹˈɑk",
            "gemini" to "ʤˈɛmɪnˌI",
            "claude" to "klˈɔd",
            "huggingface" to "hˈʌɡɪŋ fˌAs",
            "ui" to "jˈu ˈI",
            "ux" to "jˈu ˈɛks",
            "cli" to "sˈi ˈɛl ˈI",
            "ocr" to "ˈO sˈi ˈɑɹ",
        )

        fun loadFromFiles(vocabFile: File, lexiconFile: File): KittenTextFrontend? = runCatching {
            val json = Json { ignoreUnknownKeys = true }
            val vocabObj = json.parseToJsonElement(vocabFile.readText(Charsets.UTF_8)).jsonObject
            val vocabMap = HashMap<Char, Long>(vocabObj.size)
            for ((k, v) in vocabObj) {
                if (k.length == 1) {
                    v.jsonPrimitive.content.toLongOrNull()?.let { vocabMap[k[0]] = it }
                }
            }
            val lexObj = json.parseToJsonElement(lexiconFile.readText(Charsets.UTF_8)).jsonObject
            val lexMap = HashMap<String, String>(lexObj.size)
            for ((k, v) in lexObj) {
                lexMap[k.lowercase(Locale.US)] = v.jsonPrimitive.content
            }
            KittenTextFrontend(vocabMap, lexMap)
        }.getOrNull()
    }
}
