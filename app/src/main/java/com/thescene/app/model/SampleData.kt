package com.thescene.app.model

import java.util.Calendar

// Sample events so the app is never empty during a demo.
// Settings has a button that uploads these to Firebase.
class SampleData {
    private var myList : ArrayList<Event> = ArrayList<Event>( )

    constructor( ) {
        // Events from real UMD orgs (dates are relative to today so they always show as upcoming)
        myList.add( make( "fallball", "Fall Ball", "African Student Association", "Culture", "Stamp Student Union, Grand Ballroom",
            38.9881, -76.9447, 2, 20, 4, false, 245, "ASA's Fall Ball. Dress up, bring your friends, and celebrate the end of the semester." ) )
        myList.add( make( "hotchoc", "Hot Chocolate Study Session", "CodeBlack UMD", "Academic", "McKeldin Library",
            38.9860, -76.9451, 1, 18, 3, true, 87, "Finals grind with CodeBlack. Free hot chocolate, good vibes, and people to study with." ) )
        myList.add( make( "familyfeud", "Family Feud GBM", "ColorStack", "Social", "Iribe Center",
            38.9893, -76.9364, 1, 19, 2, true, 112, "ColorStack general body meeting, Family Feud edition. Form a team and come compete." ) )
        myList.add( make( "coldfusion", "Cold Fusion", "BES", "Social", "Stamp Student Union",
            38.9881, -76.9447, 3, 19, 3, false, 168, "BES presents Cold Fusion. Come through and close out the semester with BES." ) )
        myList.add( make( "s1", "Hack Night + Free Pizza", "Coding Club", "Academic", "Iribe Center, Room 1116",
            38.9893, -76.9364, 0, -1, 3, true, 41, "Bring a laptop and an idea. Mentors on hand, pizza at 8." ) )
        myList.add( make( "s2", "Fall Headliner Concert", "Student Entertainment Board", "Concert", "Xfinity Center",
            38.9958, -76.9396, 2, 20, 3, false, 1380, "The biggest show of the semester. Doors at 7, bring your ID." ) )
        myList.add( make( "s3", "Afrobeats Night", "African Student Association", "Culture", "Stamp Student Union, Grand Ballroom",
            38.9881, -76.9447, 3, 21, 4, false, 512, "DJ, jollof, and the whole campus on the dance floor." ) )
        myList.add( make( "s4", "Resume Drop-In + Bagels", "Career Center", "Career", "Hornbake Library, 2nd floor",
            38.9882, -76.9418, 1, 10, 3, true, 64, "Ten-minute resume reviews with peer advisors. Bagels while they last." ) )
        myList.add( make( "s5", "Club Soccer Home Game", "Club Soccer", "Game", "Intramural Fields",
            38.9925, -76.9481, 1, 18, 2, false, 133, "Come loud. Free t-shirts for the first 100 fans." ) )
        myList.add( make( "s6", "Open Hip-Hop Class", "Dance Collective", "Arts", "Eppley Rec Center, Studio B",
            38.9937, -76.9452, 2, 19, 2, false, 58, "No experience needed. Wear sneakers." ) )
        myList.add( make( "s7", "Movie Night on the Mall", "Film Society", "Social", "McKeldin Mall",
            38.9860, -76.9426, 4, 19, 3, true, 210, "Blankets, a giant screen, and free popcorn." ) )
        myList.add( make( "s8", "Free Food Tuesday: Suya & Chill", "African Student Association", "Free Food", "Multicultural Center",
            38.9870, -76.9440, 6, 12, 2, true, 96, "Swing by between classes. First come, first served." ) )
        myList.add( make( "s9", "Sunrise Yoga", "Wellness Club", "Wellness", "McKeldin Mall",
            38.9862, -76.9430, 5, 7, 1, false, 27, "Mats provided. Coffee after." ) )
        myList.add( make( "s10", "Spring Internship Fair", "Career Center", "Career", "Xfinity Center",
            38.9958, -76.9396, 12, 11, 5, false, 890, "120+ employers. Business casual recommended." ) )
    }

    fun getList( ) : ArrayList<Event> {
        return myList
    }

    // dayOffset: days from today; hour < 0 means "started 30 minutes ago" (so one event is live)
    private fun make( id : String, title : String, org : String, category : String, location : String,
                      lat : Double, lng : Double, dayOffset : Int, hour : Int, hours : Int,
                      food : Boolean, saved : Int, description : String ) : Event {
        val start : Long
        if( hour < 0 ) {
            start = System.currentTimeMillis( ) - 30 * 60 * 1000
        } else {
            val cal : Calendar = Calendar.getInstance( )
            cal.add( Calendar.DAY_OF_YEAR, dayOffset )
            cal.set( Calendar.HOUR_OF_DAY, hour )
            cal.set( Calendar.MINUTE, 0 )
            cal.set( Calendar.SECOND, 0 )
            start = cal.timeInMillis
        }
        return Event( id, title, org, description, category, location, lat, lng,
            start, start + hours * 60L * 60 * 1000, food, "sample", saved )
    }
}
