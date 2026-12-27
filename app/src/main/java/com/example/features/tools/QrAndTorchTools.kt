package com.example.features.tools

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.feedback.LocalFeedbackManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@Composable
internal fun QrScannerToolCard(
    title: String,
    modifier: Modifier = Modifier,
    barcodeMode: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val feedback = LocalFeedbackManager.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var scannerActive by remember { mutableStateOf(false) }
    var scannerTorchOn by remember { mutableStateOf(false) }
    var scannedValue by remember { mutableStateOf<String?>(null) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            scannerError = null
            scannerActive = true
        } else {
            scannerError = "Camera permission is required to scan QR codes and barcodes."
        }
    }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            kotlinx.coroutines.delay(1800L)
            copiedFeedback = false
        }
    }

    LiquidGlassCard(modifier = modifier.testTag("tool_qr_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        feedback.tap()
                        if (!hasCameraPermission) {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        } else {
                            scannerActive = !scannerActive
                            if (!scannerActive) {
                                scannerTorchOn = false
                                boundCamera = null
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("tools_qr_toggle_btn")
                ) {
                    Text(
                        when {
                            !hasCameraPermission -> "Grant Camera"
                            scannerActive -> "Stop"
                            barcodeMode -> "Scan Barcode"
                            else -> "Scan QR"
                        }
                    )
                }
            }

            if (scannerError != null) {
                Text(
                    text = scannerError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (scannerActive && hasCameraPermission) {
                val previewView = remember(context) {
                    PreviewView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                }

                DisposableEffect(lifecycleOwner, previewView) {
                    val cameraExecutor = Executors.newSingleThreadExecutor()
                    val scanner = BarcodeScanning.getClient()
                    var provider: ProcessCameraProvider? = null
                    val future = ProcessCameraProvider.getInstance(context)

                    future.addListener(
                        {
                            runCatching {
                                val camProvider = future.get()
                                provider = camProvider
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { imageAnalysis ->
                                        imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                            processBarcodeFrame(imageProxy, scanner) { raw ->
                                                if (raw != scannedValue) {
                                                    scannedValue = raw
                                                    feedback.confirm()
                                                }
                                            }
                                        }
                                    }

                                camProvider.unbindAll()
                                val camera = camProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                                boundCamera = camera
                                scannerError = null
                            }.onFailure { err ->
                                scannerError = err.localizedMessage ?: "Camera unavailable on this device."
                            }
                        },
                        ContextCompat.getMainExecutor(context)
                    )

                    onDispose {
                        runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                        boundCamera = null
                        runCatching { provider?.unbindAll() }
                        runCatching { scanner.close() }
                        cameraExecutor.shutdown()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Framing reticle overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(132.dp)
                            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                    )

                    if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                        IconButton(
                            onClick = {
                                val next = !scannerTorchOn
                                scannerTorchOn = next
                                boundCamera?.cameraControl?.enableTorch(next)
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (scannerTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                contentDescription = if (scannerTorchOn) "Turn off scanner flash" else "Turn on scanner flash",
                                tint = Color.White
                            )
                        }
                    }
                }
            } else if (!scannerActive && scannedValue == null && scannerError == null) {
                Text(
                    text = if (barcodeMode) {
                        "Point the camera at any product or code barcode (EAN, UPC, Code 128, QR) to decode it live."
                    } else {
                        "Point the camera at any QR code or barcode to decode URLs, text, or codes."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val detected = scannedValue
            if (!detected.isNullOrBlank()) {
                val isWebUrl = detected.startsWith("http://", ignoreCase = true) ||
                    detected.startsWith("https://", ignoreCase = true)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Detected Code",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = detected,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("tools_qr_result_text")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("QR Scan", detected))
                                copiedFeedback = true
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copiedFeedback) "Copied" else "Copy")
                        }
                        if (isWebUrl) {
                            Button(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(detected)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Link")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processBarcodeFrame(
    imageProxy: androidx.camera.core.ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    onDetected: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    scanner.process(inputImage)
        .addOnSuccessListener { barcodes ->
            val raw = barcodes.firstNotNullOfOrNull { it.rawValue?.takeIf { v -> v.isNotBlank() } }
            if (raw != null) {
                onDetected(raw)
            }
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

@Composable
internal fun TorchToolCard(
    title: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val feedback = LocalFeedbackManager.current
    val cameraManager = remember(context) {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }

    val backFlashCameraId = remember(cameraManager) {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    var isTorchOn by remember { mutableStateOf(false) }
    var torchError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(cameraManager, backFlashCameraId) {
        if (cameraManager != null && backFlashCameraId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val callback = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == backFlashCameraId) {
                        isTorchOn = enabled
                        torchError = null
                    }
                }

                override fun onTorchModeUnavailable(cameraId: String) {
                    if (cameraId == backFlashCameraId) {
                        isTorchOn = false
                    }
                }
            }
            val registered = runCatching {
                cameraManager.registerTorchCallback(callback, null)
            }.onFailure {
                torchError = "Torch status unavailable"
            }.isSuccess
            onDispose {
                if (registered) {
                    runCatching { cameraManager.unregisterTorchCallback(callback) }
                }
            }
        } else {
            onDispose {}
        }
    }

    LiquidGlassCard(
        highlightColor = if (isTorchOn) Color(0xFFFACC15) else null,
        modifier = modifier.testTag("tool_torch_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTorchOn) Color(0xFFFACC15).copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = null,
                        tint = if (isTorchOn) Color(0xFFFACC15) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = when {
                            backFlashCameraId == null -> "No camera flash hardware available"
                            torchError != null -> torchError!!
                            isTorchOn -> "Flashlight is ON"
                            else -> "Tap to turn rear flashlight on"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (torchError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    feedback.toggle()
                    val camId = backFlashCameraId
                    if (cameraManager != null && camId != null) {
                        runCatching {
                            cameraManager.setTorchMode(camId, !isTorchOn)
                            isTorchOn = !isTorchOn
                            torchError = null
                        }.onFailure { err ->
                            torchError = err.localizedMessage ?: "Flash in use by another app."
                        }
                    }
                },
                enabled = backFlashCameraId != null,
                colors = if (isTorchOn) {
                    ButtonDefaults.buttonColors(containerColor = Color(0xFFEAB308), contentColor = Color.Black)
                } else {
                    ButtonDefaults.buttonColors()
                },
                shape = CircleShape,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tools_torch_toggle_btn")
            ) {
                Text(if (isTorchOn) "Turn Off" else "Turn On", fontWeight = FontWeight.Bold)
            }
        }
    }
}
