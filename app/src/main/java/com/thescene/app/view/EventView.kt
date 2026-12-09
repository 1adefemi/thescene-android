package com.thescene.app.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.thescene.app.model.Event
import com.thescene.app.model.SceneModel

// View 2: one event. It shows the event the user picked in View 1 (shared through the Model's selectedEventId).
@Composable
fun EventView( model : SceneModel, onBack : ( ) -> Unit, onEmail : ( Event ) -> Unit,
               onMap : ( ) -> Unit, onDelete : ( Event ) -> Unit ) {
    val uiState by model.uiState.collectAsState( )
    val event : Event? = uiState.selectedEvent
    val now : Long = System.currentTimeMillis( )

    Column( modifier = Modifier.fillMaxSize( ).safeDrawingPadding( ) ) {
        Row( verticalAlignment = Alignment.CenterVertically ) {
            IconButton( onClick = onBack ) { Icon( Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back" ) }
            Spacer( modifier = Modifier.weight( 1f ) )
            if( event != null && model.canDelete( event ) ) {
                IconButton( onClick = { onDelete( event ) } ) { Icon( Icons.Filled.Delete, contentDescription = "Delete" ) }
            }
        }

        if( event == null ) {
            Column( modifier = Modifier.fillMaxSize( ).padding( 32.dp ), horizontalAlignment = Alignment.CenterHorizontally ) {
                Text( text = "This event isn't on The Scene anymore.", style = MaterialTheme.typography.titleMedium )
                OutlinedButton( onClick = onBack, modifier = Modifier.padding( top = 12.dp ) ) { Text( text = "Go back" ) }
            }
            return@Column
        }

        val saved : Boolean = event.id in uiState.savedIds
        val following : Boolean = event.orgName in uiState.followedOrgs

        Column( modifier = Modifier.weight( 1f ).verticalScroll( rememberScrollState( ) ).padding( horizontal = 16.dp ),
            verticalArrangement = Arrangement.spacedBy( 14.dp ) ) {
            EventBanner( event, Modifier.fillMaxWidth( ).height( 200.dp ).clip( RoundedCornerShape( 24.dp ) ), 72 )

            Row( horizontalArrangement = Arrangement.spacedBy( 6.dp ) ) {
                if( event.isLive( now ) ) Pill( "● HAPPENING NOW", MaterialTheme.colorScheme.primary )
                Pill( Event.emojiFor( event.category ) + " " + event.category, MaterialTheme.colorScheme.secondary )
                if( event.freeFood ) Pill( "🍕 Free food", MaterialTheme.colorScheme.secondary )
            }

            Text( text = event.title, style = MaterialTheme.typography.headlineMedium )

            // The org, with a follow button (followed orgs are saved locally)
            Row( verticalAlignment = Alignment.CenterVertically ) {
                Avatar( event.orgName )
                Spacer( modifier = Modifier.width( 12.dp ) )
                Text( text = event.orgName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight( 1f ) )
                if( following ) {
                    OutlinedButton( onClick = { model.toggleFollow( event.orgName ) } ) { Text( text = "Following" ) }
                } else {
                    Button( onClick = { model.toggleFollow( event.orgName ) } ) { Text( text = "Follow" ) }
                }
            }

            Surface( shape = RoundedCornerShape( 16.dp ), color = MaterialTheme.colorScheme.surfaceVariant ) {
                Column( modifier = Modifier.fillMaxWidth( ).padding( 16.dp ) ) {
                    InfoLine( Icons.Filled.DateRange, dayText( event.startAt ) + ", " +
                            timeText( event.startAt ) + " – " + timeText( event.endAt ) )
                    InfoLine( Icons.Filled.Place, event.location )
                    if( event.hasLocation( ) ) {
                        OutlinedButton( onClick = onMap, modifier = Modifier.padding( top = 8.dp ) ) {
                            Icon( Icons.Filled.LocationOn, contentDescription = null )
                            Spacer( modifier = Modifier.width( 6.dp ) )
                            Text( text = "Show on map" )
                        }
                    }
                }
            }

            if( event.savedCount > 0 ) {
                Text( text = "♥ " + event.savedCount + ( if( event.savedCount == 1 ) " person has" else " people have" ) +
                        " saved this", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary )
            }

            if( event.description != "" ) {
                Text( text = "About", style = MaterialTheme.typography.titleMedium )
                Text( text = event.description, style = MaterialTheme.typography.bodyLarge )
            }
            if( event.postedBy != "" ) {
                Text( text = "Posted by @" + event.postedBy, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant )
            }
            Spacer( modifier = Modifier.height( 8.dp ) )
        }

        Row( horizontalArrangement = Arrangement.spacedBy( 12.dp ), modifier = Modifier.padding( 16.dp ) ) {
            FilledTonalButton( onClick = { model.toggleSave( event.id ) }, modifier = Modifier.weight( 1f ).height( 52.dp ) ) {
                Icon( if( saved ) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null )
                Spacer( modifier = Modifier.width( 6.dp ) )
                Text( text = if( saved ) "Saved" else "Save" )
            }
            Button( onClick = { onEmail( event ) }, modifier = Modifier.weight( 1.3f ).height( 52.dp ) ) {
                Icon( Icons.Filled.Email, contentDescription = null )
                Spacer( modifier = Modifier.width( 6.dp ) )
                Text( text = "Email friends" )
            }
        }
    }
}
