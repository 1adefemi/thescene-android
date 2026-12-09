package com.thescene.app.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thescene.app.model.Event
import com.thescene.app.model.SceneModel
import com.thescene.app.model.SceneUiState
import kotlin.math.roundToInt

// View 1: the feed. Reads everything from the Model; user actions call Model methods or the Controller's callbacks.
@Composable
fun MainView( model : SceneModel, onOpenEvent : ( String ) -> Unit, onPost : ( ) -> Unit,
              onMap : ( ) -> Unit, onSettings : ( ) -> Unit ) {
    val uiState by model.uiState.collectAsState( )

    Column( modifier = Modifier.fillMaxSize( ).safeDrawingPadding( ) ) {
        if( uiState.username == "" ) {
            WelcomeView( onDone = { name -> model.setUsername( name ) },
                modifier = Modifier.weight( 1f ) )
        } else {
            FeedView( uiState, model, onOpenEvent, onPost, onMap, onSettings, Modifier.weight( 1f ) )
        }
        BannerAd( )
    }
}

@Composable
fun WelcomeView( onDone : ( String ) -> Unit, modifier : Modifier ) {
    var name by remember { mutableStateOf( "" ) }
    Column( modifier = modifier.fillMaxWidth( ).padding( 28.dp ),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally ) {
        Text( text = "🎟️", fontSize = 64.sp )
        Text( text = "The Scene", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary )
        Spacer( modifier = Modifier.height( 8.dp ) )
        Text( text = "Everything happening on campus, in one place. Never find out about it the day after.",
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge )
        Spacer( modifier = Modifier.height( 24.dp ) )
        OutlinedTextField( value = name, onValueChange = { name = it }, singleLine = true,
            label = { Text( text = "Pick a username" ) }, modifier = Modifier.fillMaxWidth( ) )
        Spacer( modifier = Modifier.height( 12.dp ) )
        Button( onClick = { onDone( name ) }, enabled = name.trim( ) != "",
            modifier = Modifier.fillMaxWidth( ).height( 52.dp ) ) {
            Text( text = "Let's go" )
        }
    }
}

