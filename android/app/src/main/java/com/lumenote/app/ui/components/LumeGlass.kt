package com.lumenote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Shared capture state for the app's liquid-glass surfaces. The root app marks
 * its live content as a haze source; dialogs, menus, bars and composer fields
 * sample that source rather than painting a static translucent rectangle.
 */
val LocalLumeHazeState = compositionLocalOf<HazeState?> { null }

@Composable
fun ProvideLumeGlass(content: @Composable (HazeState) -> Unit) {
    val hazeState = rememberHazeState()
    CompositionLocalProvider(LocalLumeHazeState provides hazeState) {
        content(hazeState)
    }
}

@Composable
fun Modifier.lumeGlassSource(key: Any? = null): Modifier {
    val hazeState = LocalLumeHazeState.current ?: return this
    return hazeSource(state = hazeState, zIndex = 0f, key = key)
}

/**
 * A single, smooth sheet of liquid glass. The sheet itself stays optically
 * clean; live content behind it is strongly blurred and muted so only a faint
 * silhouette remains. There is deliberately no visible noise/grain texture.
 *
 * The alpha arguments are retained for source compatibility with existing
 * call-sites; they now tune the adaptive material rather than white paint.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun Modifier.lumeGlassPanel(
    shape: Shape,
    topAlpha: Float = 0.82f,
    bottomAlpha: Float = 0.68f,
    outlineAlpha: Float = 0.46f,
    elevation: Dp = 12.dp,
): Modifier {
    val hazeState = LocalLumeHazeState.current
    val dark = MaterialTheme.colorScheme.background.red < 0.25f
    val material = if (dark) Color(0xFF242429) else Color.White
    val firstAlpha = if (dark) 0.95f else 0.96f
    val secondAlpha = if (dark) 0.92f else 0.93f

    val blurModifier = if (hazeState != null) {
        Modifier.hazeEffect(state = hazeState) {
            blurRadius = 52.dp
            noiseFactor = 0f
            inputScale = HazeInputScale.Auto
        }
    } else {
        Modifier
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (dark) 0.38f else 0.16f),
        )
        .clip(shape)
        .then(blurModifier)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    material.copy(alpha = firstAlpha),
                    material.copy(alpha = secondAlpha),
                ),
            ),
        )
}
