package com.thescene.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdate
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.thescene.app.model.Event
import com.thescene.app.model.SceneModel
import com.thescene.app.model.SceneUiState
import com.thescene.app.view.dayText
import com.thescene.app.view.timeText

// View 5: Google Map of upcoming events (XML layout + SupportMapFragment, like the Google Maps app from class)
class MapActivity : AppCompatActivity( ), OnMapReadyCallback {
    private lateinit var model : SceneModel
    private lateinit var map : GoogleMap

    override fun onCreate( savedInstanceState : Bundle? ) {
        super.onCreate( savedInstanceState )
        setContentView( R.layout.activity_map )
        model = MainActivity.getModel( this )
        val fragment : SupportMapFragment =
            supportFragmentManager.findFragmentById( R.id.map ) as SupportMapFragment
        fragment.getMapAsync( this )
    }

    override fun onMapReady( googleMap : GoogleMap ) {
        map = googleMap
        val uiState : SceneUiState = model.uiState.value
        val now : Long = System.currentTimeMillis( )
        val focus : Boolean = intent.getBooleanExtra( EXTRA_FOCUS_SELECTED, false )

        // One marker per upcoming event that has a location; the tag remembers the event id
        for( event in uiState.events ) {
            if( event.hasLocation( ) && event.endAt >= now ) {
                val options : MarkerOptions = MarkerOptions( )
                    .position( LatLng( event.latitude, event.longitude ) )
                    .title( event.title )
                    .snippet( dayText( event.startAt ) + " " + timeText( event.startAt ) + " · " + event.location )
                    .icon( BitmapDescriptorFactory.defaultMarker( hueFor( event, uiState ) ) )
                val marker : Marker? = map.addMarker( options )
                marker?.tag = event.id
            }
        }
        map.setOnInfoWindowClickListener( InfoWindowHandler( ) )

        if( ContextCompat.checkSelfPermission( this, Manifest.permission.ACCESS_FINE_LOCATION )
                == PackageManager.PERMISSION_GRANTED ) {
            map.isMyLocationEnabled = true
        }

        val selected : Event? = uiState.selectedEvent
        val camera : CameraUpdate
        if( focus && selected != null && selected.hasLocation( ) ) {
            camera = CameraUpdateFactory.newLatLngZoom( LatLng( selected.latitude, selected.longitude ), 17f )
        } else {
            camera = CameraUpdateFactory.newLatLngZoom( CAMPUS, 15f )
        }
        map.moveCamera( camera )
    }

    // Saved events are red, events from followed orgs are orange, everything else is azure
    private fun hueFor( event : Event, uiState : SceneUiState ) : Float {
        return if( event.id in uiState.savedIds ) BitmapDescriptorFactory.HUE_RED
        else if( event.orgName in uiState.followedOrgs ) BitmapDescriptorFactory.HUE_ORANGE
        else BitmapDescriptorFactory.HUE_AZURE
    }

    // Tapping a marker's info window opens that event
    inner class InfoWindowHandler : GoogleMap.OnInfoWindowClickListener {
        override fun onInfoWindowClick( marker : Marker ) {
            val id : String = marker.tag as? String ?: return
            model.selectEvent( id )
            if( intent.getBooleanExtra( EXTRA_FOCUS_SELECTED, false ) ) {
                finish( ) // we came from that event's screen
            } else {
                startActivity( Intent( this@MapActivity, EventActivity::class.java ) )
            }
        }
    }

    fun goBack( v : View ) {
        this.finish( )
    }

    companion object {
        const val EXTRA_FOCUS_SELECTED : String = "focusSelected"
        val CAMPUS : LatLng = LatLng( 38.9869, -76.9426 ) // UMD, College Park
    }
}
