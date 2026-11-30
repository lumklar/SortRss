package io.github.lumklar.sortrss.app.ios

import androidx.compose.ui.window.ComposeUIViewController
import io.github.lumklar.sortrss.client.composer.CLIENT
import platform.UIKit.UIViewController

/**
 * Swift/UIKit 侧只需要这个函数即可拿到承载 Compose UI 的控制器。
 * Swift 调用形式：`IosAppKt.createSortRssViewController()`。
 */
fun createSortRssViewController(): UIViewController = ComposeUIViewController {
    CLIENT()
}
