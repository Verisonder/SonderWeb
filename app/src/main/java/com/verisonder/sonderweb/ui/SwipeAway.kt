package com.verisonder.sonderweb.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * A message (the "Tab closed · Undo" notice and the like) that can be swiped away sideways or
 * down. [id] is the message: a new one starts back in place.
 */
@Composable
fun SwipeAway(id: Any, onGone: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    var dx by remember(id) { mutableFloatStateOf(0f) }
    var dy by remember(id) { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    var height by remember { mutableIntStateOf(1) }
    Box(
        Modifier
            .onSizeChanged {
                width = it.width.coerceAtLeast(1)
                height = it.height.coerceAtLeast(1)
            }
            .graphicsLayer {
                translationX = dx
                translationY = dy
                val gone = maxOf(abs(dx) / width, dy / (height * 1.5f))
                alpha = (1f - gone).coerceIn(0f, 1f)
            }
            .pointerInput(id) {
                val tracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onDragCancel = {
                        scope.launch {
                            launch { animate(dx, 0f, animationSpec = spring(0.8f, 500f)) { v, _ -> dx = v } }
                            animate(dy, 0f, animationSpec = spring(0.8f, 500f)) { v, _ -> dy = v }
                        }
                    },
                    onDragEnd = {
                        val v = tracker.calculateVelocity()
                        val sideways = abs(dx) > width * 0.35f || (abs(v.x) > 1200f && abs(v.x) > abs(v.y) && v.x * dx > 0f)
                        val down = !sideways && (dy > height * 0.6f || (v.y > 1200f && dy > 0f))
                        scope.launch {
                            when {
                                sideways -> {
                                    val to = if (dx > 0f) width * 1.2f else -width * 1.2f
                                    animate(dx, to, v.x, tween(180)) { x, _ -> dx = x }
                                    onGone()
                                }
                                down -> {
                                    animate(dy, height * 1.6f, v.y, tween(180)) { y, _ -> dy = y }
                                    onGone()
                                }
                                else -> {
                                    launch { animate(dx, 0f, v.x, spring(0.8f, 500f)) { x, _ -> dx = x } }
                                    animate(dy, 0f, v.y, spring(0.8f, 500f)) { y, _ -> dy = y }
                                }
                            }
                        }
                    },
                ) { change, drag ->
                    change.consume()
                    dx += drag.x
                    // Down only (up would push it into the buttons above), with some give upwards.
                    dy = (dy + drag.y).coerceAtLeast(-height * 0.15f)
                    // Measured from where the message has moved to, not the finger inside it.
                    tracker.addPosition(change.uptimeMillis, Offset(dx, dy))
                }
            },
    ) { content() }
}
