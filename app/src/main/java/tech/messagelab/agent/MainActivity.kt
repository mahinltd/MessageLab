package tech.messagelab.agent

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import dagger.hilt.android.AndroidEntryPoint
import tech.messagelab.agent.core.storage.SecurePrefs
import tech.messagelab.agent.service.GatewayServiceStarter
import tech.messagelab.agent.ui.navigation.AppNavigation
import tech.messagelab.agent.ui.navigation.Screen
import tech.messagelab.agent.ui.theme.MessageLabTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var securePrefs: SecurePrefs
    @Inject lateinit var serviceStarter: GatewayServiceStarter

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install System SplashScreen API
        installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        // Fully immersive edge-to-edge
        enableEdgeToEdge()
        
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Handle display cutout (notch) to use the entire screen area
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = 
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        // Determine Start Destination before setting content
        val isPaired = securePrefs.deviceToken != null
        val startDestination = if (isPaired) Screen.Home.route else Screen.Pairing.route

        // Start Gateway Service if needed
        if (isPaired && securePrefs.gatewayEnabled) {
            serviceStarter.startService()
        }

        setContent {
            MessageLabTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent, // Match system splash background (BrandBlue) to prevent flicker
                ) {
                    AppNavigation(startDestination = startDestination)
                }
            }
        }
    }
}
