package io.github.lumklar.sortrss.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color


// 预留基础配色，可按需扩展品牌色
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6200EE),
    secondary = Color(0xFF03DAC6)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFBB86FC),
    secondary = Color(0xFF03DAC6)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = false, // 后续可接入系统主题自动切换
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // 字体按平台提供：web 打包 Noto，jvm/android 使用系统字体
    val customTypography = Typography(
        displayLarge = MaterialTheme.typography.displayLarge.copy(fontFamily = appFontFamily()),
        displayMedium = MaterialTheme.typography.displayMedium.copy(fontFamily = appFontFamily()),
        displaySmall = MaterialTheme.typography.displaySmall.copy(fontFamily = appFontFamily()),
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = appFontFamily()),
        headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontFamily = appFontFamily()),
        headlineSmall = MaterialTheme.typography.headlineSmall.copy(fontFamily = appFontFamily()),
        titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = appFontFamily()),
        titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = appFontFamily()),
        titleSmall = MaterialTheme.typography.titleSmall.copy(fontFamily = appFontFamily()),
        labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = appFontFamily()),
        labelMedium = MaterialTheme.typography.labelMedium.copy(fontFamily = appFontFamily()),
        labelSmall = MaterialTheme.typography.labelSmall.copy(fontFamily = appFontFamily()),
        bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = appFontFamily()),
        bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = appFontFamily()),
        bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = appFontFamily())
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = customTypography,
        content = content
    )
}
