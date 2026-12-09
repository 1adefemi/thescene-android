package com.thescene.app.model

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// The Model. All data the Views show is read from uiState, and every change goes through a method here.
//   Remote, persistent (Firebase Realtime Database):  events/<id>  and  users/<username>/saved/<eventId>
//   Local, persistent (SharedPreferences):           username, accent color, day range, followed orgs
class SceneModel : ViewModel {
    private var pref : SharedPreferences
    private var remote : Boolean
    private var eventsRef : DatabaseReference? = null
    private var savedRef : DatabaseReference? = null
    private var savedListener : SavedListener = SavedListener( )

    private val _uiState : MutableStateFlow<SceneUiState> = MutableStateFlow( SceneUiState( ) )
    val uiState : StateFlow<SceneUiState> = _uiState.asStateFlow( )

    constructor( context : Context ) : super( ) {
        pref = context.getSharedPreferences( context.packageName + "_preferences", Context.MODE_PRIVATE )
        _uiState.update { state -> state.copy(
            username = pref.getString( PREFERENCE_USERNAME, "" ) ?: "",
            accentIndex = pref.getInt( PREFERENCE_ACCENT, 0 ),
            dayRange = pref.getInt( PREFERENCE_DAY_RANGE, 7 ),
            followedOrgs = pref.getStringSet( PREFERENCE_FOLLOWED, setOf( ) )?.toSet( ) ?: setOf( )
        ) }

        // Firebase only starts if google-services.json was in the app folder at build time
        remote = FirebaseApp.getApps( context ).isNotEmpty( )
        if( remote ) {
            val firebase : FirebaseDatabase = FirebaseDatabase.getInstance( )
            eventsRef = firebase.getReference( "events" )
            eventsRef?.addValueEventListener( EventsListener( ) )
            listenToSaved( )
        } else {
            Log.w( "SceneModel", "No google-services.json: using sample data only" )
            _uiState.update { it.copy( events = SampleData( ).getList( ), loading = false ) }
        }
    }

    // ---------- Remote data (Firebase) ----------

    inner class EventsListener : ValueEventListener {
        override fun onDataChange( snapshot : DataSnapshot ) {
            val list : ArrayList<Event> = ArrayList<Event>( )
            for( child in snapshot.children ) {
                val event : Event? = child.getValue( Event::class.java )
                if( event != null ) {
                    event.id = child.key ?: ""
                    list.add( event )
                }
            }
            _uiState.update { it.copy( events = list, loading = false, online = true, errorMessage = "" ) }
        }

        override fun onCancelled( error : DatabaseError ) {
            Log.w( "SceneModel", "events error: " + error.message )
            _uiState.update { it.copy( loading = false, online = false, errorMessage = error.message ) }
        }
    }

    inner class SavedListener : ValueEventListener {
        override fun onDataChange( snapshot : DataSnapshot ) {
            val ids : HashSet<String> = HashSet<String>( )
            for( child in snapshot.children ) {
                val key : String? = child.key
                if( key != null ) ids.add( key )
            }
            _uiState.update { it.copy( savedIds = ids ) }
        }

        override fun onCancelled( error : DatabaseError ) {
            Log.w( "SceneModel", "saved error: " + error.message )
        }
    }

    // Saved events belong to the username, so we listen again whenever the username changes
    private fun listenToSaved( ) {
        savedRef?.removeEventListener( savedListener )
        savedRef = null
        val name : String = _uiState.value.username
        if( remote && name != "" ) {
            savedRef = FirebaseDatabase.getInstance( ).getReference( "users" ).child( name ).child( "saved" )
            savedRef?.addValueEventListener( savedListener )
        } else {
            _uiState.update { it.copy( savedIds = setOf( ) ) }
        }
    }

