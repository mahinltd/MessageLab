package tech.messagelab.agent.core.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class WindowSize { Compact, Medium, Expanded }

@Composable
fun rememberWindowSize(): WindowSize {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp
    
    return when {
        screenWidth < 600 -> WindowSize.Compact
        screenWidth < 840 -> WindowSize.Medium
        else -> WindowSize.Expanded
    }
}
