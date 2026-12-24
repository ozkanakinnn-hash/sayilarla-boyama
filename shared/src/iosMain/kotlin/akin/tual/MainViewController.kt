package akin.tual

import akin.tual.platform.IosPlatform
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import platform.UIKit.UIViewController

private val app by lazy { AppState(IosPlatform, CoroutineScope(SupervisorJob() + Dispatchers.Main)).also { it.load() } }

fun MainViewController(): UIViewController = ComposeUIViewController { TualApp(app) }

/** Uygulama arka plana geçerken Swift tarafından çağrılır. */
fun saveNow() = app.flush()
