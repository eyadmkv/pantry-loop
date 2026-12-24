package com.eyadmkv.pantryloop.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.ui.ScanUiState
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.theme.Spacing
import java.util.concurrent.Executors

/**
 * Scan a barcode, or type the number. Manual entry is always available, and every
 * failure state offers it. Barcode entry is a shortcut, never a requirement (DEC-020).
 */
@Composable
fun ScanScreen(
    state: ScanUiState,
    onLookup: (String) -> Unit,
    onReset: () -> Unit,
    onUseProduct: (name: String, barcode: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var manual by remember { mutableStateOf("") }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = iosTint(),
                )
            }
            Text(
                text = stringResource(R.string.scan_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        when (val current = state) {
            is ScanUiState.Found -> {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = current.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    current.brand?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = current.barcode,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(Spacing.lg))
                    Row {
                        Text(
                            text = stringResource(R.string.scan_use_product),
                            style = MaterialTheme.typography.bodyLarge,
                            color = iosTint(),
                            modifier = Modifier
                                .iosPressable { onUseProduct(current.name, current.barcode) }
                                .padding(vertical = 8.dp),
                        )
                        Spacer(Modifier.size(Spacing.sm))
                        TextButton(onClick = onReset) { Text(stringResource(R.string.scan_again)) }
                    }
                }
            }
            is ScanUiState.NotFound -> {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = stringResource(R.string.scan_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.size(Spacing.xs))
                    Text(
                        text = stringResource(R.string.scan_not_found_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(Spacing.md))
                    TextButton(onClick = onReset) { Text(stringResource(R.string.scan_again)) }
                }
            }
            is ScanUiState.Error -> {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = stringResource(R.string.scan_error),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.size(Spacing.xs))
                    Text(
                        text = stringResource(R.string.scan_error_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(Spacing.md))
                    TextButton(onClick = onReset) { Text(stringResource(R.string.scan_again)) }
                }
            }
            is ScanUiState.Looking -> {
                Row(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(Spacing.sm))
                    Text(stringResource(R.string.scan_looking))
                }
            }
            ScanUiState.Idle -> {
                if (!hasPermission) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(R.string.scan_permission_needed),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.size(Spacing.xs))
                        Text(
                            text = stringResource(R.string.scan_permission_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(Spacing.md))
                        Text(
                            text = stringResource(R.string.scan_grant),
                            style = MaterialTheme.typography.bodyLarge,
                            color = iosTint(),
                            modifier = Modifier
                                .iosPressable { permissionLauncher.launch(Manifest.permission.CAMERA) }
                                .padding(vertical = 8.dp),
                        )
                    }
                } else {
                    CameraPreview(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        onBarcode = { code -> onLookup(code) },
                    )
                    Text(
                        text = stringResource(R.string.scan_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    )
                }
            }
        }

        Spacer(Modifier.size(Spacing.lg))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = manual,
                onValueChange = { manual = it.filter { ch -> ch.isDigit() } },
                label = { Text(stringResource(R.string.scan_manual_hint)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = MaterialTheme.shapes.medium,
            )
            Spacer(Modifier.size(Spacing.sm))
            Text(
                text = stringResource(R.string.scan_lookup),
                style = MaterialTheme.typography.bodyLarge,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable {
                        val code = manual.trim()
                        if (code.isNotEmpty()) onLookup(code)
                    }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun CameraPreview(modifier: Modifier = Modifier, onBarcode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(
                        BarcodeFormat.EAN_13,
                        BarcodeFormat.EAN_8,
                        BarcodeFormat.UPC_A,
                        BarcodeFormat.UPC_E,
                        BarcodeFormat.CODE_128,
                    ),
                ),
            )
        }
    }
    var lastCode by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    LaunchedEffect(Unit) {
        val provider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analysis.setAnalyzer(executor) { proxy ->
            try {
                decode(proxy, reader)?.let { code ->
                    if (code != lastCode) {
                        lastCode = code
                        previewView.post { onBarcode(code) }
                    }
                }
            } finally {
                proxy.close()
            }
        }
        runCatching {
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun decode(proxy: ImageProxy, reader: MultiFormatReader): String? {
    val plane = proxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)
    val source = PlanarYUVLuminanceSource(
        data,
        proxy.width,
        proxy.height,
        0,
        0,
        proxy.width,
        proxy.height,
        false,
    )
    return runCatching {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    }.getOrNull()
}
