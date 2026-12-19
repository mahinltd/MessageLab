package tech.messagelab.agent.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Logo(
    modifier: Modifier = Modifier,
    tileSize: Dp = 48.dp,
    showText: Boolean = true,
    fontSize: Int = 20,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OfficialLogo(size = tileSize)
        
        if (showText) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(style = SpanStyle(color = onSurfaceColor, fontWeight = FontWeight.Black)) {
                        append("Message")
                    }
                    withStyle(style = SpanStyle(color = primaryColor, fontWeight = FontWeight.Black)) {
                        append(" Lab")
                    }
                },
                fontSize = fontSize.sp,
                letterSpacing = (-0.5).sp
            )
        }
    }
}
