package com.thescene.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.google.android.gms.ads.MobileAds
import com.thescene.app.model.SceneModel
import com.thescene.app.view.MainView
import com.thescene.app.view.SceneTheme

// Controller for View 1 (the feed). It owns the shared Model that every Activity uses.
class MainActivity : ComponentActivity( ) {

    override fun onCreate( savedInstanceState : Bundle? ) {
        super.onCreate( savedInstanceState )
        enableEdgeToEdge( )
        MobileAds.initialize( this )
        val model : SceneModel = getModel( this )

        setContent {
            val uiState by model.uiState.collectAsState( )
            SceneTheme( uiState.accentIndex ) {
                Surface {
                    MainView( model,
                        onOpenEvent = { id -> openEvent( id ) },
                        onPost = { goTo( PostActivity::class.java ) },
                        onMap = { goTo( MapActivity::class.java ) },
                        onSettings = { goTo( SettingsActivity::class.java ) } )
                }
            }
        }
    }

    // Data passed to View 2: the Model remembers which event was picked
    fun openEvent( eventId : String ) {
        getModel( this ).selectEvent( eventId )
        goTo( EventActivity::class.java )
    }

    fun goTo( activityClass : Class<*> ) {
        val myIntent : Intent = Intent( this, activityClass )
        this.startActivity( myIntent )
        overridePendingTransition( R.anim.slide_in_right, R.anim.fade_out )
    }

    companion object {
        // Shared by all Activities (same idea as MainActivity.mortgage in the Mortgage app)
        lateinit var model : SceneModel

        fun getModel( context : Context ) : SceneModel {
            if( !::model.isInitialized )
                model = SceneModel( context.applicationContext )
            return model
        }
    }
}
