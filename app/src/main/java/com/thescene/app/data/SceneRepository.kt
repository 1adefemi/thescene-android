package com.thescene.app.data

import kotlinx.coroutines.flow.StateFlow

/**
 * Everything the UI needs. Lists are live streams; `null` means "still loading".
 * Campus-scale data (hundreds of upcoming events) is small enough that screens
 * filter these lists client-side instead of issuing their own queries.
 */
interface SceneRepository {
    val isDemo: Boolean

    val session: StateFlow<Session>
    /** Upcoming and in-progress events, sorted by start time. */
    val events: StateFlow<List<Event>?>
    val orgs: StateFlow<List<Org>?>
    val friends: StateFlow<List<UserProfile>>
    val inbox: StateFlow<List<InboxItem>>

    suspend fun signIn(email: String, password: String)
    suspend fun signUp(name: String, username: String, email: String, password: String)
    suspend fun signOut()

    suspend fun toggleSave(eventId: String)
    suspend fun toggleFollow(orgId: String)

    suspend fun createOrg(name: String, description: String, category: Category): String
    suspend fun postEvent(draft: EventDraft): String
    suspend fun deleteEvent(eventId: String)

    suspend fun addFriend(username: String)
    suspend fun removeFriend(uid: String)
    suspend fun sendToFriends(event: Event, friendIds: List<String>, note: String)
    suspend fun markRead(itemId: String)
}
