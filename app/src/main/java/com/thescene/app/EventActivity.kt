package com.thescene.app

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thescene.app.model.Event
import com.thescene.app.model.SceneModel
import com.thescene.app.view.EventView
import com.thescene.app.view.SceneTheme
import com.thescene.app.view.dayText
import com.thescene.app.view.timeText

// Controller for View 2 (one event). Uses the phone's email apps to send the event to friends.
class EventActivity : ComponentActivity( ) {
    private lateinit var model : SceneModel

    override fun onCreate( savedInstanceState : Bundle? ) {
        super.onCreate( savedInstanceState )
        enableEdgeToEdge( )
        model = MainActivity.getModel( this )

        setContent {
            val uiState by model.uiState.collectAsState( )
            SceneTheme( uiState.accentIndex ) {
                Surface {
                    EventView( model,
                        onBack = { goBack( ) },
                        onEmail = { event -> emailFriends( event ) },
                        onMap = { showOnMap( ) },
                        onDelete = { event -> confirmDelete( event ) } )
                }
            }
        }
    }

    // Email Intent (same as the Email app from class); createChooser lets the user pick Gmail, Outlook, ...
    fun emailFriends( event : Event ) {
        val body : String = "Want to go to this with me?\n\n" +
                event.title + " (" + event.orgName + ")\n" +
                dayText( event.startAt ) + ", " + timeText( event.startAt ) + " – " + timeText( event.endAt ) + "\n" +
                "Where: " + event.location + "\n" +
                ( if( event.freeFood ) "There's free food!\n" else "" ) +
                "\n" + event.description + "\n\nFound on The Scene"
        val emailIntent : Intent = Intent( Intent.ACTION_SEND )
        emailIntent.setType( "message/rfc822" )
        emailIntent.putExtra( Intent.EXTRA_SUBJECT, "Let's go: " + event.title )
        emailIntent.putExtra( Intent.EXTRA_TEXT, body )
        startActivity( Intent.createChooser( emailIntent, "Send to friends" ) )
    }

    fun showOnMap( ) {
        val myIntent : Intent = Intent( this, MapActivity::class.java )
        myIntent.putExtra( MapActivity.EXTRA_FOCUS_SELECTED, true )
        startActivity( myIntent )
    }

    fun confirmDelete( event : Event ) {
        val builder : AlertDialog.Builder = AlertDialog.Builder( this )
        builder.setTitle( "Delete this event?" )
        builder.setMessage( "It disappears for everyone who saved it." )
        builder.setPositiveButton( "DELETE", DeleteDialog( event ) )
        builder.setNegativeButton( "CANCEL", DeleteDialog( event ) )
        builder.create( ).show( )
    }

    inner class DeleteDialog( private val event : Event ) : DialogInterface.OnClickListener {
        override fun onClick( dialog : DialogInterface?, id : Int ) {
            if( id == DialogInterface.BUTTON_POSITIVE ) {
                model.deleteEvent( event.id )
                Toast.makeText( this@EventActivity, "Event deleted", Toast.LENGTH_SHORT ).show( )
                goBack( )
            }
        }
    }

    fun goBack( ) {
        this.finish( )
        overridePendingTransition( R.anim.fade_in, R.anim.slide_out_right )
    }
}
