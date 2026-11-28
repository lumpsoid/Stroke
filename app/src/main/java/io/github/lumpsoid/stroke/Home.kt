package io.github.lumpsoid.stroke

import android.graphics.Rect
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import java.util.Date
import java.util.Locale

/** The home screen: a clock on the wallpaper, strokes anywhere, and search behind a tap. */
@Composable
fun Home(
    apps: List<AppEntry>,
    rank: (List<AppEntry>) -> List<AppEntry>,
    searching: Boolean,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onLaunch: (AppEntry, Rect?) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Clock(Modifier.safeDrawingPadding().padding(horizontal = 32.dp, vertical = 48.dp))
        StrokeSurface(apps, rank, onLaunch = onLaunch, onTap = onOpenSearch)
        if (searching) {
            SearchOverlay(remember(apps) { rank(apps) }, onLaunch = { onLaunch(it, null) }, onDismiss = onCloseSearch)
        }
    }
}

@Composable
private fun Clock(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var now by remember { mutableStateOf(Date()) }
    // Ticks only while resumed; the delay does not count deep sleep, so resuming restarts it.
    LaunchedEffect(lifecycle) {
        while (lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
            now = Date()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    val datePattern = remember { DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM") }
    Column(modifier) {
        BasicText(DateFormat.getTimeFormat(context).format(now), style = Type.clock)
        BasicText(DateFormat.format(datePattern, now).toString(), style = Type.date)
    }
}

/**
 * Type-to-launch, for apps the stroke doesn't reach. [ranked] is likeliest first; a query that
 * matches exactly one app launches it straight away.
 */
@Composable
private fun SearchOverlay(ranked: List<AppEntry>, onLaunch: (AppEntry) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query, ranked) {
        val q = query.trim()
        if (q.isEmpty()) ranked
        else ranked.filter { it.label.contains(q, ignoreCase = true) }.sortedByDescending { it.label.startsWith(q, ignoreCase = true) }
    }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(matches) { if (query.isNotBlank() && matches.size == 1) onLaunch(matches.single()) }
    BackHandler(onBack = onDismiss)

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .safeDrawingPadding()
            .padding(horizontal = 32.dp),
    ) {
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp).focusRequester(focus),
            textStyle = Type.search,
            cursorBrush = SolidColor(Color.White),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { matches.firstOrNull()?.let(onLaunch) }),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) BasicText("Search", style = Type.search.copy(color = Color.White.copy(alpha = 0.35f)))
                    field()
                }
            },
        )
        LazyColumn(Modifier.weight(1f)) {
            items(matches, key = { it.key }) { app ->
                BasicText(
                    app.label,
                    Modifier.fillMaxWidth().clickable { onLaunch(app) }.padding(vertical = 12.dp),
                    style = Type.result,
                )
            }
        }
    }
}
