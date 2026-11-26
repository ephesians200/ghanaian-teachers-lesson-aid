package com.prince.ghanaianteacherslessonaid.ui.study

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.local.CpdEntity
import com.prince.ghanaianteacherslessonaid.data.local.FlashcardEntity
import com.prince.ghanaianteacherslessonaid.data.local.GlossaryEntity
import com.prince.ghanaianteacherslessonaid.data.local.QuestionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Flashcards, question bank, word lists and CPD records. */
class StudyViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getDatabase(app).studyDao()
    private fun <T> Flow<List<T>>.state(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val flashcards = dao.flashcards().state()
    val questions = dao.questions().state()
    val glossary = dao.glossary().state()
    val cpd = dao.cpdItems().state()

    // ---- flashcards
    fun saveCard(c: FlashcardEntity) { viewModelScope.launch { if (c.id == 0L) dao.insertFlashcard(c) else dao.updateFlashcard(c) } }
    fun deleteCard(id: Long) { viewModelScope.launch { dao.deleteFlashcard(id) } }
    fun deleteDeck(deck: String) { viewModelScope.launch { dao.deleteDeck(deck) } }

    /** One card per line: "front = back" (also accepts a comma, tab or colon). Returns how many were added. */
    fun addCards(deck: String, lines: String): Int {
        val cards = lines.lines().mapNotNull { line ->
            val parts = line.split("=", "\t", ":", ",", limit = 2).map { it.trim() }
            if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) FlashcardEntity(deck = deck.trim(), front = parts[0], back = parts[1]) else null
        }
        if (cards.isNotEmpty()) viewModelScope.launch { dao.insertFlashcards(cards) }
        return cards.size
    }

    // ---- questions
    fun saveQuestion(q: QuestionEntity) { viewModelScope.launch { if (q.id == 0L) dao.insertQuestion(q) else dao.updateQuestion(q) } }
    fun deleteQuestion(id: Long) { viewModelScope.launch { dao.deleteQuestion(id) } }
    fun deleteBank(bank: String) { viewModelScope.launch { dao.deleteBank(bank) } }

    /** Reads question banks from JSON text (see assets/questions/sample_questions.json). Returns the number added, or -1 if the file is not valid. */
    suspend fun importQuestions(json: String): Int = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(json)
            val list = ArrayList<QuestionEntity>()
            val banks: JSONArray = root.optJSONArray("banks") ?: JSONArray().put(root) // a single bank is fine too
            for (b in 0 until banks.length()) {
                val bankObj = banks.getJSONObject(b)
                val bank = bankObj.optString("bank", "Imported questions")
                val qs = bankObj.optJSONArray("questions") ?: continue
                for (i in 0 until qs.length()) {
                    val q = qs.getJSONObject(i)
                    val opts = q.getJSONArray("options")
                    if (opts.length() < 2) continue
                    val answer = q.getInt("answer")
                    if (answer !in 0 until opts.length().coerceAtMost(4)) continue
                    list.add(
                        QuestionEntity(
                            bank = bank, topic = q.optString("topic", ""), text = q.getString("q"),
                            optA = opts.optString(0, ""), optB = opts.optString(1, ""),
                            optC = opts.optString(2, ""), optD = opts.optString(3, ""),
                            correct = answer, explanation = q.optString("explanation", "")
                        )
                    )
                }
            }
            if (list.isEmpty()) return@withContext -1
            dao.insertQuestions(list)
            list.size
        } catch (e: Exception) {
            -1
        }
    }

    suspend fun addSampleQuestions(): Int {
        val text = withContext(Dispatchers.IO) {
            app.assets.open("questions/sample_questions.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        return importQuestions(text)
    }

    suspend fun importQuestionsFrom(uri: Uri): Int {
        val text = withContext(Dispatchers.IO) {
            try {
                app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            } catch (e: Exception) { null }
        } ?: return -1
        return importQuestions(text)
    }

    // ---- glossary (local-language words)
    fun saveWord(g: GlossaryEntity) { viewModelScope.launch { if (g.id == 0L) dao.insertGlossary(g) else dao.updateGlossary(g) } }
    fun deleteWord(id: Long) { viewModelScope.launch { dao.deleteGlossary(id) } }

    suspend fun addStarterTwi(): Int {
        val lines = withContext(Dispatchers.IO) {
            app.assets.open("wordlists/twi_starter.csv").bufferedReader(Charsets.UTF_8).use { it.readLines() }
        }
        val entries = lines.mapNotNull { l ->
            val p = l.split(",", limit = 2)
            if (p.size == 2) GlossaryEntity(language = "Twi", term = p[0].trim(), meaning = p[1].trim(), note = "") else null
        }
        dao.insertGlossaryEntries(entries)
        return entries.size
    }

    // ---- CPD
    fun saveCpd(c: CpdEntity) { viewModelScope.launch { if (c.id == 0L) dao.insertCpd(c) else dao.updateCpd(c) } }
    fun deleteCpd(id: Long) { viewModelScope.launch { dao.deleteCpd(id) } }
}
