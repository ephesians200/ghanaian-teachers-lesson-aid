@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.prince.ghanaianteacherslessonaid.ui.study

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.prince.ghanaianteacherslessonaid.ads.NativeAdRow
import com.prince.ghanaianteacherslessonaid.ads.NativeAdState
import com.prince.ghanaianteacherslessonaid.ads.rememberNativeAd
import com.prince.ghanaianteacherslessonaid.data.local.CpdEntity
import com.prince.ghanaianteacherslessonaid.data.local.FlashcardEntity
import com.prince.ghanaianteacherslessonaid.data.local.GlossaryEntity
import com.prince.ghanaianteacherslessonaid.ui.components.EmptyState
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandBlue
import com.prince.ghanaianteacherslessonaid.ui.theme.BrandGreen
import com.prince.ghanaianteacherslessonaid.ui.tools.*
import com.prince.ghanaianteacherslessonaid.util.Dates
import kotlinx.coroutines.launch
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Flashcards
// ---------------------------------------------------------------------------------------------

@Composable
fun FlashcardsScreen(onBack: () -> Unit) {
    val vm = appViewModel("study") { StudyViewModel(it) }
    val context = LocalContext.current
    val cards by vm.flashcards.collectAsState()
    var studying by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var bulk by remember { mutableStateOf(false) }
    var deletingDeck by remember { mutableStateOf<String?>(null) }
    val decks = cards.groupBy { it.deck }
    val adState = rememberNativeAd()

    val deck = studying
    if (deck != null && decks[deck] != null) {
        StudyDeck(deck, decks.getValue(deck), onBack = { studying = null }, onDelete = { vm.deleteCard(it) })
        return
    }

    ToolScaffold(
        title = "Flashcards",
        subtitle = "Revision decks for your class",
        onBack = onBack,
        actions = {
            IconButton(onClick = { bulk = true }) { Icon(Icons.Filled.PlaylistAdd, "Add many cards", tint = Color.White) }
        },
        fab = { AddFab(onClick = { adding = true }, description = "Add card") }
    ) {
        if (decks.isEmpty()) {
            EmptyState(Icons.Filled.Style, "No flashcards yet", "Tap + to make a card, or the list button to add many at once (\"word = meaning\", one per line).")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                items(decks.keys.toList(), key = { it }) { name ->
                    RowCard(onClick = { studying = name }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Filled.Style, BrandBlue)
                            HSpace(12)
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleMedium)
                                SmallLabel("${decks.getValue(name).size} cards")
                            }
                            IconButton(onClick = { deletingDeck = name }) { Icon(Icons.Filled.Delete, "Delete deck") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) {
        var d by remember { mutableStateOf(decks.keys.firstOrNull().orEmpty()) }
        var front by remember { mutableStateOf("") }
        var back by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("New flashcard") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField("Deck", d, { d = it }, placeholder = "e.g. Science words")
                    FormField("Front (question)", front, { front = it }, singleLine = false, minLines = 2)
                    FormField("Back (answer)", back, { back = it }, singleLine = false, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(enabled = d.isNotBlank() && front.isNotBlank() && back.isNotBlank(), onClick = {
                    vm.saveCard(FlashcardEntity(deck = d.trim(), front = front.trim(), back = back.trim())); adding = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } }
        )
    }
    if (bulk) {
        var d by remember { mutableStateOf(decks.keys.firstOrNull().orEmpty()) }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { bulk = false },
            title = { Text("Add many cards") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormField("Deck", d, { d = it })
                    FormField("One card per line:  front = back", text, { text = it }, singleLine = false, minLines = 6)
                }
            },
            confirmButton = {
                TextButton(enabled = d.isNotBlank() && text.isNotBlank(), onClick = {
                    val n = vm.addCards(d, text)
                    Toast.makeText(context, if (n > 0) "Added $n cards" else "No cards found. Use: front = back", Toast.LENGTH_SHORT).show()
                    if (n > 0) bulk = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { bulk = false }) { Text("Cancel") } }
        )
    }
    deletingDeck?.let { name ->
        ConfirmDialog("Delete deck \"$name\"?", "All its cards are removed.", onConfirm = { vm.deleteDeck(name) }, onDismiss = { deletingDeck = null })
    }
}

