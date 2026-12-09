package com.thescene.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.thescene.app.LocalRepo
import com.thescene.app.LocalUser
import com.thescene.app.data.Category
import com.thescene.app.data.EventDraft
import com.thescene.app.ui.components.BackTopBar
import com.thescene.app.ui.components.EmptyState
import com.thescene.app.ui.components.LoadingBox
import com.thescene.app.ui.components.brush
import com.thescene.app.util.Fmt
import com.thescene.app.util.rememberActionRunner
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeLabel = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostEventScreen(
    initialOrgId: String?,
    onBack: () -> Unit,
    onCreateOrg: () -> Unit,
    onPosted: (String) -> Unit,
) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val orgs by repo.orgs.collectAsStateWithLifecycle()

    val nextHour = remember { LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0) }
    var orgId by rememberSaveable { mutableStateOf(initialOrgId) }
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Category.SOCIAL) }
    var date by rememberSaveable { mutableStateOf(if (nextHour == LocalTime.MIDNIGHT) LocalDate.now().plusDays(1) else LocalDate.now()) }
    var start by rememberSaveable { mutableStateOf(nextHour) }
    var end by rememberSaveable { mutableStateOf(nextHour.plusHours(2)) }
    var location by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var freeFood by rememberSaveable { mutableStateOf(false) }
    var image by rememberSaveable { mutableStateOf<Uri?>(null) }
    var picking by remember { mutableStateOf<String?>(null) } // "date" | "start" | "end"
    var posting by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) image = uri
    }

    Scaffold(topBar = { BackTopBar("Post an event", onBack) }) { padding ->
        val all = orgs
        if (all == null) {
            LoadingBox(Modifier.padding(padding)); return@Scaffold
        }
        val myOrgs = all.filter { user.uid in it.adminIds }
        if (myOrgs.isEmpty()) {
            EmptyState(
                emoji = "🏛️",
                title = "Post as an org",
                body = "Events on The Scene come from student orgs. Create your org's page first. It takes 30 seconds.",
                modifier = Modifier.padding(padding),
            ) { Button(onClick = onCreateOrg) { Text("Create an org") } }
            return@Scaffold
        }
        val selectedOrg = myOrgs.firstOrNull { it.id == orgId } ?: myOrgs.first()

        val zone = ZoneId.systemDefault()
        val startAt = LocalDateTime.of(date, start).atZone(zone).toInstant().toEpochMilli()
        // An end time earlier than the start means the event runs past midnight.
        val endDate = if (!end.isAfter(start)) date.plusDays(1) else date
        val endAt = LocalDateTime.of(endDate, end).atZone(zone).toInstant().toEpochMilli()
        val inPast = endAt < System.currentTimeMillis()
        val canPost = title.isNotBlank() && location.isNotBlank() && !inPast && !posting

        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (myOrgs.size > 1) {
                Label("Posting as")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    myOrgs.forEach { org ->
                        FilterChip(selected = org.id == selectedOrg.id, onClick = { orgId = org.id }, label = { Text(org.name) })
                    }
                }
            } else {
                SmallHint("Posting as ${selectedOrg.name}")
            }

            // Flyer
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(category.brush())
                    .clickable { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) {
                if (image != null) {
                    AsyncImage(model = image, contentDescription = "Flyer", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    IconButton(onClick = { image = null }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.5f), contentColor = Color.White) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove flyer", modifier = Modifier.padding(4.dp))
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                        Text("Add a flyer (optional)", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            OutlinedTextField(
                value = title, onValueChange = { title = it.take(80) },
                label = { Text("Event name") }, placeholder = { Text("Free Pizza + Game Night") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )

            Label("What kind of event?")
            CategoryPicker(category) { category = it }

            Label("When")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickerButton(Icons.Outlined.CalendarMonth, Fmt.dayLabel(date), Modifier.weight(1.2f)) { picking = "date" }
                PickerButton(Icons.Outlined.Schedule, start.format(timeLabel), Modifier.weight(1f)) { picking = "start" }
                PickerButton(null, "to ${end.format(timeLabel)}", Modifier.weight(1f)) { picking = "end" }
            }
            if (endDate != date) SmallHint("Ends the next day")
            if (inPast) Text("That time has already passed.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

            OutlinedTextField(
                value = location, onValueChange = { location = it.take(100) },
                label = { Text("Where") }, placeholder = { Text("Student Union, Room 2105") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description, onValueChange = { description = it.take(1000) },
                label = { Text("Details") }, placeholder = { Text("What should people know? Bring anything?") },
                minLines = 3, modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🍕 Free food", style = MaterialTheme.typography.titleMedium)
                    SmallHint("Shows up under the Free food filter")
                }
                Switch(checked = freeFood, onCheckedChange = { freeFood = it })
            }

            Button(
                onClick = {
                    posting = true
                    val draft = EventDraft(
                        orgId = selectedOrg.id, title = title, description = description, category = category,
                        location = location, startAt = startAt, endAt = endAt, freeFood = freeFood, imageUri = image,
                    )
                    runner.run(success = "Posted! It's on The Scene.", onFinally = { posting = false }) {
                        val id = repo.postEvent(draft)
                        onPosted(id)
                    }
                },
                enabled = canPost,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                if (posting) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("Post to The Scene")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    when (picking) {
        "date" -> {
            val today = LocalDate.now()
            val state = rememberDatePickerState(
                initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                        !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isBefore(today)
                },
            )
            DatePickerDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                        picking = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
            ) { DatePicker(state = state) }
        }
        "start", "end" -> {
            val isStart = picking == "start"
            val initial = if (isStart) start else end
            val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = false)
            AlertDialog(
                onDismissRequest = { picking = null },
                title = { Text(if (isStart) "Starts at" else "Ends at") },
                text = { TimePicker(state = state) },
                confirmButton = {
                    TextButton(onClick = {
                        val picked = LocalTime.of(state.hour, state.minute)
                        if (isStart) {
                            // Keep the same duration when the start moves.
                            val minutes = java.time.Duration.between(start, end).toMinutes().let { if (it <= 0) it + 24 * 60 else it }
                            start = picked
                            end = picked.plusMinutes(minutes)
                        } else {
                            end = picked
                        }
                        picking = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun PickerButton(icon: ImageVector?, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, maxLines = 1)
    }
}
