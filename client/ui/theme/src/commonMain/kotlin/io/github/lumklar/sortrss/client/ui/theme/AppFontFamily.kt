package io.github.lumklar.sortrss.client.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

/**
 * 应用正文字体。
 *
 * 只有 js/wasmJs 平台会打包 12MB 的 Noto 字体（浏览器缺少中文字体时必需）；
 * jvm/android/ios 使用系统字体，避免把同一份字体塞进所有产物。
 */
@Composable
internal expect fun appFontFamily(): FontFamily
