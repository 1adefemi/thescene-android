package com.thescene.app.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.thescene.app.model.SceneModel

// View 4: preferences saved on the phone (SharedPreferences) and a demo helper for Firebase.
@Composable
fun SettingsView( model : SceneModel, onBack : ( ) -> Unit, onSamplesAdded : ( ) -> Unit ) {
    val uiState by model.uiState.collectAsState( )
    var name by remember { mutableStateOf( uiState.username ) }

    Column( modifier = Modifier.fillMaxSize( ).safeDrawingPadding( ) ) {
        Row( verticalAlignment = Alignment.CenterVertically ) {
            IconButton( onClick = onBack ) { Icon( Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back" ) }
            Text( text = "Settings", style = MaterialTheme.typography.titleLarge )
        }
        Column( modifier = Modifier.verticalScroll( rememberScrollState( ) ).padding( 16.dp ),
            verticalArrangement = Arrangement.spacedBy( 14.dp ) ) {

            Text( text = "Username", style = MaterialTheme.typography.titleMedium )
            Row( verticalAlignment = Alignment.CenterVertically ) {
                OutlinedTextField( value = name, onValueChange = { name = it }, singleLine = true,
                    prefix = { Text( text = "@" ) }, modifier = Modifier.weight( 1f ) )
                Button( onClick = { model.setUsername( name ) }, enabled = name.trim( ) != "" && name != uiState.username,
                    modifier = Modifier.padding( start = 8.dp ) ) { Text( text = "Save" ) }
            }
            Text( text = "Your saved events are stored online under this name.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant )

            Text( text = "Accent color", style = MaterialTheme.typography.titleMedium )
            Row( horizontalArrangement = Arrangement.spacedBy( 14.dp ) ) {
                for( i in ACCENT_COLORS.indices ) {
                    Column( horizontalAlignment = Alignment.CenterHorizontally ) {
                        Box( contentAlignment = Alignment.Center,
                            modifier = Modifier.size( 48.dp ).clip( CircleShape ).background( ACCENT_COLORS[ i ] )
                                .border( if( uiState.accentIndex == i ) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape )
                                .clickable { model.setAccent( i ) } ) {
                            if( uiState.accentIndex == i ) Icon( Icons.Filled.Check, contentDescription = null, tint = Color.White )
                        }
                        Text( text = ACCENT_NAMES[ i ], style = MaterialTheme.typography.labelSmall )
                    }
                }
            }

            Surface( shape = RoundedCornerShape( 16.dp ), color = MaterialTheme.colorScheme.surfaceVariant ) {
                Column( modifier = Modifier.fillMaxWidth( ).padding( 16.dp ) ) {
                    Text( text = "Your Scene", style = MaterialTheme.typography.titleMedium )
                    Text( text = "Following " + uiState.followedOrgs.size + " orgs · " + uiState.savedIds.size + " saved events" )
                    Text( text = "Feed shows the next " + uiState.dayRange + " days" )
                    Text( text = if( model.isRemote( ) ) ( if( uiState.online ) "Connected to Firebase" else "Connecting to Firebase…" )
                                 else "Offline sample data (no google-services.json)" )
                }
            }

            if( model.isRemote( ) ) {
                Spacer( modifier = Modifier.height( 4.dp ) )
                OutlinedButton( onClick = { model.addSampleEvents( ); onSamplesAdded( ) }, modifier = Modifier.fillMaxWidth( ) ) {
                    Text( text = "Add sample campus events to the database" )
                }
            }
        }
    }
}
