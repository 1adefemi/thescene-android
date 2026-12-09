package com.thescene.app.view

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

// Accent colors the user can pick in Settings (saved in SharedPreferences)
val ACCENT_NAMES : List<String> = listOf( "Coral", "Terp Red", "Ocean", "Grape", "Forest" )
val ACCENT_COLORS : List<Color> = listOf(
    Color( 0xFFE8364A ),
    Color( 0xFFC8102E ),
    Color( 0xFF1E6FD9 ),
    Color( 0xFF7B3FE4 ),
    Color( 0xFF1E8E5A )
)
val SECONDARY : Color = Color( 0xFFFF9F1C )

fun accent( index : Int ) : Color {
    return ACCENT_COLORS[ index.coerceIn( 0, ACCENT_COLORS.size - 1 ) ]
}

// Gradient pair for an event banner, based on its category
fun categoryColors( category : String ) : List<Color> {
    return when( category ) {
        "Concert" -> listOf( Color( 0xFF7B2FF7 ), Color( 0xFFF107A3 ) )
        "Game" -> listOf( Color( 0xFF11998E ), Color( 0xFF38EF7D ) )
        "Social" -> listOf( Color( 0xFFFF512F ), Color( 0xFFF09819 ) )
        "Free Food" -> listOf( Color( 0xFFF7971E ), Color( 0xFFFFD200 ) )
        "Culture" -> listOf( Color( 0xFFDA4453 ), Color( 0xFF89216B ) )
        "Arts" -> listOf( Color( 0xFF4568DC ), Color( 0xFFB06AB3 ) )
        "Academic" -> listOf( Color( 0xFF2193B0 ), Color( 0xFF6DD5ED ) )
        "Career" -> listOf( Color( 0xFF373B44 ), Color( 0xFF4286F4 ) )
        "Wellness" -> listOf( Color( 0xFF56AB2F ), Color( 0xFFA8E063 ) )
        else -> listOf( Color( 0xFFE8364A ), Color( 0xFFFF9F1C ) )
    }
}

private val BaseType : Typography = Typography( )
private val SceneType : Typography = BaseType.copy(
    headlineMedium = BaseType.headlineMedium.copy( fontWeight = FontWeight.ExtraBold ),
    headlineSmall = BaseType.headlineSmall.copy( fontWeight = FontWeight.Bold ),
    titleLarge = BaseType.titleLarge.copy( fontWeight = FontWeight.Bold ),
    titleMedium = BaseType.titleMedium.copy( fontWeight = FontWeight.SemiBold )
)

@Composable
fun SceneTheme( accentIndex : Int, content : @Composable ( ) -> Unit ) {
    val primary : Color = accent( accentIndex )
    val colors = if( isSystemInDarkTheme( ) )
        darkColorScheme( primary = primary, secondary = SECONDARY, onPrimary = Color.White )
    else
        lightColorScheme( primary = primary, secondary = SECONDARY, onPrimary = Color.White,
            background = Color( 0xFFFFFBFA ), surface = Color( 0xFFFFFBFA ),
            surfaceVariant = Color( 0xFFF4ECEC ) )
    MaterialTheme( colorScheme = colors, typography = SceneType, content = content )
}
