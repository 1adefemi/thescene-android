package com.thescene.app.data

import android.net.Uri

enum class Category(val label: String, val emoji: String, val startColor: Long, val endColor: Long) {
    CONCERT("Concerts", "🎤", 0xFF7B2FF7, 0xFFF107A3),
    SPORTS("Games", "🏟️", 0xFF11998E, 0xFF38EF7D),
    SOCIAL("Socials", "🎉", 0xFFFF512F, 0xFFF09819),
    CULTURE("Culture", "🌍", 0xFFDA4453, 0xFF89216B),
    ARTS("Arts", "🎨", 0xFF4568DC, 0xFFB06AB3),
    ACADEMIC("Academic", "📚", 0xFF2193B0, 0xFF6DD5ED),
    CAREER("Career", "💼", 0xFF373B44, 0xFF4286F4),
    WELLNESS("Wellness", "🧘", 0xFF56AB2F, 0xFFA8E063),
    OTHER("Other", "✨", 0xFFE8364A, 0xFFFF9F1C);

    companion object {
        fun from(value: String?): Category = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

data class Event(
    val id: String,
    val orgId: String,
    val orgName: String,
    val title: String,
    val description: String,
    val category: Category,
    val location: String,
    val startAt: Long,
    val endAt: Long,
    val freeFood: Boolean,
    val imageUrl: String?,
    val createdBy: String,
    val savedCount: Int,
) {
    fun isLive(now: Long = System.currentTimeMillis()) = now in startAt..endAt
}

data class Org(
    val id: String,
    val name: String,
    val description: String,
    val category: Category,
    val adminIds: List<String>,
    val followerCount: Int,
)

data class UserProfile(
    val uid: String,
    val name: String,
    val username: String,
    val email: String,
    val followingOrgIds: Set<String> = emptySet(),
    val savedEventIds: Set<String> = emptySet(),
    val friendIds: Set<String> = emptySet(),
)

data class InboxItem(
    val id: String,
    val fromUid: String,
    val fromName: String,
    val eventId: String,
    val eventTitle: String,
    val note: String,
    val sentAt: Long,
    val read: Boolean,
)

data class EventDraft(
    val orgId: String,
    val title: String,
    val description: String,
    val category: Category,
    val location: String,
    val startAt: Long,
    val endAt: Long,
    val freeFood: Boolean,
    val imageUri: Uri?,
)

sealed interface Session {
    data object Loading : Session
    data object SignedOut : Session
    data class SignedIn(val user: UserProfile) : Session
}

/** Lowercases and validates a username, throwing a readable message when it's not allowed. */
fun normalizeUsername(raw: String): String {
    val name = raw.trim().removePrefix("@").lowercase()
    require(Regex("[a-z0-9_.]{3,20}").matches(name)) {
        "Usernames are 3–20 characters: letters, numbers, _ or ."
    }
    return name
}