@Composable
fun FeedView( uiState : SceneUiState, model : SceneModel, onOpenEvent : ( String ) -> Unit, onPost : ( ) -> Unit,
              onMap : ( ) -> Unit, onSettings : ( ) -> Unit, modifier : Modifier ) {
    val now : Long = System.currentTimeMillis( )
    val feed : List<Event> = uiState.feed( now )

    LazyColumn( modifier = modifier.fillMaxWidth( ),
        contentPadding = PaddingValues( start = 16.dp, end = 16.dp, bottom = 16.dp ),
        verticalArrangement = Arrangement.spacedBy( 12.dp ) ) {

        // Header
        item {
            Row( verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding( top = 8.dp ) ) {
                Column( modifier = Modifier.weight( 1f ) ) {
                    Text( text = "The Scene", style = MaterialTheme.typography.headlineMedium )
                    Text( text = "Hey @" + uiState.username + ", here's what's happening",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant )
                }
                IconButton( onClick = onMap ) { Icon( Icons.Filled.LocationOn, contentDescription = "Map" ) }
                IconButton( onClick = onSettings ) { Icon( Icons.Filled.Settings, contentDescription = "Settings" ) }
            }
        }

        item {
            Button( onClick = onPost, modifier = Modifier.fillMaxWidth( ) ) {
                Icon( Icons.Filled.Add, contentDescription = null )
                Spacer( modifier = Modifier.width( 6.dp ) )
                Text( text = "Post an event for your org" )
            }
        }

        // Search
        item {
            OutlinedTextField( value = uiState.query, onValueChange = { model.setQuery( it ) }, singleLine = true,
                placeholder = { Text( text = "Search events, orgs, places" ) },
                leadingIcon = { Icon( Icons.Filled.Search, contentDescription = null ) },
                shape = RoundedCornerShape( 28.dp ), modifier = Modifier.fillMaxWidth( ) )
        }

        // All / Following / Saved
        item {
            Row( horizontalArrangement = Arrangement.spacedBy( 8.dp ) ) {
                val tabs : List<String> = listOf( SceneUiState.TAB_ALL, SceneUiState.TAB_FOLLOWING, SceneUiState.TAB_SAVED )
                tabs.forEach { tab ->
                    FilterChip( selected = uiState.tab == tab, onClick = { model.setTab( tab ) },
                        label = { Text( text = tab ) } )
                }
            }
        }

        // New GUI component #1: Slider. Its listener filters the feed and saves the choice (SharedPreferences).
        item {
            Surface( shape = RoundedCornerShape( 16.dp ), color = MaterialTheme.colorScheme.surfaceVariant ) {
                Column( modifier = Modifier.padding( horizontal = 16.dp, vertical = 10.dp ) ) {
                    Text( text = "Showing the next " + uiState.dayRange + ( if( uiState.dayRange == 1 ) " day" else " days" ) +
                            " · " + feed.size + ( if( feed.size == 1 ) " event" else " events" ),
                        style = MaterialTheme.typography.titleMedium )
                    Slider( value = uiState.dayRange.toFloat( ),
                        onValueChange = { value -> model.setDayRange( value.roundToInt( ) ) },
                        valueRange = 1f..30f, steps = 28 )
                }
            }
        }

        // Category filter
        item {
            LazyRow( horizontalArrangement = Arrangement.spacedBy( 8.dp ) ) {
                items( Event.CATEGORIES.size ) { i ->
                    val c : String = Event.CATEGORIES[ i ]
                    FilterChip( selected = uiState.category == c, onClick = { model.setCategory( c ) },
                        label = { Text( text = Event.emojiFor( c ) + " " + c ) } )
                }
            }
        }

        // On the Following tab, let the user pick orgs to follow
        if( uiState.tab == SceneUiState.TAB_FOLLOWING ) {
            item {
              Column {
                Text( text = "Orgs on The Scene", style = MaterialTheme.typography.titleMedium )
                Spacer( modifier = Modifier.height( 6.dp ) )
                LazyRow( horizontalArrangement = Arrangement.spacedBy( 12.dp ) ) {
                    items( uiState.allOrgs.size ) { i ->
                        val org : String = uiState.allOrgs[ i ]
                        val following : Boolean = org in uiState.followedOrgs
                        Column( horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width( 96.dp ).clickable { model.toggleFollow( org ) } ) {
                            Avatar( org, 52 )
                            Text( text = org, maxLines = 2, textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium )
                            Text( text = if( following ) "✓ Following" else "+ Follow",
                                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium )
                        }
                    }
                }
              }
            }
        }

        if( uiState.loading ) {
            item {
                Row( horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth( ).padding( 32.dp ) ) {
                    CircularProgressIndicator( )
                }
            }
        } else if( feed.isEmpty( ) ) {
            item { EmptyFeed( uiState, model ) }
        } else {
            items( feed.size ) { i ->
                val event : Event = feed[ i ]
                EventCard( event, event.id in uiState.savedIds, now,
                    onClick = { onOpenEvent( event.id ) },
                    onSave = { model.toggleSave( event.id ) } )
            }
        }
    }
}

@Composable
fun EmptyFeed( uiState : SceneUiState, model : SceneModel ) {
    val message : String = when {
        uiState.errorMessage != "" -> "Can't reach the database: " + uiState.errorMessage
        uiState.tab == SceneUiState.TAB_SAVED -> "Tap ♡ on anything you want to go to and it shows up here."
        uiState.tab == SceneUiState.TAB_FOLLOWING && uiState.followedOrgs.isEmpty( ) -> "Follow a few orgs above to fill this tab."
        uiState.events.isEmpty( ) -> "Nothing posted yet. Be the first!"
        else -> "Nothing matches. Try more days on the slider or clear the filters."
    }
    Column( horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth( ).padding( 24.dp ) ) {
        Text( text = "🔭", fontSize = 48.sp )
        Text( text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge )
        if( uiState.query != "" || uiState.category != "" ) {
            OutlinedButton( onClick = { model.setQuery( "" ); model.setCategory( uiState.category ) },
                modifier = Modifier.padding( top = 8.dp ) ) {
                Text( text = "Clear filters" )
            }
        }
    }
}
