package com.felipeserver.nous_readitlater

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap as composeSnap
import androidx.compose.animation.core.spring as composeSpring
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.ui.Alignment

/**
 * Shared motion language for Folio's product transitions.
 *
 * MaterialExpressiveTheme supplies the component-level MotionScheme. These
 * tokens cover the custom transitions that sit between destinations and
 * contextual controls, so their timing and reduced-motion behavior agree.
 */
internal object FolioMotion {
    const val FastDuration = 140
    const val StandardDuration = 200
    const val SpatialDuration = 320

    fun <T> spatial(reduceMotion: Boolean): FiniteAnimationSpec<T> =
        if (reduceMotion) composeSnap()
        else composeSpring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )

    fun <T> standard(
        reduceMotion: Boolean,
        durationMillis: Int = StandardDuration,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) composeSnap()
        else composeTween(durationMillis, easing = FastOutSlowInEasing)

    fun <T> reveal(
        reduceMotion: Boolean,
        visible: Boolean,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) composeSnap()
        else if (visible) composeSpring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ) else composeTween(FastDuration, easing = LinearOutSlowInEasing)

    fun screenTransition(reduceMotion: Boolean): ContentTransform =
        if (reduceMotion) {
            EnterTransition.None togetherWith ExitTransition.None
        } else {
            (fadeIn(composeTween(StandardDuration, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.985f, animationSpec = composeSpring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ))) togetherWith
                fadeOut(composeTween(FastDuration, easing = LinearOutSlowInEasing))
        }

    fun crossfade(reduceMotion: Boolean): ContentTransform =
        if (reduceMotion) {
            EnterTransition.None togetherWith ExitTransition.None
        } else {
            fadeIn(composeTween(FastDuration, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(composeTween(FastDuration, easing = LinearOutSlowInEasing))
        }

    fun enterFromTop(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) EnterTransition.None
        else fadeIn(composeTween(StandardDuration)) +
            expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = composeSpring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )

    fun exitToTop(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) ExitTransition.None
        else fadeOut(composeTween(FastDuration)) +
            shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = composeTween(StandardDuration, easing = LinearOutSlowInEasing),
            )

    fun enterFromBottom(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) EnterTransition.None
        else fadeIn(composeTween(StandardDuration)) +
            expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = composeSpring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )

    fun exitToBottom(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) ExitTransition.None
        else fadeOut(composeTween(FastDuration)) +
            shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = composeTween(StandardDuration, easing = LinearOutSlowInEasing),
            )
}
