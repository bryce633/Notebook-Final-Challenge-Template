package edu.fhnw.notebookandroid.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import edu.fhnw.notebookandroid.auth.Brand
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Light blue from the design. */
val CardBlue = Color(0xFFD3E3FD)

/**
 * One note in the grid: title (or "Untitled"), a 3-line preview and "Edited Dec 9". Tapping opens it.
 * When the content is longer than 3 lines, "View more" expands the card to the full text.
 */
@Composable
fun NoteCard(note: Note, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Kept per card (rememberSaveable also keeps it across rotation).
    var expanded by rememberSaveable(note.id) { mutableStateOf(false) }
    // Set from the text layout: true when the 3-line preview cut the content off.
    var isCutOff by rememberSaveable(note.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBlue),
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = note.title.trim().ifEmpty { "Untitled" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827),
            )
            if (note.content.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note.content,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis, // ends the 3rd line with "…"
                    color = Color(0xFF374151),
                    onTextLayout = { result -> if (!expanded) isCutOff = result.hasVisualOverflow },
                )
                // Its own click target, so it expands the card instead of opening the editor.
                if (isCutOff || expanded) {
                    Text(
                        text = if (expanded) "View less" else "View more",
                        color = Brand,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clickable { expanded = !expanded },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(editedLabel(note.updatedAt), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}

/**
 * "Edited Dec 9" from an ISO date like "2026-12-10T04:30:28.260Z", in the phone's time zone.
 * SimpleDateFormat instead of java.time because minSdk is 24 (java.time needs 26).
 */
private fun editedLabel(updatedAt: String): String =
    try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSX", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(updatedAt)!!
        "Edited " + SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        ""
    }
