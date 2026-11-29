package io.github.lumklar.sortrss.client.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// 预览链路的最小验证用例：
// - @Preview 注解来自 commonMain 的 ui-tooling-preview
// - 渲染依赖本模块根级 dependencies { androidRuntimeClasspath(uiTooling) }
// IDE 的 Preview 面板应能同时看到 Light / Dark 两套配色。
// 新增组件的预览照此写：@Preview + @Composable，函数保持 private。

@Preview(name = "Light", group = "Theme", showBackground = true)
@Composable
private fun AppThemeLightPreview() {
    AppTheme(darkTheme = false) {
        ThemePreviewContent()
    }
}

@Preview(name = "Dark", group = "Theme", showBackground = true)
@Composable
private fun AppThemeDarkPreview() {
    AppTheme(darkTheme = true) {
        ThemePreviewContent()
    }
}

@Composable
private fun ThemePreviewContent() {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "SortRSS",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "主题预览：中文与 ABC 123",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = {}, modifier = Modifier.padding(top = 16.dp)) {
            Text("Button")
        }
    }
}
