package com.thescene.app.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * In-memory backend used when no google-services.json is present, so the app is
 * fully clickable before Firebase is set up. Data resets when the app restarts.
 */
class DemoRepository : SceneRepository {
    override val isDemo = true

    private val me = "demo-you"
    private val otherUsers = MutableStateFlow(seedPeople().associateBy { it.uid })

    private val _session = MutableStateFlow<Session>(Session.SignedOut)
    private val _events = MutableStateFlow<List<Event>?>(seedEvents())
    private val _orgs = MutableStateFlow<List<Org>?>(seedOrgs())
    private val _friends = MutableStateFlow<List<UserProfile>>(emptyList())
    private val _inbox = MutableStateFlow<List<InboxItem>>(emptyList())

    override val session: StateFlow<Session> = _session.asStateFlow()
    override val events: StateFlow<List<Event>?> = _events.asStateFlow()
    override val orgs: StateFlow<List<Org>?> = _orgs.asStateFlow()
    override val friends: StateFlow<List<UserProfile>> = _friends.asStateFlow()
    override val inbox: StateFlow<List<InboxItem>> = _inbox.asStateFlow()

    private fun current(): UserProfile =
        (_session.value as? Session.SignedIn)?.user ?: throw IllegalStateException("Sign in first")

    private fun updateMe(change: (UserProfile) -> UserProfile) {
        val user = change(current())
        _session.value = Session.SignedIn(user)
        _friends.value = otherUsers.value.values.filter { it.uid in user.friendIds }.sortedBy { it.name }
    }

    private fun startSession(user: UserProfile) {
        _session.value = Session.SignedIn(user)
        updateMe { it }
        _inbox.value = listOf(
            InboxItem(
                id = "i1", fromUid = "u-maya", fromName = "Maya", eventId = "e3",
                eventTitle = "Afrobeats Night", note = "we HAVE to go to this 🔥",
                sentAt = System.currentTimeMillis() - 45 * 60_000, read = false,
            )
        )
    }

    private fun demoUser(name: String, username: String, email: String) = UserProfile(
        uid = me, name = name, username = username, email = email,
        followingOrgIds = setOf("o1", "o4", "o3"),
        savedEventIds = setOf("e2"),
        friendIds = setOf("u-maya", "u-jordan", "u-priya"),
    )

