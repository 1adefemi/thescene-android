package com.thescene.app

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationListener
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.thescene.app.model.Event
import com.thescene.app.model.SceneModel
import com.thescene.app.view.PostView
import com.thescene.app.view.SceneTheme

// Controller for View 3 (post an event). Uses the phone's GPS to pin the event on the map.
class PostActivity : ComponentActivity( ) {
    private lateinit var model : SceneModel
    private lateinit var flpc : FusedLocationProviderClient
    private lateinit var permissionLauncher : ActivityResultLauncher<String>
    private var locationHandler : LocationHandler = LocationHandler( )

    override fun onCreate( savedInstanceState : Bundle? ) {
        super.onCreate( savedInstanceState )
        enableEdgeToEdge( )
        model = MainActivity.getModel( this )
        model.clearDraftLocation( )
        flpc = LocationServices.getFusedLocationProviderClient( this )
        permissionLauncher = registerForActivityResult( ActivityResultContracts.RequestPermission( ), PermissionResult( ) )

        setContent {
            val uiState by model.uiState.collectAsState( )
            SceneTheme( uiState.accentIndex ) {
                Surface {
                    PostView( model,
                        onBack = { goBack( ) },
                        onUseLocation = { useCurrentLocation( ) },
                        onPost = { event -> post( event ) } )
                }
            }
        }
    }

    fun post( event : Event ) {
        model.postEvent( event )
        model.clearDraftLocation( )
        Toast.makeText( this, "Posted! It's on The Scene.", Toast.LENGTH_SHORT ).show( )
        goBack( )
    }

    // ---------- GPS ----------

    fun useCurrentLocation( ) {
        if( ContextCompat.checkSelfPermission( this, Manifest.permission.ACCESS_FINE_LOCATION )
                == PackageManager.PERMISSION_GRANTED ) {
            startLocationUpdates( )
        } else {
            permissionLauncher.launch( Manifest.permission.ACCESS_FINE_LOCATION )
        }
    }

    inner class PermissionResult : ActivityResultCallback<Boolean> {
        override fun onActivityResult( granted : Boolean ) {
            if( granted ) startLocationUpdates( )
            else Toast.makeText( this@PostActivity, "Location permission is needed to pin the event", Toast.LENGTH_LONG ).show( )
        }
    }

    private fun startLocationUpdates( ) {
        try {
            val request : LocationRequest = LocationRequest.Builder( Priority.PRIORITY_HIGH_ACCURACY, 1000L ).build( )
            flpc.requestLocationUpdates( request, locationHandler, mainLooper )
            Toast.makeText( this, "Finding your location…", Toast.LENGTH_SHORT ).show( )
        } catch( e : SecurityException ) {
            Toast.makeText( this, "Location permission is needed", Toast.LENGTH_SHORT ).show( )
        }
    }

    // We only need one good fix, so we stop listening after the first one
    inner class LocationHandler : LocationListener {
        override fun onLocationChanged( location : Location ) {
            model.setDraftLocation( location.latitude, location.longitude )
            flpc.removeLocationUpdates( this )
            Toast.makeText( this@PostActivity, "Event pinned to your location", Toast.LENGTH_SHORT ).show( )
        }
    }

    override fun onDestroy( ) {
        flpc.removeLocationUpdates( locationHandler )
        super.onDestroy( )
    }

    fun goBack( ) {
        this.finish( )
        overridePendingTransition( R.anim.fade_in, R.anim.slide_out_right )
    }
}
