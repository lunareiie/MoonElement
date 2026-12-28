package chat.schildi.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import android.graphics.Typeface
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import chat.schildi.lib.preferences.ScColorPref
import chat.schildi.lib.preferences.ScPrefs
import chat.schildi.lib.preferences.userColor
import chat.schildi.lib.preferences.value
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.Theme
import io.element.android.compound.theme.isDark
import io.element.android.compound.tokens.sc.ElTypographyTokens
import io.element.android.compound.tokens.sc.ExposedTypographyTokens
import androidx.compose.ui.platform.LocalContext

// Defaults, used until colors are picked in the app
private val MyBackground = Color(0xFF120027)
private val MySecondary = Color(0xFF2C0062)
private val MyAccent = Color(0xFFA46AFA)

private val MyText = Color(0xFFF2EBFF)
private fun buildMyColorScheme(bg: Color, sec: Color, acc: Color, text: Color): ColorScheme {
    val dim = lerp(text, bg, 0.22f)
    val raised = lerp(bg, sec, 0.5f)
    val highlight = lerp(sec, acc, 0.2f)
    return darkColorScheme(
        primary = acc,
        onPrimary = bg,
        primaryContainer = highlight,
        onPrimaryContainer = text,
        secondary = acc,
        onSecondary = bg,
        secondaryContainer = sec,
        onSecondaryContainer = text,
        background = bg,
        onBackground = text,
        surface = bg,
        onSurface = text,
        surfaceVariant = sec,
        onSurfaceVariant = dim,
        surfaceContainerLowest = bg,
        surfaceContainerLow = raised,
        surfaceContainer = raised,
        surfaceContainerHigh = sec,
        surfaceContainerHighest = sec,
    )
}

object ScTheme {
    val unmutedBadge: Color
        @Composable
        get() = ScPrefs.MY_BADGE_UNMUTED.userColor()?.copy(alpha = 1f) ?: ElementTheme.colors.textActionAccent

    val mutedBadge: Color
        @Composable
        get() = ScPrefs.MY_BADGE_MUTED.userColor()?.copy(alpha = 1f) ?: exposures.unreadBadgeColor

    val exposures: ScThemeExposures
        @Composable
        @ReadOnlyComposable
        get() = LocalScExposures.current

    val yes: Boolean
        @Composable
        @ReadOnlyComposable
        get() = exposures.isScTheme

    val scTimeline: Boolean
        @Composable
        get() = ScPrefs.SC_TIMELINE_LAYOUT.value()

    val bubbleBgIncoming: Color?
        @Composable
        get() = getUserThemedColor(ScPrefs.BUBBLE_BG_LIGHT_INCOMING, ScPrefs.BUBBLE_BG_DARK_INCOMING) ?: exposures.bubbleBgIncoming

    val bubbleBgOutgoing: Color?
        @Composable
        get() = getUserThemedColor(ScPrefs.BUBBLE_BG_LIGHT_OUTGOING, ScPrefs.BUBBLE_BG_DARK_OUTGOING) ?: exposures.bubbleBgOutgoing

    @Composable
    private fun getUserThemedColor(lightPref: ScColorPref, darkPref: ScColorPref): Color? =
        (if (ElementTheme.isLightTheme) lightPref else darkPref).userColor()
}

// Element defaults to light compound colors, so follow that as fallback default for exposures as well
internal val LocalScExposures = staticCompositionLocalOf { elementLightScExposures }

fun getThemeExposures(darkTheme: Boolean, useElTheme: Boolean, useBlackTheme: Boolean) = when {
    useElTheme -> if (darkTheme) elementDarkScExposures else elementLightScExposures
    darkTheme -> if (useBlackTheme) scbExposures else scdExposures
    else -> sclExposures
}

