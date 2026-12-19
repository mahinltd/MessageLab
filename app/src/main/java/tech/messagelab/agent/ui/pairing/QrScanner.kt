package tech.messagelab.agent.ui.pairing

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import org.json.JSONObject
import tech.messagelab.agent.ui.theme.Indigo600
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun QrScannerView(
    isActive: Boolean,
    resetToken: Int,
    onCodeScanned: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    
    val analyzer = remember { QrCodeAnalyzer(onCodeScanned, onError) }

    LaunchedEffect(isActive) {
        analyzer.setActive(isActive)
    }

    LaunchedEffect(resetToken) {
        if (resetToken > 0) {
            analyzer.rearm()
        }
    }

    // Professional UI Animations
    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val lineOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "line"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val executor = ContextCompat.getMainExecutor(ctx)
                cameraProviderFuture.addListener(
                    {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        val imageAnalysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        imageAnalysis.setAnalyzer(executor, analyzer)

                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageAnalysis
                            )
                        } catch (_: Exception) {
                            onError("Camera initialization failed")
                        }
                    }, executor
                )
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val baseBoxSize = 250.dp.toPx()
            val boxSize = baseBoxSize * pulseScale
            val left = (width - boxSize) / 2
            val top = (height - boxSize) / 2
            
            // Scrim
            drawRect(
                color = Color.Black.copy(alpha = 0.6f),
                size = size
            )
            
            // Transparent cutout
            drawRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(boxSize, boxSize),
                blendMode = BlendMode.Clear
            )

            // Scanning Line
            val lineY = top + (boxSize * lineOffset)
            drawLine(
                color = Indigo600.copy(alpha = 0.8f),
                start = Offset(left + 8.dp.toPx(), lineY),
                end = Offset(left + (boxSize - 8.dp.toPx()), lineY),
                strokeWidth = 2.dp.toPx(),
            )

            // Corners
            val lineLen = 32.dp.toPx()
            val strokeWidth = 4.dp.toPx()
            
            // Top Left
            drawLine(Indigo600, Offset(left, top), Offset(left + lineLen, top), strokeWidth)
            drawLine(Indigo600, Offset(left, top), Offset(left, top + lineLen), strokeWidth)
            
            // Top Right
            drawLine(Indigo600, Offset(left + boxSize, top), Offset(left + (boxSize - lineLen), top), strokeWidth)
            drawLine(Indigo600, Offset(left + boxSize, top), Offset(left + boxSize, top + lineLen), strokeWidth)
            
            // Bottom Left
            drawLine(Indigo600, Offset(left, top + boxSize), Offset(left + lineLen, top + boxSize), strokeWidth)
            drawLine(Indigo600, Offset(left, top + boxSize), Offset(left, top + (boxSize - lineLen)), strokeWidth)
            
            // Bottom Right
            drawLine(Indigo600, Offset(left + boxSize, top + boxSize), Offset(left + (boxSize - lineLen), top + boxSize), strokeWidth)
            drawLine(Indigo600, Offset(left + boxSize, top + boxSize), Offset(left + boxSize, top + (boxSize - lineLen)), strokeWidth)
        }
    }
}

private class QrCodeAnalyzer(
    private val onCodeScanned: (String) -> Unit,
    private val onError: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val handled = AtomicBoolean(false)
    private val active = AtomicBoolean(true)

    fun setActive(isActive: Boolean) {
        active.set(isActive)
    }

    fun rearm() {
        handled.set(false)
        active.set(true)
    }

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        if (!active.get() || handled.get()) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val scanner = BarcodeScanning.getClient()
            
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (!active.get() || handled.get()) return@addOnSuccessListener
                    
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue ?: continue
                        try {
                            val json = JSONObject(rawValue)
                            val type = json.optString("type")
                            if (type == "MESSAGELAB_PAIRING") {
                                val code = json.optString("code")
                                val expiry = json.optLong("expiry", 0)
                                
                                if (expiry != 0L && System.currentTimeMillis() > expiry) {
                                    if (handled.compareAndSet(false, true)) {
                                        onError("Pairing code has expired")
                                        handled.set(false) // Allow re-scan after error? No, wait for user.
                                    }
                                    continue
                                }

                                if (code.length == 6) {
                                    if (handled.compareAndSet(false, true)) {
                                        active.set(false)
                                        Timber.d("Valid pairing QR detected")
                                        onCodeScanned(code)
                                    }
                                    break
                                }
                            } else {
                                // Incorrect type
                                if (handled.compareAndSet(false, true)) {
                                    onError("This QR code is not for Message Lab")
                                    // re-arm after 2 seconds automatically to avoid spam
                                    rearmDelayed()
                                }
                            }
                        } catch (_: Exception) {
                            // Non-JSON or parsing error - fail silently or show error
                        }
                    }
                }
                .addOnFailureListener {
                    // Fail silently or handle
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
    
    private fun rearmDelayed() {
        // Simple mechanism to allow another scan after a delay for invalid QRs
        Handler(Looper.getMainLooper()).postDelayed(
            {
                handled.set(false)
            },
            3000,
        )
    }
}
