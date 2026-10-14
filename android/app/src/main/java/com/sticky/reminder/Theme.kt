package com.sticky.reminder

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Bir temanın renkleri. `bar*` değerleri üst/alt çubuk içindir (Kum'da koyu zemin, açık yazı). */
data class StickyPalette(
    val bg: Color,
    val bar: Color,
    val barInk: Color,
    val barMuted: Color,
    val barError: Color,
    val edge: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val focus: Color,
    val danger: Color,
    val hint: Color,
    val tag: Color,
)

/** Windows tarafıyla aynı yumuşak bebek mavisi / lacivert palet. */
val BluePalette = StickyPalette(
    bg = Color(0xFFE9F1FB),
    bar = Color(0xFFD5E5F7),
    barInk = Color(0xFF213D68),
    barMuted = Color(0xFF5F7593),
    barError = Color(0xFFC0485A),
    edge = Color(0xFFB9D0EA),
    ink = Color(0xFF1F2F4D),
    muted = Color(0xFF5F7593),
    accent = Color(0xFF213D68),
    focus = Color(0xFF5B86C4),
    danger = Color(0xFFC0485A),
    hint = Color(0xFF8A9DB8),
    tag = Color(0xFF3F6199),
)

/** Yalnızca ana ekran widget'ının paleti: yumuşak şeftali/kil tonları. */
val SandPalette = StickyPalette(
    bg = Color(0xFFF8EFE8),
    bar = Color(0xFFE8C4B0),
    barInk = Color(0xFF5A2E22),
    barMuted = Color(0xFF8A5A48),
    barError = Color(0xFFB03A2E),
    edge = Color(0xFFE3CBBB),
    ink = Color(0xFF43271E),
    muted = Color(0xFF8A6455),
    accent = Color(0xFFB5573C),
    focus = Color(0xFFD98A6C),
    danger = Color(0xFFB03A2E),
    hint = Color(0xFFB8998B),
    tag = Color(0xFF5F8A9C),
)

val LocalStickyPalette = staticCompositionLocalOf { BluePalette }

/** Geçerli temanın renkleri; çağrı yerleri `StickyColors.Ink` biçiminde kalır. */
object StickyColors {
    val Bg: Color @Composable get() = LocalStickyPalette.current.bg
    val Bar: Color @Composable get() = LocalStickyPalette.current.bar
    val BarInk: Color @Composable get() = LocalStickyPalette.current.barInk
    val BarMuted: Color @Composable get() = LocalStickyPalette.current.barMuted
    val BarError: Color @Composable get() = LocalStickyPalette.current.barError
    val Edge: Color @Composable get() = LocalStickyPalette.current.edge
    val Ink: Color @Composable get() = LocalStickyPalette.current.ink
    val Muted: Color @Composable get() = LocalStickyPalette.current.muted
    val Accent: Color @Composable get() = LocalStickyPalette.current.accent
    val Focus: Color @Composable get() = LocalStickyPalette.current.focus
    val Danger: Color @Composable get() = LocalStickyPalette.current.danger
    val Hint: Color @Composable get() = LocalStickyPalette.current.hint
    val Tag: Color @Composable get() = LocalStickyPalette.current.tag
}

/** Not renkleri; ilk altı ad Windows'taki ve veritabanındaki eski değerlerle aynıdır. */
val TASK_COLORS = listOf(
    "orange", "peach", "coral", "pink", "yellow", "sand", "sage",
    "green", "mint", "blue", "navy", "purple", "gray",
)

fun taskColor(name: String): Color = when (name) {
    "orange" -> Color(0xFFD97757) // Claude turuncusu
    "peach" -> Color(0xFFF7C7A3)
    "coral" -> Color(0xFFF2A595)
    "pink" -> Color(0xFFF1B0C2)
    "yellow" -> Color(0xFFF2DC8F)
    "sand" -> Color(0xFFE3CFAE)
    "sage" -> Color(0xFFC8D9A6)
    "green" -> Color(0xFFA6D9B5)
    "mint" -> Color(0xFFA8DDCF)
    "navy" -> Color(0xFF2F4D80)
    "purple" -> Color(0xFFC3B3EA)
    "gray" -> Color(0xFFC8CCD4)
    else -> Color(0xFF9CC3EE) // blue ve bilinmeyen adlar
}

@Composable
fun StickyTheme(content: @Composable () -> Unit) {
    val palette = BluePalette
    CompositionLocalProvider(LocalStickyPalette provides palette) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = palette.accent,
                onPrimary = Color.White,
                background = palette.bg,
                onBackground = palette.ink,
                surface = palette.bg,
                onSurface = palette.ink,
                outline = palette.edge,
            ),
            content = content,
        )
    }
}
