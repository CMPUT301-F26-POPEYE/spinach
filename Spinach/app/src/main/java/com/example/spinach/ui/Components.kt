package com.example.spinach.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.random.Random

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "Update UI to make it look better"

// The shared parts of the app's look. They only use MaterialTheme colours and text styles, so
// the accessibility settings work in them (US 01.15.01).

/** An icon from Material, or one of the app's own in res/drawable. */
sealed interface AppIcon {
    /**
     * A Material icon.
     *
     * @property image The icon to draw.
     */
    data class Vector(val image: ImageVector) : AppIcon
    /**
     * One of the app's own icons.
     *
     * @property id The icon's id in res/drawable.
     */
    data class Drawable(@param:DrawableRes val id: Int) : AppIcon
}

/** What an Icon needs to draw this icon. */
@Composable
fun AppIcon.painter(): Painter = when (this) {
    is AppIcon.Vector -> rememberVectorPainter(image)
    is AppIcon.Drawable -> painterResource(id)
}

/** A card in the app's style. */
@Composable
fun SpinachCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        colors = spinachCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

/** A card in the app's style that can be tapped. */
@Composable
fun SpinachCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = spinachCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

/** The colours both kinds of [SpinachCard] use. */
@Composable
private fun spinachCardColors() = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

/** The title at the top of a screen. */
@Composable
fun PageTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier = modifier) {
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A back arrow with a label. */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "Back") {
    TextButton(onClick = onClick, modifier = modifier.padding(start = 4.dp)) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}