    fun toggleSave( eventId : String ) {
        val saved : Boolean = eventId in _uiState.value.savedIds
        if( remote ) {
            val ref : DatabaseReference = savedRef ?: return
            if( saved ) ref.child( eventId ).removeValue( ) else ref.child( eventId ).setValue( true )
            eventsRef?.child( eventId )?.child( "savedCount" )?.setValue( ServerValue.increment( if( saved ) -1L else 1L ) )
        } else {
            val ids : Set<String> = if( saved ) _uiState.value.savedIds - eventId else _uiState.value.savedIds + eventId
            val events : List<Event> = _uiState.value.events.map { e ->
                if( e.id == eventId ) e.copy( savedCount = maxOf( 0, e.savedCount + if( saved ) -1 else 1 ) ) else e
            }
            _uiState.update { it.copy( savedIds = ids, events = events ) }
        }
    }

    // Returns the new event's id
    fun postEvent( event : Event ) : String {
        val posted : Event = event.copy( postedBy = _uiState.value.username, savedCount = 0 )
        val ref : DatabaseReference? = eventsRef
        if( remote && ref != null ) {
            val newRef : DatabaseReference = ref.push( )
            newRef.setValue( posted.toMap( ) )
            return newRef.key ?: ""
        } else {
            val id : String = "local" + System.currentTimeMillis( )
            _uiState.update { it.copy( events = it.events + posted.copy( id = id ) ) }
            return id
        }
    }

    fun deleteEvent( eventId : String ) {
        if( remote ) {
            eventsRef?.child( eventId )?.removeValue( )
        } else {
            _uiState.update { state -> state.copy( events = state.events.filter { it.id != eventId } ) }
        }
    }

    fun canDelete( event : Event ) : Boolean {
        return event.postedBy != "" && event.postedBy == _uiState.value.username
    }

    // Uploads the sample events (handy right before a demo)
    fun addSampleEvents( ) {
        val ref : DatabaseReference = eventsRef ?: return
        for( event in SampleData( ).getList( ) ) {
            ref.child( event.id ).setValue( event.toMap( ) )
        }
    }

    fun isRemote( ) : Boolean {
        return remote
    }

    // ---------- Local data (SharedPreferences) ----------

    fun setUsername( name : String ) {
        // Firebase keys cannot contain . # $ [ ] so keep letters, digits and _
        val clean : String = name.trim( ).lowercase( ).filter { it.isLetterOrDigit( ) || it == '_' }
        if( clean == "" ) return
        pref.edit( ).putString( PREFERENCE_USERNAME, clean ).apply( )
        _uiState.update { it.copy( username = clean ) }
        listenToSaved( )
    }

    fun setAccent( index : Int ) {
        pref.edit( ).putInt( PREFERENCE_ACCENT, index ).apply( )
        _uiState.update { it.copy( accentIndex = index ) }
    }

    fun setDayRange( days : Int ) {
        pref.edit( ).putInt( PREFERENCE_DAY_RANGE, days ).apply( )
        _uiState.update { it.copy( dayRange = days ) }
    }

    fun toggleFollow( orgName : String ) {
        val current : Set<String> = _uiState.value.followedOrgs
        val updated : Set<String> = if( orgName in current ) current - orgName else current + orgName
        pref.edit( ).putStringSet( PREFERENCE_FOLLOWED, HashSet<String>( updated ) ).apply( )
        _uiState.update { it.copy( followedOrgs = updated ) }
    }

    // ---------- Screen state shared by the Views ----------

    fun selectEvent( eventId : String ) {
        _uiState.update { it.copy( selectedEventId = eventId ) }
    }

    fun setTab( tab : String ) {
        _uiState.update { it.copy( tab = tab ) }
    }

    fun setQuery( query : String ) {
        _uiState.update { it.copy( query = query ) }
    }

    fun setCategory( category : String ) {
        // tapping the selected category again clears it
        _uiState.update { it.copy( category = if( it.category == category ) "" else category ) }
    }

    // GPS result from PostActivity, read by PostView
    fun setDraftLocation( latitude : Double, longitude : Double ) {
        _uiState.update { it.copy( draftLatitude = latitude, draftLongitude = longitude ) }
    }

    fun clearDraftLocation( ) {
        setDraftLocation( 0.0, 0.0 )
    }

    companion object {
        const val PREFERENCE_USERNAME : String = "username"
        const val PREFERENCE_ACCENT : String = "accent"
        const val PREFERENCE_DAY_RANGE : String = "dayRange"
        const val PREFERENCE_FOLLOWED : String = "followedOrgs"
    }
}
