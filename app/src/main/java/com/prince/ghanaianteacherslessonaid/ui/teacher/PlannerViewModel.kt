package com.prince.ghanaianteacherslessonaid.ui.teacher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prince.ghanaianteacherslessonaid.data.local.AppDatabase
import com.prince.ghanaianteacherslessonaid.data.local.DiaryEntity
import com.prince.ghanaianteacherslessonaid.data.local.EventEntity
import com.prince.ghanaianteacherslessonaid.data.local.LessonNoteEntity
import com.prince.ghanaianteacherslessonaid.data.local.SchemeTopicEntity
import com.prince.ghanaianteacherslessonaid.data.local.TimetableEntity
import com.prince.ghanaianteacherslessonaid.data.local.TlmItemEntity
import com.prince.ghanaianteacherslessonaid.domain.logic.MetaParser
import com.prince.ghanaianteacherslessonaid.reminders.ReminderScheduler
import com.prince.ghanaianteacherslessonaid.util.Dates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/** Calendar, timetable, scheme of learning, diary, TLM checklist. */
class PlannerViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getDatabase(app).plannerDao()
    private fun <T> Flow<List<T>>.state(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val events = dao.events().state()
    val timetable = dao.timetable().state()
    val scheme = dao.schemeTopics().state()
    val diary = dao.diary().state()
    val lessonNotes = dao.lessonNotes().state()
    val allTlm = dao.allTlm().state()

    // ---- calendar (saving also sets or cancels the phone reminder)
    fun saveEvent(e: EventEntity) {
        viewModelScope.launch {
            val id = if (e.id == 0L) dao.insertEvent(e) else { dao.updateEvent(e); e.id }
            ReminderScheduler.schedule(app, e.copy(id = id))
        }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancel(app, id)
            dao.deleteEvent(id)
        }
    }

    // ---- timetable
    fun saveSlot(s: TimetableEntity) { viewModelScope.launch { if (s.id == 0L) dao.insertSlot(s) else dao.updateSlot(s) } }
    fun deleteSlot(id: Long) { viewModelScope.launch { dao.deleteSlot(id) } }

    // ---- scheme of learning
    fun addTopics(className: String, subject: String, term: Int, startWeek: Int, lines: String) {
        val topics = lines.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (topics.isEmpty()) return
        val list = topics.mapIndexed { i, t ->
            SchemeTopicEntity(className = className.trim(), subject = subject.trim(), term = term, week = startWeek + i, topic = t, done = false, doneDate = "")
        }
        viewModelScope.launch { dao.insertTopics(list) }
    }

    fun saveTopic(t: SchemeTopicEntity) { viewModelScope.launch { dao.updateTopic(t) } }
    fun toggleTopic(t: SchemeTopicEntity) {
        viewModelScope.launch { dao.updateTopic(t.copy(done = !t.done, doneDate = if (t.done) "" else Dates.today())) }
    }
    fun deleteTopic(id: Long) { viewModelScope.launch { dao.deleteTopic(id) } }

    // ---- diary
    fun saveDiary(d: DiaryEntity) { viewModelScope.launch { if (d.id == 0L) dao.insertDiary(d) else dao.updateDiary(d) } }
    fun deleteDiary(d: DiaryEntity) {
        viewModelScope.launch {
            if (d.audioFile.isNotBlank()) File(File(app.filesDir, "diary_audio"), d.audioFile).delete()
            dao.deleteDiary(d.id)
        }
    }

    // ---- TLM checklist
    fun addTlm(noteId: Long, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch { dao.insertTlm(TlmItemEntity(noteId = noteId, text = text.trim(), done = false)) }
    }
    fun toggleTlm(i: TlmItemEntity) { viewModelScope.launch { dao.updateTlm(i.copy(done = !i.done)) } }
    fun deleteTlm(id: Long) { viewModelScope.launch { dao.deleteTlm(id) } }
    fun deleteNote(id: Long) { viewModelScope.launch { dao.deleteLessonNoteCascade(id) } }
}

/** Edits one lesson note. The draft survives rotation. */
class LessonNoteEditorViewModel(app: Application, noteId: Long, fromPdf: String?) : AndroidViewModel(app) {
    private val dao = AppDatabase.getDatabase(app).plannerDao()

    private val _draft = MutableStateFlow(blank(fromPdf))
    val draft: StateFlow<LessonNoteEntity> = _draft.asStateFlow()
    private val _loaded = MutableStateFlow(noteId == 0L)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    init {
        if (noteId != 0L) {
            viewModelScope.launch {
                dao.lessonNoteById(noteId)?.let { _draft.value = it }
                _loaded.value = true
            }
        }
    }

    fun tlm(): Flow<List<TlmItemEntity>> = dao.tlmFor(_draft.value.id)

    fun update(change: (LessonNoteEntity) -> LessonNoteEntity) { _draft.value = change(_draft.value) }

    /** Saves (insert or update). Returns the note's id. */
    suspend fun save(): Long {
        val n = _draft.value.copy(updatedAt = System.currentTimeMillis(),
            title = _draft.value.title.ifBlank { _draft.value.subject.ifBlank { "Lesson note" } })
        return if (n.id == 0L) {
            val id = dao.insertLessonNote(n)
            _draft.value = n.copy(id = id)
            id
        } else {
            dao.updateLessonNote(n)
            _draft.value = n
            n.id
        }
    }

    fun addTlm(text: String) {
        if (text.isBlank() || _draft.value.id == 0L) return
        viewModelScope.launch { dao.insertTlm(TlmItemEntity(noteId = _draft.value.id, text = text.trim(), done = false)) }
    }
    fun toggleTlm(i: TlmItemEntity) { viewModelScope.launch { dao.updateTlm(i.copy(done = !i.done)) } }
    fun deleteTlm(id: Long) { viewModelScope.launch { dao.deleteTlm(id) } }

    private fun blank(fromPdf: String?): LessonNoteEntity {
        val meta = fromPdf?.let { MetaParser.parse(it) }
        return LessonNoteEntity(
            title = meta?.subject.orEmpty(),
            classLevel = meta?.classLevel.orEmpty(),
            subject = meta?.subject.orEmpty(),
            week = meta?.week?.removePrefix("Week ").orEmpty(),
            date = Dates.today(),
            duration = "60 minutes",
            strand = "", subStrand = "", contentStandard = "", indicator = "", competencies = "",
            tlm = "", starter = "", mainActivities = "", plenary = "", evaluation = "",
            reference = if (fromPdf != null) "Library: ${fromPdf.substringBeforeLast('.')}" else "",
            sourcePdfId = fromPdf.orEmpty()
        )
    }
}
