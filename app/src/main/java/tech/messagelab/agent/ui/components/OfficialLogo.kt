package tech.messagelab.agent.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tech.messagelab.agent.R

@Composable
fun OfficialLogo(
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    @Suppress("UNUSED_PARAMETER") useRemote: Boolean = false // Forced local as per requirement
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.brand_logo_foreground),
            contentDescription = "MessageLab Logo",
            modifier = Modifier.size(size),
            contentScale = ContentScale.Fit
        )
    }
}
