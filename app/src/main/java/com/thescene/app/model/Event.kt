package com.thescene.app.model

// One event posted by a student org. Stored remotely in Firebase under events/<id>.
// Every property is a var with a default value so Firebase can rebuild it with getValue( Event::class.java ).
data class Event(
    var id : String = "",
    var title : String = "",
    var orgName : String = "",
    var description : String = "",
    var category : String = "Social",
    var location : String = "",
    var latitude : Double = 0.0,
    var longitude : Double = 0.0,
    var startAt : Long = 0L,
    var endAt : Long = 0L,
    var freeFood : Boolean = false,
    var postedBy : String = "",
    var savedCount : Int = 0
) {
    fun hasLocation( ) : Boolean {
        return latitude != 0.0 || longitude != 0.0
    }

    fun isLive( now : Long ) : Boolean {
        return now in startAt..endAt
    }

    // The values written to Firebase (id is the key, so it is not stored twice)
    fun toMap( ) : Map<String, Any> {
        return mapOf(
            "title" to title,
            "orgName" to orgName,
            "description" to description,
            "category" to category,
            "location" to location,
            "latitude" to latitude,
            "longitude" to longitude,
            "startAt" to startAt,
            "endAt" to endAt,
            "freeFood" to freeFood,
            "postedBy" to postedBy,
            "savedCount" to savedCount
        )
    }

    companion object {
        val CATEGORIES : List<String> = listOf( "Concert", "Game", "Social", "Free Food", "Culture", "Arts", "Academic", "Career", "Wellness" )

        fun emojiFor( category : String ) : String {
            return when( category ) {
                "Concert" -> "🎤"
                "Game" -> "🏟️"
                "Social" -> "🎉"
                "Free Food" -> "🍕"
                "Culture" -> "🌍"
                "Arts" -> "🎨"
                "Academic" -> "📚"
                "Career" -> "💼"
                "Wellness" -> "🧘"
                else -> "✨"
            }
        }
    }
}
