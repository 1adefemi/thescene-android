package com.thescene.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thescene.app.LocalRepo
import com.thescene.app.LocalUser
import com.thescene.app.data.Category
import com.thescene.app.data.Event
import com.thescene.app.data.UserProfile
import com.thescene.app.ui.components.EmptyState
import com.thescene.app.ui.components.EventCard
import com.thescene.app.ui.components.LoadingBox
import com.thescene.app.ui.components.ScreenTitle
import com.thescene.app.ui.components.SectionHeader
import com.thescene.app.util.Fmt
import com.thescene.app.util.rememberActionRunner
import java.time.LocalDate

private val quickFilters = listOf(
    "ALL" to "All",
    "TODAY" to "Today",
    "WEEK" to "This week",
    "FOOD" to "🍕 Free food",
) + Category.entries.map { "cat:${it.name}" to "${it.emoji} ${it.label}" }

private fun List<Event>.applyFilters(query: String, filter: String, now: Long): List<Event> {
    val q = query.trim().lowercase()
    val today = Fmt.today()
    return filter { e ->
        val day = Fmt.date(e.startAt)
        val matchesQuery = q.isEmpty() ||
            listOf(e.title, e.orgName, e.location, e.description, e.category.label).any { it.lowercase().contains(q) }
        val matchesFilter = when {
            filter == "TODAY" -> !day.isAfter(today)
            filter == "WEEK" -> day.isBefore(today.plusDays(7))
            filter == "FOOD" -> e.freeFood
            filter.startsWith("cat:") -> e.category.name == filter.removePrefix("cat:")
            else -> true
        }
        e.endAt >= now && matchesQuery && matchesFilter
    }
}

/** Events already in progress are listed under today. */
private fun feedDay(e: Event, today: LocalDate): LocalDate = Fmt.date(e.startAt).let { if (it.isBefore(today)) today else it }

/** Names of friends who saved this event, for the "go together" hint on cards. */
fun friendsWhoSaved(eventId: String, friends: List<UserProfile>): List<String> =
    friends.filter { eventId in it.savedEventIds }.map { it.name.substringBefore(" ") }

@Composable
fun DiscoverScreen(onEvent: (String) -> Unit, onPost: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val events by repo.events.collectAsStateWithLifecycle()
    val friends by repo.friends.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onPost,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Post event") },
            )
        },
    ) { padding ->
        val all = events
        if (all == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        val now = remember(all) { System.currentTimeMillis() }
        val today = Fmt.today()
        val filtered = remember(all, query, filter) { all.applyFilters(query, filter, now) }
        val grouped = remember(filtered) { filtered.groupBy { feedDay(it, today) } }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenTitle("The Scene", "What's happening on campus")
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search events, orgs, places") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, contentDescription = "Clear") }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickFilters, key = { it.first }) { (key, label) ->
                        FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🔭",
                        title = if (all.isEmpty()) "Nothing posted yet" else "No events match",
                        body = if (all.isEmpty()) "Be the first: if your org has something coming up, post it."
                        else "Try a different filter or search.",
                    ) {
                        if (all.isNotEmpty()) TextButton(onClick = { query = ""; filter = "ALL" }) { Text("Show everything") }
                    }
                }
            }
            grouped.forEach { (day, dayEvents) ->
                item(key = "header-$day") {
                    SectionHeader(
                        "${Fmt.dayLabel(day)}  ·  ${dayEvents.size} event${if (dayEvents.size == 1) "" else "s"}",
                    )
                }
                items(dayEvents, key = { it.id }) { event ->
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

@Composable
internal fun SmallHint(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}
