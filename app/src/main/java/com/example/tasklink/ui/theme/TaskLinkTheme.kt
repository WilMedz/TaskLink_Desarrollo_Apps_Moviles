package com.example.tasklink.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tasklink.R

private val TaskLinkTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

@Composable
fun TaskLinkTheme(
    content: @Composable () -> Unit
) {
    val baseColors = if (isSystemInDarkTheme()) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }

    val colors = baseColors.copy(
        primary = colorResource(R.color.primary),
        onPrimary = colorResource(R.color.on_primary),
        primaryContainer = colorResource(R.color.tl_primary_container),
        onPrimaryContainer = colorResource(R.color.tl_on_primary_container),

        secondary = colorResource(R.color.secondary),
        onSecondary = colorResource(R.color.background),
        secondaryContainer = colorResource(R.color.tl_secondary_container),
        onSecondaryContainer = colorResource(R.color.tl_on_secondary_container),

        background = colorResource(R.color.background),
        onBackground = colorResource(R.color.tl_on_surface),

        surface = colorResource(R.color.tl_surface),
        onSurface = colorResource(R.color.tl_on_surface),
        surfaceVariant = colorResource(R.color.tl_surface_variant),
        onSurfaceVariant = colorResource(R.color.tl_text_secondary),

        outline = colorResource(R.color.tl_outline),
        outlineVariant = colorResource(R.color.tl_outline_variant),

        error = colorResource(R.color.error),
        onError = colorResource(R.color.tl_on_error),
        errorContainer = colorResource(R.color.tl_error_container),
        onErrorContainer = colorResource(R.color.tl_on_error_container)
    )

    MaterialTheme(
        colorScheme = colors,
        typography = TaskLinkTypography,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(24.dp)
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background,
            contentColor = colors.onBackground
        ) {
            content()
        }
    }
}