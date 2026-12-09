package com.thescene.app.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

// Google test banner ad (fake ad served by Google), same classes as the Stopwatch app.
// AndroidView lets us place the classic AdView inside Compose.
@Composable
fun BannerAd( modifier : Modifier = Modifier ) {
    AndroidView( modifier = modifier.fillMaxWidth( ), factory = { context ->
        val adView : AdView = AdView( context )
        adView.setAdSize( AdSize.BANNER )
        adView.adUnitId = "ca-app-pub-3940256099942544/6300978111"
        val builder : AdRequest.Builder = AdRequest.Builder( )
        builder.addKeyword( "college" )
        builder.addKeyword( "events" )
        adView.loadAd( builder.build( ) )
        adView
    } )
}