/** An icon on a coloured circle. */
@Composable
fun IconBadge(icon: AppIcon, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon.painter(), contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

/** A row that opens another page. */
@Composable
fun MenuTile(
    icon: AppIcon,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    SpinachCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Shown in place of a list with nothing in it. */
@Composable
fun EmptyState(icon: AppIcon, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(icon)
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The colours a [Pill] can have. */
enum class PillTone { GREEN, AMBER, RED, NEUTRAL }

/** A small label, such as a rating or a status. The text always says what the colour means. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier, tone: PillTone = PillTone.NEUTRAL) {
    val colors = MaterialTheme.colorScheme
    val (background, content) = when (tone) {
        PillTone.GREEN -> colors.primaryContainer to colors.onPrimaryContainer
        PillTone.AMBER -> colors.tertiaryContainer to colors.onTertiaryContainer
        PillTone.RED -> colors.errorContainer to colors.onErrorContainer
        PillTone.NEUTRAL -> colors.secondaryContainer to colors.onSecondaryContainer
    }
    Surface(shape = CircleShape, color = background, contentColor = content, modifier = modifier) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** A line of text with an icon in front of it. */
@Composable
fun IconLine(icon: AppIcon, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon.painter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * One of the tabs in [AppTabs].
 *
 * @property screen The page the tab opens.
 * @property label The name under the icon.
 * @property icon The tab's icon.
 */
data class AppTab<T>(val screen: T, val label: String, val icon: AppIcon)

/** The tabs at the bottom of each role. They hide while the keyboard is open, to leave room to type. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> AppTabs(tabs: List<AppTab<T>>, selected: T?, onSelect: (T) -> Unit) {
    if (WindowInsets.isImeVisible) return
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = tab.screen == selected,
                onClick = { onSelect(tab.screen) },
                icon = { Icon(tab.icon.painter(), contentDescription = null, modifier = Modifier.size(24.dp)) },
                // a long name gets smaller instead of being cut off at the largest text size
                label = {
                    val style = LocalTextStyle.current
                    Text(
                        tab.label,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = style.fontSize * 0.6f,
                            maxFontSize = style.fontSize,
                        ),
                    )
                },
            )
        }
    }
}

/**
 * A drawn campground: sky, sun, hills, trees and a tent. It is decoration, so TalkBack skips
 * it. All of its colours come from the theme.
 *
 * @param seed Changes where things are drawn, so campsites look different. The same seed always
 * draws the same picture, so use the campsite's id.
 */
@Composable
fun CampScene(seed: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    // the same seed always gives the same numbers, and similar seeds give different ones
    val random = Random(seed.hashCode())
    val sun = random.nextInt(5)
    val sky = random.nextInt(3)
    val tentX = listOf(0.26f, 0.5f, 0.72f).random(random)
    val hills = random.nextInt(4)
    val treeXs = listOf(
        listOf(0.06f, 0.14f, 0.48f, 0.86f, 0.95f),
        listOf(0.05f, 0.4f, 0.8f, 0.88f, 0.96f),
        listOf(0.04f, 0.12f, 0.2f, 0.62f, 0.93f),
    ).random(random)

    // dark mode shows the same place in the evening
    fun evening(color: Color, amount: Float) = if (isDark) lerp(color, colors.background, amount) else color
    val skyColors = when (sky) {
        0 -> listOf(colors.tertiaryContainer, colors.primaryContainer)
        1 -> listOf(colors.primaryContainer, colors.tertiaryContainer)
        else -> listOf(colors.secondaryContainer, colors.tertiaryContainer)
    }.map { evening(it, 0.4f) }
    val ground = evening(colors.primary, 0.55f)

    Canvas(modifier = modifier) {
        drawRect(Brush.verticalGradient(skyColors))
        drawCircle(
            colors.tertiaryFixedDim,
            radius = size.height * 0.13f,
            center = Offset(size.width * (0.16f + 0.17f * sun), size.height * 0.26f),
        )
        hill(lerp(skyColors.last(), ground, 0.3f), top = 0.28f + 0.04f * hills, peak = 0.25f + 0.17f * hills)
        hill(lerp(skyColors.last(), ground, 0.55f), top = 0.5f - 0.03f * hills, peak = 0.85f - 0.2f * hills)
        drawRect(ground, Offset(0f, size.height * 0.78f))
        treeXs.filter { abs(it - tentX) > 0.13f }.forEachIndexed { index, x ->
            tree(ground, x, height = if (index % 2 == 0) 0.4f else 0.3f)
        }
        tent(colors.tertiaryFixedDim, colors.tertiaryContainer, tentX)
    }
}

/** Draws a hill. [top] and [peak] are parts of the picture's height and width, from 0 to 1. */
private fun DrawScope.hill(color: Color, top: Float, peak: Float) {
    drawPath(
        Path().apply {
            moveTo(-size.width * 0.2f, size.height)
            lineTo(size.width * peak, size.height * top)
            lineTo(size.width * 1.2f, size.height)
            close()
        },
        color,
    )
}

/** Draws a tree. [x] and [height] are parts of the picture's width and height, from 0 to 1. */
private fun DrawScope.tree(color: Color, x: Float, height: Float) {
    val base = size.height * 0.8f
    val treeHeight = size.height * height
    for (layer in 0..1) {
        val bottom = base - treeHeight * 0.35f * layer
        val halfWidth = treeHeight * (0.28f - 0.06f * layer)
        drawPath(
            Path().apply {
                moveTo(size.width * x, bottom - treeHeight * 0.65f)
                lineTo(size.width * x + halfWidth, bottom)
                lineTo(size.width * x - halfWidth, bottom)
                close()
            },
            color,
        )
    }
}

/** Draws a tent with its opening. [x] is a part of the picture's width, from 0 to 1. */
private fun DrawScope.tent(color: Color, opening: Color, x: Float) {
    val base = size.height * 0.88f
    val height = size.height * 0.34f
    fun triangle(tentHeight: Float, halfWidth: Float, fill: Color) = drawPath(
        Path().apply {
            moveTo(size.width * x, base - tentHeight)
            lineTo(size.width * x + halfWidth, base)
            lineTo(size.width * x - halfWidth, base)
            close()
        },
        fill,
    )
    triangle(height, height * 0.85f, color)
    triangle(height * 0.65f, height * 0.25f, opening)
}