@Composable
fun ScTheme(
    theme: Theme = if (isSystemInDarkTheme()) Theme.Dark else Theme.Light,
    applySystemBarsUpdate: Boolean = true,
    lightStatusBar: Boolean = !theme.isDark(),
    dynamicColor: Boolean = false, /* true to enable MaterialYou */
    useElTypography: Boolean = ScPrefs.EL_TYPOGRAPHY.value(),
    content: @Composable () -> Unit,
) {
    val darkTheme = theme.isDark()
    val typography = if (useElTypography) elTypography else scTypography
    val myFontName = ScPrefs.MY_FONT.value()
    val myFontVersion = ScPrefs.MY_FONT_FILE_VERSION.value()
    val context = LocalContext.current
    val myFont = remember(myFontName, myFontVersion) {
        when (myFontName) {
            "default" -> null
            // Falls back to the default font if there's no readable file
            "file" -> runCatching { FontFamily(Typeface.createFromFile(File(context.filesDir, "my_font"))) }.getOrNull()
            else -> FontFamily(Typeface.create(myFontName, Typeface.NORMAL))
        }
    }
    // ElTypographyTokens is what screens have been getting so far, so keep it as the default
    val typographyTokens = remember(myFont) { myFont?.let { ElTypographyTokens.withFont(it) } ?: ElTypographyTokens }
    val useElTheme = ScPrefs.EL_THEME.value()
    val useBlackTheme = ScPrefs.BLACK_THEME.value()

    // My own colors for the SchildiChat dark theme
    val myBackground = ScPrefs.MY_BACKGROUND.userColor()?.copy(alpha = 1f) ?: MyBackground
    val mySecondary = ScPrefs.MY_SECONDARY.userColor()?.copy(alpha = 1f) ?: MySecondary
    val myAccent = ScPrefs.MY_ACCENT.userColor()?.copy(alpha = 1f) ?: MyAccent
    val myText = ScPrefs.MY_TEXT.userColor()?.copy(alpha = 1f) ?: MyText
    val myColorScheme = remember(myBackground, mySecondary, myAccent, myText) {
        buildMyColorScheme(myBackground, mySecondary, myAccent, myText)
    }
    val dyn = if (darkTheme && !useElTheme && !useBlackTheme) myColorScheme else null

    val baseExposures = getThemeExposures(darkTheme, useElTheme, useBlackTheme)
    val themeExposures = if (dyn == null) baseExposures else baseExposures.copy(
        colorOnAccent = dyn.onPrimary,
        unreadBadgeColor = lerp(mySecondary, myAccent, 0.35f),
        appBarBg = dyn.surfaceContainer,
        spaceBarBg = dyn.surfaceContainer,
        composerBlockBg = dyn.surfaceContainerHigh,
        bubbleBgIncoming = dyn.surfaceContainerHigh,
        bubbleBgOutgoing = dyn.primaryContainer,
        unreadIndicatorLine = dyn.primary,
        mentionBg = dyn.primaryContainer,
        mentionFg = dyn.onPrimaryContainer,
        messageHighlightBg = dyn.primary.copy(alpha = 0.5f),
    )

    val darkCompound = when {
        useElTheme -> elColorsDark
        useBlackTheme -> scbSemanticColors
        dyn == null -> scdSemanticColors
        else -> scdSemanticColors.copy(
            bgCanvasDefault = dyn.surface,
            bgCanvasDefaultLevel1 = dyn.surfaceContainer,
            bgSubtlePrimary = dyn.surfaceContainerHigh,
            bgSubtleSecondary = dyn.surfaceContainer,
            bgSubtleSecondaryLevel0 = dyn.surface,
            bgActionPrimaryRest = dyn.primary,
            bgActionSecondaryRest = dyn.surface,
            bgActionSecondaryHovered = dyn.surfaceContainerHigh,
            bgActionSecondaryPressed = dyn.surfaceContainerHigh,
            textPrimary = dyn.onSurface,
            textSecondary = dyn.onSurfaceVariant,
            textActionAccent = dyn.primary,
            textOnSolidPrimary = dyn.onPrimary,
            iconOnSolidPrimary = dyn.onPrimary,
            iconAccentPrimary = dyn.primary,
            iconAccentTertiary = dyn.primary,
            bgAccentRest = dyn.primary,
            bgAccentSelected = dyn.primary,
            bgAccentHovered = dyn.primary,
            bgAccentPressed = dyn.primary,
            borderAccentPrimary = dyn.primary,
            borderAccentSubtle = dyn.primary,
        )
    }

    val currentExposures = remember {
        // EleLight is default
        elementLightScExposures.copy()
    }.apply { updateColorsFrom(themeExposures) }

    CompositionLocalProvider(
        LocalScExposures provides currentExposures
    ) {
        ElementTheme(
            theme = theme,
            applySystemBarsUpdate = applySystemBarsUpdate,
            lightStatusBar = lightStatusBar,
            dynamicColor = dynamicColor,
            compoundLight = if (useElTheme) elColorsLight else sclSemanticColors,
            compoundDark = darkCompound,
            materialColorsLight = if (useElTheme) elMaterialColorSchemeLight else sclMaterialColorScheme,
            materialColorsDark = dyn ?: if (useElTheme) elMaterialColorSchemeDark else if (useBlackTheme) scbMaterialColorScheme else scdMaterialColorScheme,
            typography = remember(typography, myFont) { myFont?.let { typography.withFont(it) } ?: typography },
            typographyTokens = typographyTokens,
            content = content,
        )
    }
}

/**
 * Can be used to force a composable in dark theme.
 * It will automatically change the system ui colors back to normal when leaving the composition.
 * (Copy of io.element.android.compound.theme.ForcedDarkElementTheme but using ScTheme)
 */
@Composable
fun ForcedDarkScTheme(
    lightStatusBar: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val wasDarkTheme = !ElementTheme.colors.isLight
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(Unit) {
        onDispose {
            activity?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(
                    lightScrim = colorScheme.background.toArgb(),
                    darkScrim = colorScheme.background.toArgb(),
                ),
                navigationBarStyle = if (wasDarkTheme) {
                    SystemBarStyle.dark(Color.Transparent.toArgb())
                } else {
                    SystemBarStyle.light(
                        scrim = Color.Transparent.toArgb(),
                        darkScrim = Color.Transparent.toArgb()
                    )
                }
            )
        }
    }
    ScTheme(theme = Theme.Dark, lightStatusBar = lightStatusBar, content = content)
}

// Calculate the color as if with alpha on white background
fun Color.fakeAlpha(alpha: Float) = Color(
    1f - alpha * (1f - red),
    1f - alpha * (1f - green),
    1f - alpha * (1f - blue),
    1f,
)

val ExposedTypographyTokens.scBubbleFont
    @Composable
    get() = if (ScPrefs.EL_TYPOGRAPHY.value()) fontBodyLgRegular else fontBodyMdRegular
val ExposedTypographyTokens.scBubbleSmallFont
    @Composable
    get() = if (ScPrefs.EL_TYPOGRAPHY.value()) fontBodyXsRegular else fontBodySmRegular
