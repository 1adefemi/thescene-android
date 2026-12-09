package com.thescene.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thescene.app.LocalRepo
import com.thescene.app.LocalUser
import com.thescene.app.data.Category
import com.thescene.app.data.Org
import com.thescene.app.ui.components.Avatar
import com.thescene.app.ui.components.BackTopBar
import com.thescene.app.ui.components.EmptyState
import com.thescene.app.ui.components.EventCard
import com.thescene.app.ui.components.FollowButton
import com.thescene.app.ui.components.LoadingBox
import com.thescene.app.ui.components.ScreenTitle
import com.thescene.app.ui.components.SectionHeader
import com.thescene.app.ui.components.brush
import com.thescene.app.util.rememberActionRunner

// ---- Profile ---------------------------------------------------------------------------------

@Composable
fun ProfileScreen(onOrg: (String) -> Unit, onCreateOrg: () -> Unit, onBrowseOrgs: () -> Unit, onFriends: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val orgs by repo.orgs.collectAsStateWithLifecycle()
    val friends by repo.friends.collectAsStateWithLifecycle()
    val myOrgs = orgs.orEmpty().filter { user.uid in it.adminIds }

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScreenTitle("Profile")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(user.name, size = 64.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(user.name, style = MaterialTheme.typography.titleLarge)
                    if (user.username.isNotEmpty()) SmallHint("@${user.username}")
                    SmallHint(user.email)
                }
            }
            if (repo.isDemo) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(
                        "You're in demo mode. Changes reset when the app restarts. Add google-services.json to go live.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            SectionHeader("Your orgs")
            SmallHint("Run a club? Create its page here, then post events in about a minute.")
            myOrgs.forEach { org -> OrgListItem(org, onClick = { onOrg(org.id) }) }
            OutlinedButton(onClick = onCreateOrg, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Create an org")
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            ListItem(
                headlineContent = { Text("Friends") },
                supportingContent = { Text("${friends.size} added") },
                leadingContent = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onFriends),
            )
            ListItem(
                headlineContent = { Text("Browse all orgs") },
                supportingContent = { Text("${user.followingOrgIds.size} following") },
                leadingContent = { Icon(Icons.Outlined.Groups, contentDescription = null) },
                trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onBrowseOrgs),
            )
            ListItem(
                headlineContent = { Text("Sign out") },
                leadingContent = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { runner.run { repo.signOut() } },
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OrgListItem(org: Org, onClick: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(org.name, size = 48.dp, brush = org.category.brush())
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(org.name, style = MaterialTheme.typography.titleMedium)
            SmallHint("${org.category.emoji} ${org.category.label} · ${org.followerCount} followers")
        }
        trailing()
    }
}

// ---- Friends ---------------------------------------------------------------------------------

@Composable
fun FriendsScreen(onBack: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val friends by repo.friends.collectAsStateWithLifecycle()
    var username by rememberSaveable { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }

    Scaffold(topBar = { BackTopBar("Friends", onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                if (user.username.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Text(
                            "Tell friends to add you: @${user.username}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.trim().lowercase() },
                        label = { Text("Add by username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            adding = true
                            val handle = username
                            runner.run(
                                success = "Added @$handle",
                                onSuccess = { username = "" },
                                onFinally = { adding = false },
                            ) { repo.addFriend(handle) }
                        },
                        enabled = username.isNotBlank() && !adding,
                    ) { Text("Add") }
                }
                if (repo.isDemo) SmallHint("Demo tip: try adding @sam", Modifier.padding(top = 4.dp))
            }
            item { SectionHeader("Your friends (${friends.size})") }
            if (friends.isEmpty()) {
                item { EmptyState("👋", "No friends yet", "Add people so you can send each other events and go together.") }
            }
            items(friends, key = { it.uid }) { friend ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(friend.name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(friend.name, style = MaterialTheme.typography.titleMedium)
                        SmallHint("@${friend.username} · ${friend.savedEventIds.size} saved")
                    }
                    IconButton(onClick = { runner.run(success = "Removed ${friend.name}") { repo.removeFriend(friend.uid) } }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove ${friend.name}")
                    }
                }
            }
        }
    }
}

