package com.thescene.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thescene.app.model.SceneModel
import com.thescene.app.view.SceneTheme
import com.thescene.app.view.SettingsView

// Controller for View 4 (settings)
class SettingsActivity : ComponentActivity( ) {

    override fun onCreate( savedInstanceState : Bundle? ) {
        super.onCreate( savedInstanceState )
        enableEdgeToEdge( )
        val model : SceneModel = MainActivity.getModel( this )

        setContent {
            val uiState by model.uiState.collectAsState( )
            SceneTheme( uiState.accentIndex ) {
                Surface {
                    SettingsView( model,
                        onBack = { goBack( ) },
                        onSamplesAdded = {
                            Toast.makeText( this, "Sample events added", Toast.LENGTH_SHORT ).show( )
                        } )
                }
            }
        }
    }

    fun goBack( ) {
        this.finish( )
        overridePendingTransition( R.anim.fade_in, R.anim.slide_out_right )
    }
}
