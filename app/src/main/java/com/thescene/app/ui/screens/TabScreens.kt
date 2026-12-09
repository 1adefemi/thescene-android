package com.thescene.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thescene.app.LocalRepo
import com.thescene.app.LocalUser
import com.thescene.app.ui.components.Avatar
import com.thescene.app.ui.components.EmptyState
import com.thescene.app.ui.components.EventCard
import com.thescene.app.ui.components.LoadingBox
import com.thescene.app.ui.components.ScreenTitle
import com.thescene.app.ui.components.SectionHeader
import com.thescene.app.ui.components.brush
import com.thescene.app.util.Fmt
import com.thescene.app.util.rememberActionRunner

private val listPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)

@Composable
fun FollowingScreen(onEvent: (String) -> Unit, onOrg: (String) -> Unit, onBrowseOrgs: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val events by repo.events.collectAsStateWithLifecycle()
    val orgs by repo.orgs.collectAsStateWithLifecycle()
    val friends by repo.friends.collectAsStateWithLifecycle()

    Scaffold { padding ->
        val allEvents = events
        val allOrgs = orgs
        if (allEvents == null || allOrgs == null) {
            LoadingBox(Modifier.padding(padding)); return@Scaffold
        }
        val followed = allOrgs.filter { it.id in user.followingOrgIds }
        val feed = allEvents.filter { it.orgId in user.followingOrgIds }

        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = listPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenTitle("Following", "From the orgs you care about") {
                    TextButton(onClick = onBrowseOrgs) {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Find orgs")
                    }
                }
            }
            if (followed.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🫶",
                        title = "Follow the orgs you like",
                        body = "Their events show up here, so you see the stuff you care about first.",
                    ) { Button(onClick = onBrowseOrgs) { Text("Browse orgs") } }
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(followed, key = { it.id }) { org ->
                            Column(
                                Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).clickable { onOrg(org.id) }.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Avatar(org.name, size = 60.dp, brush = org.category.brush())
                                Text(
                                    org.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
                if (feed.isEmpty()) {
                    item {
                        EmptyState("😴", "Quiet for now", "None of your orgs have anything coming up. Check Discover for everything else.")
                    }
                } else {
                    item { SectionHeader("Coming up") }
                    items(feed, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            saved = event.id in user.savedEventIds,
                            friendsGoing = friendsWhoSaved(event.id, friends),
                            onClick = { onEvent(event.id) },
                            onToggleSave = { runner.run { repo.toggleSave(event.id) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SavedScreen(onEvent: (String) -> Unit, onDiscover: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val events by repo.events.collectAsStateWithLifecycle()
    val friends by repo.friends.collectAsStateWithLifecycle()

    Scaffold { padding ->
        val all = events
        if (all == null) {
            LoadingBox(Modifier.padding(padding)); return@Scaffold
        }
        val saved = all.filter { it.id in user.savedEventIds }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = listPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ScreenTitle("Saved", "Your plans. Past events drop off automatically.") }
            if (saved.isEmpty()) {
                item {
                    EmptyState("🔖", "Nothing saved yet", "Tap the bookmark on anything you want to go to.") {
                        Button(onClick = onDiscover) { Text("Find something to do") }
                    }
                }
            }
            items(saved, key = { it.id }) { event ->
                EventCard(
                    event = event,
                    saved = true,
                    friendsGoing = friendsWhoSaved(event.id, friends),
                    onClick = { onEvent(event.id) },
                    onToggleSave = { runner.run { repo.toggleSave(event.id) } },
                )
            }
        }
    }
}

@Composable
fun InboxScreen(onEvent: (String) -> Unit, onFriends: () -> Unit) {
    val repo = LocalRepo.current
    val runner = rememberActionRunner()
    val inbox by repo.inbox.collectAsStateWithLifecycle()

    Scaffold { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = listPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle("Inbox", "Events your friends sent you") {
                    TextButton(onClick = onFriends) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Friends")
                    }
                }
            }
            if (inbox.isEmpty()) {
                item {
                    EmptyState("📬", "No invites yet", "When friends send you an event, it shows up here.") {
                        FilledTonalButton(onClick = onFriends) { Text("Add friends") }
                    }
                }
            }
            items(inbox, key = { it.id }) { item ->
                Card(
                    onClick = {
                        if (!item.read) runner.run { repo.markRead(item.id) }
                        onEvent(item.eventId)
                    },
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.read) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.primaryContainer,
                    ),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(item.fromName, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${item.fromName} sent you ${item.eventTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (item.read) FontWeight.Medium else FontWeight.Bold,
                            )
                            if (item.note.isNotBlank()) Text("“${item.note}”", style = MaterialTheme.typography.bodyMedium)
                            SmallHint(Fmt.ago(item.sentAt))
                        }
                        if (!item.read) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                        }
                    }
                }
            }
        }
    }
}
