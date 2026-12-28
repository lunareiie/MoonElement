package chat.schildi.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import io.element.android.compound.tokens.sc.ExposedTypographyTokens

internal fun Typography.withFont(font: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = font),
    displayMedium = displayMedium.copy(fontFamily = font),
    displaySmall = displaySmall.copy(fontFamily = font),
    headlineLarge = headlineLarge.copy(fontFamily = font),
    headlineMedium = headlineMedium.copy(fontFamily = font),
    headlineSmall = headlineSmall.copy(fontFamily = font),
    titleLarge = titleLarge.copy(fontFamily = font),
    titleMedium = titleMedium.copy(fontFamily = font),
    titleSmall = titleSmall.copy(fontFamily = font),
    bodyLarge = bodyLarge.copy(fontFamily = font),
    bodyMedium = bodyMedium.copy(fontFamily = font),
    bodySmall = bodySmall.copy(fontFamily = font),
    labelLarge = labelLarge.copy(fontFamily = font),
    labelMedium = labelMedium.copy(fontFamily = font),
    labelSmall = labelSmall.copy(fontFamily = font),
)

internal fun ExposedTypographyTokens.withFont(font: FontFamily): ExposedTypographyTokens {
    val base = this
    return object : ExposedTypographyTokens {
        override val fontBodyLgMedium = base.fontBodyLgMedium.copy(fontFamily = font)
        override val fontBodyLgRegular = base.fontBodyLgRegular.copy(fontFamily = font)
        override val fontBodyMdMedium = base.fontBodyMdMedium.copy(fontFamily = font)
        override val fontBodyMdRegular = base.fontBodyMdRegular.copy(fontFamily = font)
        override val fontBodySmMedium = base.fontBodySmMedium.copy(fontFamily = font)
        override val fontBodySmRegular = base.fontBodySmRegular.copy(fontFamily = font)
        override val fontBodyXsMedium = base.fontBodyXsMedium.copy(fontFamily = font)
        override val fontBodyXsRegular = base.fontBodyXsRegular.copy(fontFamily = font)
        override val fontHeadingLgBold = base.fontHeadingLgBold.copy(fontFamily = font)
        override val fontHeadingLgRegular = base.fontHeadingLgRegular.copy(fontFamily = font)
        override val fontHeadingMdBold = base.fontHeadingMdBold.copy(fontFamily = font)
        override val fontHeadingMdRegular = base.fontHeadingMdRegular.copy(fontFamily = font)
        override val fontHeadingSmMedium = base.fontHeadingSmMedium.copy(fontFamily = font)
        override val fontHeadingSmRegular = base.fontHeadingSmRegular.copy(fontFamily = font)
        override val fontHeadingXlBold = base.fontHeadingXlBold.copy(fontFamily = font)
        override val fontHeadingXlRegular = base.fontHeadingXlRegular.copy(fontFamily = font)
    }
}