    override suspend fun signIn(email: String, password: String) {
        require(email.isNotBlank() && password.isNotBlank()) { "Enter an email and password" }
        delay(400)
        val handle = email.substringBefore("@").lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "you" }
        startSession(demoUser(handle.replaceFirstChar { it.uppercase() }, handle, email.trim()))
    }

    override suspend fun signUp(name: String, username: String, email: String, password: String) {
        val handle = normalizeUsername(username)
        require(name.isNotBlank()) { "Enter your name" }
        delay(400)
        startSession(demoUser(name.trim(), handle, email.trim()))
    }

    override suspend fun signOut() {
        _session.value = Session.SignedOut
    }

    override suspend fun toggleSave(eventId: String) {
        val saved = eventId in current().savedEventIds
        updateMe { it.copy(savedEventIds = if (saved) it.savedEventIds - eventId else it.savedEventIds + eventId) }
        _events.update { list ->
            list?.map { if (it.id == eventId) it.copy(savedCount = (it.savedCount + if (saved) -1 else 1).coerceAtLeast(0)) else it }
        }
    }

    override suspend fun toggleFollow(orgId: String) {
        val following = orgId in current().followingOrgIds
        updateMe { it.copy(followingOrgIds = if (following) it.followingOrgIds - orgId else it.followingOrgIds + orgId) }
        _orgs.update { list ->
            list?.map { if (it.id == orgId) it.copy(followerCount = (it.followerCount + if (following) -1 else 1).coerceAtLeast(0)) else it }
        }
    }

    override suspend fun createOrg(name: String, description: String, category: Category): String {
        require(name.isNotBlank()) { "Give your org a name" }
        val org = Org(UUID.randomUUID().toString(), name.trim(), description.trim(), category, listOf(current().uid), 0)
        _orgs.update { (it.orEmpty() + org).sortedBy { o -> o.name.lowercase() } }
        return org.id
    }

    override suspend fun postEvent(draft: EventDraft): String {
        val org = _orgs.value?.firstOrNull { it.id == draft.orgId } ?: throw IllegalStateException("Pick an org")
        val event = Event(
            id = UUID.randomUUID().toString(), orgId = org.id, orgName = org.name,
            title = draft.title.trim(), description = draft.description.trim(), category = draft.category,
            location = draft.location.trim(), startAt = draft.startAt, endAt = draft.endAt,
            freeFood = draft.freeFood, imageUrl = draft.imageUri?.toString(),
            createdBy = current().uid, savedCount = 0,
        )
        delay(300)
        _events.update { (it.orEmpty() + event).sortedBy { e -> e.startAt } }
        return event.id
    }

    override suspend fun deleteEvent(eventId: String) {
        _events.update { list -> list?.filterNot { it.id == eventId } }
    }

    override suspend fun addFriend(username: String) {
        val handle = normalizeUsername(username)
        val person = otherUsers.value.values.firstOrNull { it.username == handle }
            ?: throw IllegalArgumentException("No one goes by @$handle (in demo mode, try @sam)")
        updateMe { it.copy(friendIds = it.friendIds + person.uid) }
    }

    override suspend fun removeFriend(uid: String) {
        updateMe { it.copy(friendIds = it.friendIds - uid) }
    }

    override suspend fun sendToFriends(event: Event, friendIds: List<String>, note: String) {
        require(friendIds.isNotEmpty()) { "Pick at least one friend" }
        delay(300) // Demo friends don't have real inboxes.
    }

    override suspend fun markRead(itemId: String) {
        _inbox.update { list -> list.map { if (it.id == itemId) it.copy(read = true) else it } }
    }

    // ---- Seed data -------------------------------------------------------------------------

    private fun seedPeople() = listOf(
        UserProfile("u-maya", "Maya", "maya", "", savedEventIds = setOf("e3", "e1", "e6")),
        UserProfile("u-jordan", "Jordan", "jordan", "", savedEventIds = setOf("e2", "e3", "e9")),
        UserProfile("u-priya", "Priya", "priya", "", savedEventIds = setOf("e5", "e2")),
        UserProfile("u-sam", "Sam", "sam", "", savedEventIds = setOf("e7")),
    )

    private fun seedOrgs() = listOf(
        Org("o1", "Student Entertainment Board", "Concerts, comedy and the biggest nights on campus.", Category.CONCERT, listOf("board"), 2140),
        Org("o2", "Club Soccer", "Competitive and pickup soccer. All levels welcome.", Category.SPORTS, listOf("soccer"), 412),
        Org("o3", "Coding Club", "Hack nights, workshops and free pizza. You run this one in demo mode.", Category.ACADEMIC, listOf(me), 388),
        Org("o4", "African Students Association", "Culture, community and the best parties of the semester.", Category.CULTURE, listOf("asa"), 960),
        Org("o5", "Dance Collective", "Open classes and showcases for every style.", Category.ARTS, listOf("dance"), 530),
        Org("o6", "Career Center", "Resume reviews, recruiter visits and career fairs.", Category.CAREER, listOf("career"), 1210),
        Org("o7", "Outdoors Club", "Hikes, climbing trips and sunrise runs.", Category.WELLNESS, listOf("outdoors"), 301),
        Org("o8", "Film Society", "Screenings, director Q&As and a lot of popcorn.", Category.ARTS, listOf("film"), 275),
    ).sortedBy { it.name.lowercase() }

    private fun seedEvents(): List<Event> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun at(day: Long, hour: Int, minute: Int = 0): Long =
            today.plusDays(day).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

        val now = System.currentTimeMillis()
        val liveStart = now - 30 * 60_000
        fun e(
            id: String, org: String, orgName: String, title: String, cat: Category, loc: String,
            start: Long, end: Long, food: Boolean, saved: Int, desc: String,
        ) = Event(id, org, orgName, title, desc, cat, loc, start, end, food, null, "seed", saved)

        return listOf(
            e("e1", "o3", "Coding Club", "Hack Night + Free Pizza", Category.ACADEMIC, "Engineering Building, Room 1202",
                liveStart, liveStart + 3 * 3_600_000, true, 41,
                "Bring a laptop and an idea (or don't). Mentors on hand, pizza at 8."),
            e("e2", "o1", "Student Entertainment Board", "Fall Headliner Concert", Category.CONCERT, "Campus Arena",
                at(2, 20), at(2, 23), false, 1380,
                "The biggest show of the semester. Doors at 7. Bring your student ID."),
            e("e3", "o4", "African Students Association", "Afrobeats Night", Category.CULTURE, "Student Union, Grand Ballroom",
                at(3, 21), at(4, 1), false, 512,
                "DJ, jollof, and the whole campus on the dance floor. Dress to impress."),
            e("e4", "o6", "Career Center", "Resume Drop-In + Free Bagels", Category.CAREER, "Career Center, 2nd floor",
                now + 60 * 60_000, now + 3 * 60 * 60_000, true, 64,
                "Ten-minute resume reviews with peer advisors. Bagels while they last."),
            e("e5", "o2", "Club Soccer", "Home Game vs. State", Category.SPORTS, "Intramural Fields",
                at(1, 18), at(1, 20), false, 133,
                "Come loud. Free t-shirts for the first 100 fans."),
            e("e6", "o5", "Dance Collective", "Open Hip-Hop Class", Category.ARTS, "Rec Center, Studio B",
                at(1, 19, 30), at(1, 21), false, 58,
                "No experience needed. Wear sneakers."),
            e("e7", "o7", "Outdoors Club", "Sunrise Hike", Category.WELLNESS, "Meet at the Bus Loop",
                at(4, 6), at(4, 10), true, 27,
                "Van leaves at 6 sharp. Breakfast burritos at the summit."),
            e("e8", "o8", "Film Society", "Movie Night on the Lawn", Category.ARTS, "Main Lawn",
                at(5, 19), at(5, 22), true, 210,
                "Blankets, a giant screen, and free popcorn."),
            e("e9", "o1", "Student Entertainment Board", "Comedy Night", Category.SOCIAL, "Student Union, Theater",
                at(6, 20), at(6, 22), false, 305,
                "Three touring comics and a student opener."),
            e("e10", "o4", "African Students Association", "Free Food Tuesday: Suya & Chill", Category.SOCIAL, "Multicultural Center",
                at(8, 12), at(8, 14), true, 96,
                "Swing by between classes. Food is first come, first served."),
            e("e11", "o3", "Coding Club", "Intro to Android Workshop", Category.ACADEMIC, "Library, Lab 3",
                at(9, 18), at(9, 20), true, 72,
                "Build your first app in two hours. Snacks provided."),
            e("e12", "o6", "Career Center", "Spring Internship Fair", Category.CAREER, "Campus Arena",
                at(12, 11), at(12, 16), false, 890,
                "120+ employers. Business casual recommended."),
        ).sortedBy { it.startAt }
    }
}
