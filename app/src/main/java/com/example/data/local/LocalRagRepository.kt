package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.legal.LegalVectorEngine
import com.example.legal.ParaguayLegalCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class RagSearchResult(
    val chunk: LegalChunkEntity,
    val score: Float
)

class LocalRagRepository(
    private val context: Context,
    private val database: LexiaDatabase
) {
    private val chunkDao = database.legalChunkDao()

    val allChunks: Flow<List<LegalChunkEntity>> = chunkDao.observeAllChunks()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (chunkDao.countChunks() > 0) return@withContext
        val seedEntities = ParaguayLegalCatalog.legalCorpusSeeds.map { seed ->
            val combined = "${seed.codeName} ${seed.lawNumber} ${seed.article} ${seed.title} ${seed.text}"
            val vec = LegalVectorEngine.embedText(combined)
            LegalChunkEntity(
                chunkId = seed.chunkId,
                codeName = seed.codeName,
                lawNumber = seed.lawNumber,
                article = seed.article,
                fuero = seed.fuero,
                title = seed.title,
                text = seed.text,
                officialUrl = seed.officialUrl,
                isUserDocument = false,
                vectorSerialized = LegalVectorEngine.serializeVector(vec)
            )
        }
        chunkDao.insertChunks(seedEntities)
    }

    suspend fun searchSemantic(
        query: String,
        fueroFilter: String = "TODOS",
        onlyUserDocs: Boolean = false,
        topK: Int = 8
    ): List<RagSearchResult> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val all = chunkDao.getAllChunksSnapshot().filter { chunk ->
            val matchesFuero = fueroFilter == "TODOS" || chunk.fuero.equals(fueroFilter, ignoreCase = true)
            val matchesOrigin = !onlyUserDocs || chunk.isUserDocument
            matchesFuero && matchesOrigin
        }

        if (query.isBlank()) {
            return@withContext all.take(topK).map { RagSearchResult(it, 1.0f) }
        }

        val qVec = LegalVectorEngine.embedText(query)
        all.map { chunk ->
            val dVec = LegalVectorEngine.deserializeVector(chunk.vectorSerialized)
            val cos = LegalVectorEngine.cosineSimilarity(qVec, dVec)
            val combined = "${chunk.codeName} ${chunk.lawNumber} ${chunk.article} ${chunk.title} ${chunk.text}"
            val lex = LegalVectorEngine.lexicalMatchBoost(query, combined)
            val totalScore = (cos * 0.72f + lex).coerceIn(0f, 1f)
            RagSearchResult(chunk, totalScore)
        }
            .sortedByDescending { it.score }
            .take(topK)
    }

    suspend fun predictiveSuggestions(partialQuery: String): List<String> = withContext(Dispatchers.IO) {
        val baseSuggestions = listOf(
            "Prescripción laboral Art. 399 Código del Trabajo",
            "Indemnización por despido injustificado Art. 91",
            "Plazo para apelar sentencia definitiva Art. 396 CPC",
            "Excepciones previas juicio ordinario Art. 224 CPC",
            "Acción de Amparo Constitucional Art. 134 CN",
            "Hábeas Data y Ley 6534/20 protección crediticia",
            "Prisión preventiva Art. 242 CPP",
            "Honorarios profesionales Ley 1376/88",
            "Presentaciones electrónicas CSJ límite 15 MB"
        )
        if (partialQuery.isBlank()) return@withContext baseSuggestions.take(5)
        val norm = LegalVectorEngine.normalizeText(partialQuery)
        val matchedSeeds = ParaguayLegalCatalog.legalCorpusSeeds
            .filter {
                LegalVectorEngine.normalizeText("${it.title} ${it.lawNumber} ${it.article}").contains(norm)
            }
            .map { "${it.article} · ${it.title} (${it.lawNumber})" }

        (matchedSeeds + baseSuggestions.filter { LegalVectorEngine.normalizeText(it).contains(norm) })
            .distinct()
            .take(5)
    }

    suspend fun ingestDocumentFromUri(uri: Uri, fuero: String = "CIVIL"): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(uri) ?: "Documento_Juridico.txt"
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("No se pudo leer el archivo seleccionado."))

            if (rawBytes.size > 5 * 1024 * 1024) {
                return@withContext Result.failure(IllegalArgumentException("El archivo supera el límite de 5 MB para indexación local."))
            }

            val text = rawBytes.toString(Charsets.UTF_8)
                .replace(Regex("[^\\p{Print}\\p{Space}\\n\\r\\táéíóúÁÉÍÓÚñÑüÜ°§]"), " ")
                .trim()

            if (text.length < 20) {
                return@withContext Result.failure(IllegalArgumentException("No se encontró texto legible UTF-8 en el documento. Probá con .txt, .md o pegando el texto."))
            }

            val chunks = LegalVectorEngine.chunkDocumentText(fileName, text)
            val entities = chunks.mapIndexed { idx, (label, body) ->
                val vec = LegalVectorEngine.embedText("$label $body")
                LegalChunkEntity(
                    chunkId = "user_${UUID.randomUUID().toString().take(8)}_$idx",
                    codeName = "Documento Personal",
                    lawNumber = fileName.take(48),
                    article = label.take(40),
                    fuero = fuero,
                    title = label,
                    text = body,
                    officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
                    isUserDocument = true,
                    vectorSerialized = LegalVectorEngine.serializeVector(vec)
                )
            }
            chunkDao.insertChunks(entities)
            Result.success(entities.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ingestPlainText(title: String, rawText: String, fuero: String = "CIVIL"): Result<Int> = withContext(Dispatchers.IO) {
        try {
            if (rawText.trim().length < 20) {
                return@withContext Result.failure(IllegalArgumentException("Ingresá al menos 20 caracteres de texto normativo o doctrinal."))
            }
            val safeTitle = title.ifBlank { "Nota Doctrinal Propia" }.take(60)
            val chunks = LegalVectorEngine.chunkDocumentText(safeTitle, rawText)
            val entities = chunks.mapIndexed { idx, (label, body) ->
                val vec = LegalVectorEngine.embedText("$label $body")
                LegalChunkEntity(
                    chunkId = "user_${UUID.randomUUID().toString().take(8)}_$idx",
                    codeName = "Documento Personal",
                    lawNumber = safeTitle,
                    article = "Frag. ${idx + 1}",
                    fuero = fuero,
                    title = label,
                    text = body,
                    officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
                    isUserDocument = true,
                    vectorSerialized = LegalVectorEngine.serializeVector(vec)
                )
            }
            chunkDao.insertChunks(entities)
            Result.success(entities.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx >= 0) {
                return cursor.getString(nameIdx)
            }
        }
        return uri.lastPathSegment
    }
}
