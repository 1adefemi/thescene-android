package com.thescene.app.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thescene.app.model.Event
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- Date helpers used by several Views ----------

fun timeText( millis : Long ) : String {
    return SimpleDateFormat( "h:mm a", Locale.US ).format( Date( millis ) )
}

fun dayText( millis : Long ) : String {
    val day : Calendar = Calendar.getInstance( )
    day.timeInMillis = millis
    val today : Calendar = Calendar.getInstance( )
    val tomorrow : Calendar = Calendar.getInstance( )
    tomorrow.add( Calendar.DAY_OF_YEAR, 1 )
    return if( sameDay( day, today ) ) "Today"
    else if( sameDay( day, tomorrow ) ) "Tomorrow"
    else SimpleDateFormat( "EEE, MMM d", Locale.US ).format( Date( millis ) )
}

private fun sameDay( a : Calendar, b : Calendar ) : Boolean {
    return a.get( Calendar.YEAR ) == b.get( Calendar.YEAR ) && a.get( Calendar.DAY_OF_YEAR ) == b.get( Calendar.DAY_OF_YEAR )
}

fun whenText( event : Event, now : Long ) : String {
    return if( event.isLive( now ) ) "Happening now · until " + timeText( event.endAt )
    else dayText( event.startAt ) + " · " + timeText( event.startAt )
}

// ---------- Small building blocks ----------

@Composable
fun EventBanner( event : Event, modifier : Modifier, emojiSize : Int = 44 ) {
    Box( modifier = modifier.background( Brush.linearGradient( categoryColors( event.category ) ) ),
        contentAlignment = Alignment.Center ) {
        Text( text = Event.emojiFor( event.category ), fontSize = emojiSize.sp )
    }
}

@Composable
fun Pill( text : String, background : Color, foreground : Color = Color.White ) {
    Surface( shape = CircleShape, color = background ) {
        Text( text = text, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding( horizontal = 10.dp, vertical = 4.dp ) )
    }
}

@Composable
fun InfoLine( icon : ImageVector, text : String ) {
    Row( verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding( vertical = 2.dp ) ) {
        Icon( icon, contentDescription = null, modifier = Modifier.size( 16.dp ),
            tint = MaterialTheme.colorScheme.onSurfaceVariant )
        Spacer( modifier = Modifier.width( 6.dp ) )
        Text( text = text, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis )
    }
}

// One event in a list
@Composable
fun EventCard( event : Event, saved : Boolean, now : Long, onClick : ( ) -> Unit, onSave : ( ) -> Unit ) {
    Surface( shape = RoundedCornerShape( 20.dp ), color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth( ).clickable { onClick( ) } ) {
        Column {
            Box {
                EventBanner( event, Modifier.fillMaxWidth( ).height( 120.dp ) )
                Row( horizontalArrangement = Arrangement.spacedBy( 6.dp ),
                    modifier = Modifier.align( Alignment.TopStart ).padding( 10.dp ) ) {
                    if( event.isLive( now ) ) Pill( "● LIVE NOW", MaterialTheme.colorScheme.primary )
                    if( event.freeFood ) Pill( "🍕 Free food", Color.Black.copy( alpha = 0.55f ) )
                }
                Box( contentAlignment = Alignment.Center,
                    modifier = Modifier.align( Alignment.TopEnd ).padding( 8.dp ).size( 40.dp ).clip( CircleShape )
                        .background( Color.Black.copy( alpha = 0.45f ) ).clickable { onSave( ) } ) {
                    Icon( if( saved ) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if( saved ) "Unsave" else "Save", tint = Color.White )
                }
            }
            Column( modifier = Modifier.padding( 14.dp ) ) {
                Text( text = event.orgName.uppercase( ), color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis )
                Text( text = event.title, style = MaterialTheme.typography.titleLarge, maxLines = 2,
                    overflow = TextOverflow.Ellipsis )
                Spacer( modifier = Modifier.height( 6.dp ) )
                InfoLine( Icons.Filled.DateRange, whenText( event, now ) )
                InfoLine( Icons.Filled.Place, event.location )
                if( event.savedCount > 0 ) {
                    Text( text = "♥ " + event.savedCount + " saved", color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding( top = 4.dp ) )
                }
            }
        }
    }
}

// Initials in a colored circle (used for orgs)
@Composable
fun Avatar( name : String, size : Int = 44 ) {
    val initials : String = name.split( " " ).filter { it.isNotBlank( ) }.take( 2 )
        .joinToString( "" ) { it.substring( 0, 1 ).uppercase( ) }
    Box( contentAlignment = Alignment.Center,
        modifier = Modifier.size( size.dp ).clip( CircleShape )
            .background( Brush.linearGradient( listOf( MaterialTheme.colorScheme.primary, SECONDARY ) ) ) ) {
        Text( text = initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = ( size * 0.36f ).sp )
    }
}
