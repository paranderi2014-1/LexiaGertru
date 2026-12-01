package com.example.legal

import java.text.Normalizer
import kotlin.math.sqrt

/**
 * Motor vectorial híbrido local (similitud coseno sobre embeddings dispersos proyectados a 192 dimensiones
 * + ponderación léxica jurídica exacta para artículos y leyes paraguayas).
 */
object LegalVectorEngine {
    const val VECTOR_DIM = 192

    private val stopWords = setOf(
        "de", "la", "el", "en", "y", "a", "los", "las", "del", "al", "que", "por", "para",
        "con", "se", "su", "sus", "un", "una", "o", "es", "no", "lo", "como", "sin", "sobre"
    )

    fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9°/\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun embedText(text: String): FloatArray {
        val vector = FloatArray(VECTOR_DIM)
        val clean = normalizeText(text)
        if (clean.isBlank()) return vector

        val tokens = clean.split(" ").filter { it.length >= 2 && it !in stopWords }
        for (token in tokens) {
            // Token-level hashed projection
            val h1 = (token.hashCode() and 0x7fffffff) % VECTOR_DIM
            vector[h1] += 2.2f

            // Legal citation stem boost (numbers/articles)
            if (token.any { it.isDigit() } || token.startsWith("art") || token.startsWith("ley")) {
                val hNum = ((token + "_law").hashCode() and 0x7fffffff) % VECTOR_DIM
                vector[hNum] += 2.8f
            }

            // Character 3-grams for semantic morphological matching (e.g. prescripcion / prescripto)
            if (token.length >= 3) {
                for (i in 0..token.length - 3) {
                    val gram = token.substring(i, i + 3)
                    val idx = (gram.hashCode() and 0x7fffffff) % VECTOR_DIM
                    vector[idx] += 0.85f
                }
            }
        }

        return l2Normalize(vector)
    }

    fun l2Normalize(vec: FloatArray): FloatArray {
        var sumSq = 0.0
        for (v in vec) sumSq += (v * v).toDouble()
        val norm = sqrt(sumSq).toFloat()
        if (norm <= 1e-6f) return vec
        return FloatArray(vec.size) { i -> vec[i] / norm }
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size) return 0f
        var dot = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
        }
        return dot.coerceIn(0f, 1f)
    }

    fun lexicalMatchBoost(query: String, documentCombinedText: String): Float {
        val qTokens = normalizeText(query).split(" ").filter { it.length >= 2 && it !in stopWords }
        if (qTokens.isEmpty()) return 0f
        val docNorm = normalizeText(documentCombinedText)
        var hits = 0f
        for (token in qTokens) {
            if (docNorm.contains(token)) {
                hits += if (token.any { it.isDigit() }) 1.6f else 1.0f
            }
        }
        return (hits / (qTokens.size * 1.25f)).coerceIn(0f, 0.35f)
    }

    fun serializeVector(vec: FloatArray): String =
        vec.joinToString(",") { String.format(java.util.Locale.US, "%.4f", it) }

    fun deserializeVector(raw: String): FloatArray {
        if (raw.isBlank()) return FloatArray(VECTOR_DIM)
        val parts = raw.split(",")
        val out = FloatArray(VECTOR_DIM)
        for (i in 0 until minOf(parts.size, VECTOR_DIM)) {
            out[i] = parts[i].toFloatOrNull() ?: 0f
        }
        return out
    }

    /**
     * Divide un documento jurídico importado por el usuario en fragmentos indexables semánticamente.
     */
    fun chunkDocumentText(
        documentTitle: String,
        rawText: String,
        maxCharsPerChunk: Int = 650
    ): List<Pair<String, String>> {
        val paragraphs = rawText
            .replace("\r\n", "\n")
            .split(Regex("\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (paragraphs.isEmpty()) return emptyList()

        val chunks = mutableListOf<Pair<String, String>>()
        val buffer = StringBuilder()
        var chunkIdx = 1

        for (para in paragraphs) {
            if (buffer.isNotEmpty() && buffer.length + para.length > maxCharsPerChunk) {
                chunks.add("$documentTitle · Frag. $chunkIdx" to buffer.toString().trim())
                buffer.clear()
                chunkIdx++
            }
            if (para.length > maxCharsPerChunk) {
                var offset = 0
                while (offset < para.length) {
                    val end = minOf(offset + maxCharsPerChunk, para.length)
                    chunks.add("$documentTitle · Frag. $chunkIdx" to para.substring(offset, end).trim())
                    offset = end
                    chunkIdx++
                }
            } else {
                if (buffer.isNotEmpty()) buffer.append("\n\n")
                buffer.append(para)
            }
        }

        if (buffer.isNotEmpty()) {
            chunks.add("$documentTitle · Frag. $chunkIdx" to buffer.toString().trim())
        }

        return chunks
    }
}
