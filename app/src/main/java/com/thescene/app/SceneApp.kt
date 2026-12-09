package com.thescene.app

import android.app.Application
import android.util.Log
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.google.firebase.FirebaseApp
import com.thescene.app.data.DemoRepository
import com.thescene.app.data.FirebaseRepository
import com.thescene.app.data.SceneRepository
import com.thescene.app.data.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class SceneApp : Application() {
    lateinit var repository: SceneRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        // FirebaseApp auto-initializes only when app/google-services.json was present at build time.
        repository = if (FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseRepository(this, appScope)
        } else {
            Log.i("SceneApp", "No Firebase config found, running in demo mode")
            DemoRepository()
        }
    }
}

val LocalRepo = staticCompositionLocalOf<SceneRepository> { error("No repository provided") }
val LocalUser = compositionLocalOf<UserProfile> { error("No signed-in user") }
