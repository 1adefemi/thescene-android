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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thescene.app.model.Event
import com.thescene.app.model.SceneModel
import java.util.Calendar
import java.util.TimeZone

// View 3: the form an org uses to post an event "in about a minute".
@OptIn( ExperimentalMaterial3Api::class )
@Composable
fun PostView( model : SceneModel, onBack : ( ) -> Unit, onUseLocation : ( ) -> Unit, onPost : ( Event ) -> Unit ) {
    val uiState by model.uiState.collectAsState( )

    var title by remember { mutableStateOf( "" ) }
    var orgName by remember { mutableStateOf( "" ) }
    var category by remember { mutableStateOf( "Social" ) }
    var location by remember { mutableStateOf( "" ) }
    var description by remember { mutableStateOf( "" ) }
    var freeFood by remember { mutableStateOf( false ) }
    // date = midnight of the chosen day (local time); start and end in minutes after midnight
    var date by remember { mutableLongStateOf( todayMidnight( ) ) }
    var startMinutes by remember { mutableIntStateOf( nextHourMinutes( ) ) }
    var lengthMinutes by remember { mutableIntStateOf( 120 ) }
    var showDate by remember { mutableStateOf( false ) }
    var showTime by remember { mutableStateOf( false ) }

    val startAt : Long = date + startMinutes * 60_000L
    val endAt : Long = startAt + lengthMinutes * 60_000L
    val canPost : Boolean = title.trim( ) != "" && orgName.trim( ) != "" && location.trim( ) != "" &&
            endAt > System.currentTimeMillis( )

    Column( modifier = Modifier.fillMaxSize( ).safeDrawingPadding( ) ) {
        Row( verticalAlignment = Alignment.CenterVertically ) {
            IconButton( onClick = onBack ) { Icon( Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back" ) }
            Text( text = "Post an event", style = MaterialTheme.typography.titleLarge )
        }

        Column( modifier = Modifier.weight( 1f ).verticalScroll( rememberScrollState( ) ).padding( horizontal = 16.dp ),
            verticalArrangement = Arrangement.spacedBy( 12.dp ) ) {
            OutlinedTextField( value = title, onValueChange = { title = it.take( 80 ) }, singleLine = true,
                label = { Text( text = "Event name" ) }, placeholder = { Text( text = "Free Pizza + Game Night" ) },
                modifier = Modifier.fillMaxWidth( ) )
            OutlinedTextField( value = orgName, onValueChange = { orgName = it.take( 60 ) }, singleLine = true,
                label = { Text( text = "Your org" ) }, modifier = Modifier.fillMaxWidth( ) )

            Text( text = "Category", style = MaterialTheme.typography.titleMedium )
            LazyRow( horizontalArrangement = Arrangement.spacedBy( 8.dp ) ) {
                items( Event.CATEGORIES.size ) { i ->
                    val c : String = Event.CATEGORIES[ i ]
                    FilterChip( selected = category == c, onClick = { category = c },
                        label = { Text( text = Event.emojiFor( c ) + " " + c ) } )
                }
            }

            // New GUI component #2: DatePicker (opened from this button)
            Text( text = "When", style = MaterialTheme.typography.titleMedium )
            Row( horizontalArrangement = Arrangement.spacedBy( 8.dp ) ) {
                OutlinedButton( onClick = { showDate = true }, modifier = Modifier.weight( 1f ) ) {
                    Icon( Icons.Filled.DateRange, contentDescription = null )
                    Spacer( modifier = Modifier.width( 6.dp ) )
                    Text( text = dayText( date ) )
                }
                OutlinedButton( onClick = { showTime = true }, modifier = Modifier.weight( 1f ) ) {
                    Text( text = timeText( startAt ) )
                }
            }
            Text( text = "Lasts " + ( lengthMinutes / 60 ) + "h" + ( if( lengthMinutes % 60 != 0 ) " 30m" else "" ) +
                    " · ends " + timeText( endAt ), style = MaterialTheme.typography.bodyMedium )
            Row( horizontalArrangement = Arrangement.spacedBy( 8.dp ) ) {
                listOf( 60, 120, 180, 240 ).forEach { m ->
                    FilterChip( selected = lengthMinutes == m, onClick = { lengthMinutes = m },
                        label = { Text( text = ( m / 60 ).toString( ) + "h" ) } )
                }
            }
            if( endAt <= System.currentTimeMillis( ) ) {
                Text( text = "That time has already passed.", color = MaterialTheme.colorScheme.error )
            }

            OutlinedTextField( value = location, onValueChange = { location = it.take( 100 ) }, singleLine = true,
                label = { Text( text = "Where" ) }, placeholder = { Text( text = "Stamp Student Union, Room 2105" ) },
                modifier = Modifier.fillMaxWidth( ) )

            // GPS: lets the event show up as a pin on the map
            OutlinedButton( onClick = onUseLocation, modifier = Modifier.fillMaxWidth( ) ) {
                Icon( Icons.Filled.LocationOn, contentDescription = null )
                Spacer( modifier = Modifier.width( 6.dp ) )
                Text( text = if( uiState.draftLatitude != 0.0 ) "📍 Pinned to your current location"
                             else "I'm at the venue: pin my current location" )
            }

            OutlinedTextField( value = description, onValueChange = { description = it.take( 1000 ) }, minLines = 3,
                label = { Text( text = "Details" ) }, modifier = Modifier.fillMaxWidth( ) )

            Row( verticalAlignment = Alignment.CenterVertically ) {
                Text( text = "🍕 Free food", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight( 1f ) )
                Switch( checked = freeFood, onCheckedChange = { freeFood = it } )
            }
        }

        Button( onClick = {
                    onPost( Event( title = title.trim( ), orgName = orgName.trim( ), category = category,
                        location = location.trim( ), description = description.trim( ),
                        latitude = uiState.draftLatitude, longitude = uiState.draftLongitude,
                        startAt = startAt, endAt = endAt, freeFood = freeFood ) )
                },
            enabled = canPost, shape = RoundedCornerShape( 16.dp ),
            modifier = Modifier.fillMaxWidth( ).padding( 16.dp ).height( 54.dp ) ) {
            Text( text = "Post to The Scene" )
        }
    }

    if( showDate ) {
        // DatePicker works in UTC midnight; convert to and from our local midnight
        val state = rememberDatePickerState( initialSelectedDateMillis = localToUtcMidnight( date ) )
        DatePickerDialog( onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton( onClick = {
                    val picked : Long? = state.selectedDateMillis
                    if( picked != null ) date = utcToLocalMidnight( picked )
                    showDate = false
                } ) { Text( text = "OK" ) }
            },
            dismissButton = { TextButton( onClick = { showDate = false } ) { Text( text = "Cancel" ) } } ) {
            DatePicker( state = state )
        }
    }

    if( showTime ) {
        val state = rememberTimePickerState( initialHour = startMinutes / 60, initialMinute = startMinutes % 60, is24Hour = false )
        AlertDialog( onDismissRequest = { showTime = false },
            title = { Text( text = "Starts at" ) },
            text = { TimePicker( state = state ) },
            confirmButton = {
                TextButton( onClick = { startMinutes = state.hour * 60 + state.minute; showTime = false } ) { Text( text = "OK" ) }
            },
            dismissButton = { TextButton( onClick = { showTime = false } ) { Text( text = "Cancel" ) } } )
    }
}

private fun todayMidnight( ) : Long {
    val cal : Calendar = Calendar.getInstance( )
    if( cal.get( Calendar.HOUR_OF_DAY ) == 23 ) cal.add( Calendar.DAY_OF_YEAR, 1 ) // next hour is tomorrow
    cal.set( Calendar.HOUR_OF_DAY, 0 )
    cal.set( Calendar.MINUTE, 0 )
    cal.set( Calendar.SECOND, 0 )
    cal.set( Calendar.MILLISECOND, 0 )
    return cal.timeInMillis
}

private fun nextHourMinutes( ) : Int {
    val hour : Int = Calendar.getInstance( ).get( Calendar.HOUR_OF_DAY )
    return ( ( hour + 1 ) % 24 ) * 60
}

private fun localToUtcMidnight( localMidnight : Long ) : Long {
    val local : Calendar = Calendar.getInstance( )
    local.timeInMillis = localMidnight
    val utc : Calendar = Calendar.getInstance( TimeZone.getTimeZone( "UTC" ) )
    utc.clear( )
    utc.set( local.get( Calendar.YEAR ), local.get( Calendar.MONTH ), local.get( Calendar.DAY_OF_MONTH ) )
    return utc.timeInMillis
}

private fun utcToLocalMidnight( utcMidnight : Long ) : Long {
    val utc : Calendar = Calendar.getInstance( TimeZone.getTimeZone( "UTC" ) )
    utc.timeInMillis = utcMidnight
    val local : Calendar = Calendar.getInstance( )
    local.clear( )
    local.set( utc.get( Calendar.YEAR ), utc.get( Calendar.MONTH ), utc.get( Calendar.DAY_OF_MONTH ) )
    return local.timeInMillis
}
