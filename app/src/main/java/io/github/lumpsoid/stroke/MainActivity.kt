package io.github.lumpsoid.stroke

import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var repository: AppRepository
    private lateinit var history: LaunchHistory
    private var searching by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light icons on any wallpaper: the stroke and search scrims are dark.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        // Back on the home screen goes nowhere; Compose handlers registered later take precedence.
        onBackPressedDispatcher.addCallback(this) {}

        repository = AppRepository(this, lifecycleScope)
        history = LaunchHistory(File(filesDir, "launches.tsv"))
        repository.start()

        setContent {
            val apps by repository.apps.collectAsStateWithLifecycle()
            Home(
                apps = apps,
                rank = { history.rank(it, System.currentTimeMillis()) { app -> app.key } },
                searching = searching,
                onOpenSearch = { searching = true },
                onCloseSearch = { searching = false },
                onLaunch = ::launch,
            )
        }
    }

    // Pressing Home while already home.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        searching = false
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    /** [bounds] of the tapped icon in window coordinates, if the launch came from one. */
    private fun launch(app: AppEntry, bounds: Rect?) {
        val view = window.decorView
        val options = bounds?.let {
            ActivityOptions.makeScaleUpAnimation(view, it.left, it.top, it.width(), it.height()).toBundle()
        }
        val screenBounds = bounds?.let {
            val location = IntArray(2).also(view::getLocationOnScreen)
            Rect(it).apply { offset(location[0], location[1]) }
        }
        history.record(app.key, System.currentTimeMillis())
        repository.launch(app, screenBounds, options)
        searching = false
    }
}
