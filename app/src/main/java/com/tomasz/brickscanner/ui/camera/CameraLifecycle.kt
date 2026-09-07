package com.tomasz.brickscanner.ui.camera

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.LifecycleOwner

// Both camera screens used to bind to LocalLifecycleOwner — inside a NavHost
// that is each destination's own NavBackStackEntry lifecycle. Since CameraX
// tears all use cases down when that lifecycle is destroyed, navigating back
// from one camera screen could silently unbind the OTHER screen's freshly
// bound camera (the classic "preview freezes after switching screens" bug).
// Binding both previews to the Activity lifecycle instead gives them a stable
// owner for the whole navigation graph; screens release only their own use
// cases when they leave composition.
@Composable
internal fun rememberCameraLifecycleOwner(): LifecycleOwner {
    val context = LocalContext.current
    return remember(context) {
        val activity = generateSequence(context) { ctx -> (ctx as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .first()
        activity as LifecycleOwner
    }
}