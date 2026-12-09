package com.thescene.app.model

// The data the Views display. SceneModel owns it and updates it with copy( ).
data class SceneUiState(
    // remote (Firebase)
    val events : List<Event> = listOf( ),
    val savedIds : Set<String> = setOf( ),
    val loading : Boolean = true,
    val online : Boolean = false,
    val errorMessage : String = "",

    // local (SharedPreferences)
    val username : String = "",
    val accentIndex : Int = 0,
    val dayRange : Int = 7,
    val followedOrgs : Set<String> = setOf( ),

    // screen state shared between Activities
    val tab : String = SceneUiState.TAB_ALL,
    val query : String = "",
    val category : String = "",
    val selectedEventId : String = "",

    // location picked with GPS on the Post screen (0.0 = not set)
    val draftLatitude : Double = 0.0,
    val draftLongitude : Double = 0.0
) {
    val selectedEvent : Event?
        get( ) = events.firstOrNull { it.id == selectedEventId }

    // Every org that has posted something, for the "Following" list
    val allOrgs : List<String>
        get( ) = events.map { it.orgName }.distinct( ).sorted( )

    // The feed shown on the main screen, after the tab, slider, category and search filters
    fun feed( now : Long ) : List<Event> {
        val lastTime : Long = now + dayRange * 24L * 60 * 60 * 1000
        val q : String = query.trim( ).lowercase( )
        return events.filter { e ->
            val inTab : Boolean = when( tab ) {
                TAB_FOLLOWING -> e.orgName in followedOrgs
                TAB_SAVED -> e.id in savedIds
                else -> true
            }
            val inRange : Boolean = e.endAt >= now && e.startAt <= lastTime
            val inCategory : Boolean = category == "" || e.category == category
            val matches : Boolean = q == "" || e.title.lowercase( ).contains( q ) ||
                e.orgName.lowercase( ).contains( q ) || e.location.lowercase( ).contains( q )
            inTab && inRange && inCategory && matches
        }.sortedBy { it.startAt }
    }

    companion object {
        const val TAB_ALL : String = "All"
        const val TAB_FOLLOWING : String = "Following"
        const val TAB_SAVED : String = "Saved"
    }
}
