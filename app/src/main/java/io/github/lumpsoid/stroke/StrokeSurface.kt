package io.github.lumpsoid.stroke

import android.graphics.Rect
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val IconSize = AppRepository.ICON_SIZE_DP.dp
private val InnerRadius = 120.dp
private val OuterRadius = 215.dp
private val DeadZone = 28.dp
private val LetterCell = 32.dp
private val PreviewIconSize = 36.dp

private const val MAX_PREDICTED = 6
private const val MAX_PER_LETTER = 8

/**
 * One finger-down-to-finger-up pass over the home screen. Predicted apps fan out around the
 * touch; sliding out to the letter ring swaps them for apps under that letter; releasing on an
 * app launches it.
 */
@Stable
private class Stroke(val origin: Vec, bounds: Vec, private val ranked: List<AppEntry>, private val metrics: StrokeMetrics) {
    val letters: List<Char> = ranked.map { it.initial }.distinct().sorted()

    var letter by mutableStateOf<Char?>(null)
        private set
    var target by mutableStateOf<Target>(Target.None)
        private set

    /** Whether the finger ever left the dead zone; a stroke that never did is a tap. */
    var wandered = false
        private set

    val shown: List<AppEntry> by derivedStateOf {
        val l = letter
        if (l == null) ranked.take(MAX_PREDICTED) else ranked.filter { it.initial == l }.take(MAX_PER_LETTER)
    }
    val geometry: StrokeGeometry by derivedStateOf { StrokeGeometry(origin, bounds, shown.size, letters, metrics, letter) }

    val selectedApp: AppEntry? get() = (target as? Target.App)?.let { shown.getOrNull(it.index) }

    /** Follows the finger to [p]; true when it now points at something else. */
    fun moveTo(p: Vec): Boolean {
        if ((p - origin).length() > metrics.deadZone) wandered = true
        val next = geometry.targetAt(p)
        if (next == target) return false
        if (next is Target.Letter) letter = next.letter
        target = next
        return true
    }

    /** The selected app's icon, in surface coordinates. */
    fun selectedBounds(iconPx: Float): Rect? {
        val index = (target as? Target.App)?.index ?: return null
        val c = geometry.appPosition(index)
        val half = iconPx / 2
        return Rect((c.x - half).roundToInt(), (c.y - half).roundToInt(), (c.x + half).roundToInt(), (c.y + half).roundToInt())
    }
}

/**
 * The whole home screen as one touch target for strokes. [rank] orders apps likeliest first;
 * [onLaunch] gets the icon bounds in surface coordinates; [onTap] fires for a touch that never
 * moved.
 */
@Composable
fun StrokeSurface(
    apps: List<AppEntry>,
    rank: (List<AppEntry>) -> List<AppEntry>,
    onLaunch: (AppEntry, Rect) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val metrics = remember(density) {
        with(density) { StrokeMetrics(InnerRadius.toPx(), OuterRadius.toPx(), DeadZone.toPx(), LetterCell.toPx() / 2) }
    }
    val iconPx = with(density) { IconSize.toPx() }
    val currentApps by rememberUpdatedState(apps)
    val currentRank by rememberUpdatedState(rank)
    val currentOnLaunch by rememberUpdatedState(onLaunch)
    val currentOnTap by rememberUpdatedState(onTap)
    var stroke by remember { mutableStateOf<Stroke?>(null) }
    val appear = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(metrics) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val s = Stroke(down.position.toVec(), Vec(size.width.toFloat(), size.height.toFloat()), currentRank(currentApps), metrics)
                    stroke = s
                    scope.launch {
                        appear.snapTo(0f)
                        appear.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
                    }
                    try {
                        var upTime: Long? = null
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) {
                                upTime = change.uptimeMillis
                                break
                            }
                            if (s.moveTo(change.position.toVec())) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        val app = s.selectedApp
                        val bounds = s.selectedBounds(iconPx)
                        when {
                            upTime == null -> Unit
                            app != null && bounds != null -> {
                                view.performHapticFeedback(ConfirmHaptic)
                                currentOnLaunch(app, bounds)
                            }
                            !s.wandered && upTime - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis -> currentOnTap()
                        }
                    } finally {
                        stroke = null
                    }
                }
            },
    ) {
        stroke?.let { StrokeOverlay(it, iconPx) { appear.value } }
    }
}

@Composable
private fun StrokeOverlay(s: Stroke, iconPx: Float, progress: () -> Float) {
    val cellPx = with(LocalDensity.current) { LetterCell.toPx() }
    val geometry = s.geometry

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
            .background(Scrim),
    )
    s.selectedApp?.let { BasicText(it.label, Modifier.fillMaxWidth().padding(top = 160.dp), style = Type.label) }
    if (s.letter != null) LetterPreview(s)

    s.shown.forEachIndexed { i, app ->
        key(app.key) {
            val selected = s.target == Target.App(i)
            val dimmed = s.target is Target.App && !selected
            val scale by animateFloatAsState(
                if (selected) 1.3f else 1f,
                spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
                label = "iconScale",
            )
            val to = geometry.appPosition(i)
            Image(
                app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .offset { centeredAt(s.origin, to, progress(), iconPx) }
                    .size(IconSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = if (dimmed) 0.55f else 1f
                    },
            )
        }
    }

    s.letters.forEachIndexed { i, c ->
        val selected = s.letter == c
        val to = geometry.letterPosition(i)
        Box(
            Modifier
                .offset { centeredAt(s.origin, to, progress(), cellPx) }
                .size(LetterCell)
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) * if (selected) 1f else 0.5f },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(c.toString(), style = if (selected) Type.letterSelected else Type.letter)
        }
    }
}

/**
 * A letter's apps, shown again across the top of the screen in the arc's left-to-right order.
 * Sliding in from a letter puts the thumb over the arc itself, so this is where its apps stay
 * visible.
 */
@Composable
private fun LetterPreview(s: Stroke) {
    val order = s.shown.indices.sortedBy { s.geometry.appPosition(it).x }
    Row(
        Modifier.fillMaxWidth().padding(top = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        order.forEach { i ->
            val app = s.shown[i]
            key(app.key) {
                val dimmed = s.target is Target.App && s.target != Target.App(i)
                Image(
                    app.icon,
                    contentDescription = null,
                    modifier = Modifier.size(PreviewIconSize).graphicsLayer { alpha = if (dimmed) 0.55f else 1f },
                )
            }
        }
    }
}

/** Top-left offset of a [size]-wide box centred [t] of the way from [from] to [to]. */
private fun centeredAt(from: Vec, to: Vec, t: Float, size: Float) = IntOffset(
    (from.x + (to.x - from.x) * t - size / 2).roundToInt(),
    (from.y + (to.y - from.y) * t - size / 2).roundToInt(),
)

private fun Offset.toVec() = Vec(x, y)

private val ConfirmHaptic =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
