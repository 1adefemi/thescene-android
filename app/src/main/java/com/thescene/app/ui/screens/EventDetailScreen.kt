package com.thescene.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thescene.app.LocalRepo
import com.thescene.app.LocalUser
import com.thescene.app.data.Event
import com.thescene.app.data.UserProfile
import com.thescene.app.ui.components.Avatar
import com.thescene.app.ui.components.BackTopBar
import com.thescene.app.ui.components.EmptyState
import com.thescene.app.ui.components.EventBanner
import com.thescene.app.ui.components.FollowButton
import com.thescene.app.ui.components.InfoLine
import com.thescene.app.ui.components.LoadingBox
import com.thescene.app.ui.components.Pill
import com.thescene.app.ui.components.brush
import com.thescene.app.util.Fmt
import com.thescene.app.util.addToCalendar
import com.thescene.app.util.rememberActionRunner
import com.thescene.app.util.shareEvent

@Composable
fun EventDetailScreen(eventId: String, onBack: () -> Unit, onOrg: (String) -> Unit, onFriends: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val context = LocalContext.current
    val runner = rememberActionRunner()
    val events by repo.events.collectAsStateWithLifecycle()
    val orgs by repo.orgs.collectAsStateWithLifecycle()
    val friends by repo.friends.collectAsStateWithLifecycle()
    val event = events?.firstOrNull { it.id == eventId }
    val org = orgs?.firstOrNull { it.id == event?.orgId }
    val isAdmin = org != null && user.uid in org.adminIds
    var showSend by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BackTopBar(title = "", onBack = onBack) {
                if (event != null) {
                    IconButton(onClick = { shareEvent(context, event) }) { Icon(Icons.Outlined.Share, "Share") }
                    if (isAdmin) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Delete event") }
                }
            }
        },
        bottomBar = {
            if (event != null) {
                val saved = event.id in user.savedEventIds
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { runner.run { repo.toggleSave(event.id) } },
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (saved) "Saved" else "Save")
                        }
                        Button(onClick = { showSend = true }, modifier = Modifier.weight(1.4f).height(52.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Send to friends")
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            events == null -> LoadingBox(Modifier.padding(padding))
            event == null -> EmptyState(
                emoji = "🕰️",
                title = "This event isn't on The Scene anymore",
                body = "It already happened or the org took it down.",
                modifier = Modifier.padding(padding),
            ) { OutlinedButton(onClick = onBack) { Text("Go back") } }
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                EventBanner(
                    event,
                    Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(24.dp)),
                    emojiSize = 72,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (event.isLive()) Pill("● HAPPENING NOW", container = MaterialTheme.colorScheme.primary)
                    Pill("${event.category.emoji} ${event.category.label}", container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
                    if (event.freeFood) Pill("🍕 Free food", container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(event.title, style = MaterialTheme.typography.headlineMedium)

                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onOrg(event.orgId) }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(event.orgName, brush = event.category.brush())
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(event.orgName, style = MaterialTheme.typography.titleMedium)
                        if (org != null) SmallHint("${org.followerCount} followers")
                    }
                    if (org != null) {
                        FollowButton(following = org.id in user.followingOrgIds, onClick = { runner.run { repo.toggleFollow(org.id) } })
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InfoLine(Icons.Outlined.Schedule, "${Fmt.longDate(event.startAt)}\n${Fmt.timeRange(event.startAt, event.endAt)}")
                        InfoLine(Icons.Outlined.Place, event.location)
                        if (event.freeFood) InfoLine(Icons.Outlined.Restaurant, "Free food while it lasts")
                        TextButton(onClick = { addToCalendar(context, event) }) {
                            Icon(Icons.Outlined.EventAvailable, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add to calendar")
                        }
                    }
                }

                val going = friendsWhoSaved(event.id, friends)
                if (going.isNotEmpty() || event.savedCount > 0) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            if (going.isNotEmpty()) {
                                Text("👥 ${going.joinToString()} saved this", style = MaterialTheme.typography.titleMedium)
                                Text("Send it to them and go together.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text("${event.savedCount} people saved this", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                if (event.description.isNotBlank()) {
                    Text("About", style = MaterialTheme.typography.titleMedium)
                    Text(event.description, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSend && event != null) {
        SendToFriendsSheet(
            event = event,
            friends = friends,
            onDismiss = { showSend = false },
            onAddFriends = { showSend = false; onFriends() },
        )
    }

    if (confirmDelete && event != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this event?") },
            text = { Text("It disappears for everyone, including people who saved it.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    runner.run(success = "Event deleted", onSuccess = onBack) { repo.deleteEvent(event.id) }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SendToFriendsSheet(event: Event, friends: List<UserProfile>, onDismiss: () -> Unit, onAddFriends: () -> Unit) {
    val repo = LocalRepo.current
    val context = LocalContext.current
    val runner = rememberActionRunner()
    val selected = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Send to friends", style = MaterialTheme.typography.titleLarge)
            SmallHint("It lands in their Scene inbox with a link to ${event.title}.")

            if (friends.isEmpty()) {
                Text("You haven't added any friends yet.", style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(onClick = onAddFriends) { Text("Add friends") }
            } else {
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(friends, key = { it.uid }) { friend ->
                        val checked = friend.uid in selected
                        val toggle = { if (checked) selected.remove(friend.uid) else selected.add(friend.uid); Unit }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = toggle).padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(friend.name, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(friend.name, style = MaterialTheme.typography.titleMedium)
                                if (friend.username.isNotEmpty()) SmallHint("@${friend.username}")
                            }
                            Checkbox(checked = checked, onCheckedChange = { toggle() })
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Add a note") },
                    placeholder = { Text("We going? 👀") },
                )
                Button(
                    onClick = {
                        sending = true
                        val count = selected.size
                        runner.run(
                            success = "Sent to $count friend${if (count == 1) "" else "s"}",
                            onSuccess = onDismiss,
                            onFinally = { sending = false },
                        ) { repo.sendToFriends(event, selected.toList(), note.trim()) }
                    },
                    enabled = selected.isNotEmpty() && !sending,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(if (selected.isEmpty()) "Pick friends" else "Send to ${selected.size}") }
            }
            TextButton(onClick = { shareEvent(context, event) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share by text, DM or group chat")
            }
        }
    }
}