@Composable
private fun StudyDeck(name: String, deckCards: List<FlashcardEntity>, onBack: () -> Unit, onDelete: (Long) -> Unit) {
    var order by remember(name, deckCards.size) { mutableStateOf(deckCards.map { it.id }) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var showBack by rememberSaveable { mutableStateOf(false) }
    val byId = deckCards.associateBy { it.id }
    val safeIndex = index.coerceIn(0, (order.size - 1).coerceAtLeast(0))
    val card = order.getOrNull(safeIndex)?.let { byId[it] }

    ToolScaffold(
        title = name,
        subtitle = if (order.isEmpty()) null else "Card ${safeIndex + 1} of ${order.size}",
        onBack = onBack,
        actions = {
            IconButton(onClick = { order = order.shuffled(); index = 0; showBack = false }) { Icon(Icons.Filled.Shuffle, "Shuffle", tint = Color.White) }
        }
    ) {
        if (card == null) {
            EmptyState(Icons.Filled.Style, "This deck is empty", "Go back and add some cards.")
            return@ToolScaffold
        }
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (showBack) BrandGreen.copy(alpha = 0.14f) else BrandBlue.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                    .clickable { showBack = !showBack }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SmallLabel(if (showBack) "ANSWER" else "QUESTION  (tap to flip)")
                    Spacer(Modifier.height(12.dp))
                    Text(if (showBack) card.back else card.front, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(enabled = safeIndex > 0, onClick = { index = safeIndex - 1; showBack = false }) { Text("Previous") }
                IconButton(onClick = { onDelete(card.id) }) { Icon(Icons.Filled.Delete, "Delete this card") }
                Button(enabled = safeIndex < order.size - 1, onClick = { index = safeIndex + 1; showBack = false }) { Text("Next") }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Word lists (Twi, Ga, Ewe, ...)
// ---------------------------------------------------------------------------------------------

private val languages = listOf("Twi", "Fante", "Ga", "Ewe", "Dagbani", "Nzema", "Other")

@Composable
fun GlossaryScreen(onBack: () -> Unit) {
    val vm = appViewModel("study") { StudyViewModel(it) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val all by vm.glossary.collectAsState()
    var language by rememberSaveable { mutableStateOf("Twi") }
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<GlossaryEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<GlossaryEntity?>(null) }
    val shown = all.filter { it.language == language && (query.isBlank() || it.term.contains(query, true) || it.meaning.contains(query, true)) }
    val adState = rememberNativeAd()

    ToolScaffold(
        title = "Word lists",
        subtitle = "Local-language words and meanings",
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add word") }
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DropdownField("Language", languages, language, { language = it })
            FormField("Search", query, { query = it })
        }
        if (shown.isEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                EmptyState(Icons.Filled.Translate, if (all.none { it.language == language }) "No $language words yet" else "No match",
                    "Tap + to add a word and its meaning. Your lists stay on this phone and work offline.")
                if (language == "Twi" && all.none { it.language == "Twi" }) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            val n = vm.addStarterTwi()
                            Toast.makeText(context, "Added $n starter words. Please check them with a Twi speaker.", Toast.LENGTH_LONG).show()
                        }
                    }) { Text("Add a starter Twi list") }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (adState !is NativeAdState.Failed) {
                    item(key = "native-ad") { NativeAdRow(adState) }
                }
                items(shown, key = { it.id }) { g ->
                    RowCard(onClick = { editing = g }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(g.term, style = MaterialTheme.typography.titleMedium, color = BrandBlue)
                                Text(g.meaning)
                                if (g.note.isNotBlank()) SmallLabel(g.note)
                            }
                            IconButton(onClick = { deleting = g }) { Icon(Icons.Filled.Delete, "Delete word") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (adding) WordDialog(null, language, { vm.saveWord(it) }) { adding = false }
    editing?.let { g -> WordDialog(g, g.language, { vm.saveWord(it) }) { editing = null } }
    deleting?.let { g -> ConfirmDialog("Delete \"${g.term}\"?", g.meaning, onConfirm = { vm.deleteWord(g.id) }, onDismiss = { deleting = null }) }
}

@Composable
private fun WordDialog(existing: GlossaryEntity?, defaultLanguage: String, onSave: (GlossaryEntity) -> Unit, onDismiss: () -> Unit) {
    var lang by remember { mutableStateOf(existing?.language ?: defaultLanguage) }
    var term by remember { mutableStateOf(existing?.term.orEmpty()) }
    var meaning by remember { mutableStateOf(existing?.meaning.orEmpty()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add word" else "Edit word") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField("Language", languages, lang, { lang = it })
                FormField("Word or phrase", term, { term = it })
                FormField("Meaning in English", meaning, { meaning = it })
                FormField("Note (optional)", note, { note = it })
            }
        },
        confirmButton = {
            TextButton(enabled = term.isNotBlank() && meaning.isNotBlank(), onClick = {
                onSave(GlossaryEntity(existing?.id ?: 0L, lang, term.trim(), meaning.trim(), note.trim())); onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------------------------------
// CPD tracker
// ---------------------------------------------------------------------------------------------

@Composable
fun CpdScreen(onBack: () -> Unit) {
    val vm = appViewModel("study") { StudyViewModel(it) }
    val items by vm.cpd.collectAsState()
    var editing by remember { mutableStateOf<CpdEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<CpdEntity?>(null) }
    val total = items.sumOf { it.hours }

    ToolScaffold(
        title = "CPD tracker",
        subtitle = "${String.format(Locale.US, "%.1f", total)} hours recorded",
        onBack = onBack,
        fab = { AddFab(onClick = { adding = true }, description = "Add activity") }
    ) {
        if (items.isEmpty()) {
            EmptyState(Icons.Filled.School, "No activities yet", "Record workshops, courses and INSET sessions so you can show your professional development.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { c ->
                    RowCard(onClick = { editing = c }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                SmallLabel(listOf(c.provider, Dates.pretty(c.date), "${String.format(Locale.US, "%.1f", c.hours)} h").filter { it.isNotBlank() }.joinToString("  •  "))
                                if (c.note.isNotBlank()) SmallLabel(c.note)
                            }
                            IconButton(onClick = { deleting = c }) { Icon(Icons.Filled.Delete, "Delete activity") }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
    if (adding) CpdDialog(null, { vm.saveCpd(it) }) { adding = false }
    editing?.let { c -> CpdDialog(c, { vm.saveCpd(it) }) { editing = null } }
    deleting?.let { c -> ConfirmDialog("Delete \"${c.title}\"?", "", onConfirm = { vm.deleteCpd(c.id) }, onDismiss = { deleting = null }) }
}

@Composable
private fun CpdDialog(existing: CpdEntity?, onSave: (CpdEntity) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var provider by remember { mutableStateOf(existing?.provider.orEmpty()) }
    var date by remember { mutableStateOf(existing?.date ?: Dates.today()) }
    var hours by remember { mutableStateOf(existing?.let { String.format(Locale.US, "%.1f", it.hours) } ?: "") }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add activity" else "Edit activity") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Title", title, { title = it }, placeholder = "e.g. INSET on literacy")
                FormField("Organised by", provider, { provider = it })
                DateField("Date", date, { date = it })
                FormField("Hours", hours, { hours = it }, number = true)
                FormField("Note / certificate number", note, { note = it })
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && (hours.toDoubleOrNull() ?: -1.0) >= 0.0, onClick = {
                onSave(CpdEntity(existing?.id ?: 0L, title.trim(), provider.trim(), date, hours.toDouble(), note.trim())); onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