// ---- Orgs ------------------------------------------------------------------------------------

@Composable
fun OrgsBrowseScreen(onBack: () -> Unit, onOrg: (String) -> Unit, onCreateOrg: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val orgs by repo.orgs.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    Scaffold(topBar = { BackTopBar("Orgs on The Scene", onBack) }) { padding ->
        val all = orgs
        if (all == null) {
            LoadingBox(Modifier.padding(padding)); return@Scaffold
        }
        val q = query.trim().lowercase()
        val shown = all.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.category.label.lowercase().contains(q) }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search orgs") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
            if (shown.isEmpty()) {
                item {
                    EmptyState("🔍", "No orgs found", "Is your org missing? Put it on The Scene.") {
                        Button(onClick = onCreateOrg) { Text("Create an org") }
                    }
                }
            }
            items(shown, key = { it.id }) { org ->
                OrgListItem(org, onClick = { onOrg(org.id) }) {
                    if (user.uid !in org.adminIds) {
                        FollowButton(org.id in user.followingOrgIds, onClick = { runner.run { repo.toggleFollow(org.id) } })
                    }
                }
            }
        }
    }
}

@Composable
fun OrgScreen(orgId: String, onBack: () -> Unit, onEvent: (String) -> Unit, onPost: () -> Unit) {
    val repo = LocalRepo.current
    val user = LocalUser.current
    val runner = rememberActionRunner()
    val orgs by repo.orgs.collectAsStateWithLifecycle()
    val events by repo.events.collectAsStateWithLifecycle()
    val friends by repo.friends.collectAsStateWithLifecycle()
    val org = orgs?.firstOrNull { it.id == orgId }

    Scaffold(topBar = { BackTopBar(org?.name.orEmpty(), onBack) }) { padding ->
        if (orgs == null) {
            LoadingBox(Modifier.padding(padding)); return@Scaffold
        }
        if (org == null) {
            EmptyState("🤷", "Org not found", "It may have been removed.", Modifier.padding(padding)); return@Scaffold
        }
        val isAdmin = user.uid in org.adminIds
        val orgEvents = events.orEmpty().filter { it.orgId == org.id }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(org.name, size = 72.dp, brush = org.category.brush())
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(org.name, style = MaterialTheme.typography.headlineSmall)
                            SmallHint("${org.category.emoji} ${org.category.label} · ${org.followerCount} followers")
                        }
                    }
                    if (org.description.isNotBlank()) Text(org.description, style = MaterialTheme.typography.bodyLarge)
                    if (isAdmin) {
                        Button(onClick = onPost, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Post an event")
                        }
                    } else {
                        FollowButton(
                            following = org.id in user.followingOrgIds,
                            onClick = { runner.run { repo.toggleFollow(org.id) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { SectionHeader("Upcoming") }
            if (orgEvents.isEmpty()) {
                item {
                    EmptyState(
                        "📅", "Nothing scheduled",
                        if (isAdmin) "Post your next event and it'll show up for every follower." else "Follow to see their next event first.",
                    )
                }
            }
            items(orgEvents, key = { it.id }) { event ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(selected: Category, onSelect: (Category) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Category.entries.forEach { c ->
            FilterChip(selected = c == selected, onClick = { onSelect(c) }, label = { Text("${c.emoji} ${c.label}") })
        }
    }
}

@Composable
fun CreateOrgScreen(onBack: () -> Unit, onCreated: (String) -> Unit) {
    val repo = LocalRepo.current
    val runner = rememberActionRunner()
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Category.SOCIAL) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(topBar = { BackTopBar("Create an org", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SmallHint("You'll be the org's admin and can post events right away.")
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(60) },
                label = { Text("Org name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description, onValueChange = { description = it.take(300) },
                label = { Text("What's your org about?") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
            )
            Text("Category", style = MaterialTheme.typography.titleMedium)
            CategoryPicker(category) { category = it }
            Button(
                onClick = {
                    busy = true
                    runner.run(onFinally = { busy = false }) {
                        val id = repo.createOrg(name, description, category)
                        onCreated(id)
                    }
                },
                enabled = name.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("Create org")
            }
        }
    }
}
