package io.github.lumklar.sortrss.client.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.github.lumklar.theme.generated.resources.Res
import com.github.lumklar.theme.generated.resources.noto
import org.jetbrains.compose.resources.Font

@Composable
internal actual fun appFontFamily(): FontFamily = FontFamily(
    Font(Res.font.noto, FontWeight.Normal)
)
