package com.onecam.sapphiren.ui

import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.onecam.sapphiren.CaptureMode
import com.onecam.sapphiren.DeviceProfile
import com.onecam.sapphiren.Lens
import com.onecam.sapphiren.ui.theme.Glass
import com.onecam.sapphiren.ui.theme.GlassPalette

@Composable
fun CameraScreen(
    permissionsGranted: Boolean,
    onRequestPermissions: () -> Unit,
    viewModel: CameraViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val lens by viewModel.lens.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val zoom by viewModel.zoom.collectAsState()
    val torch by viewModel.torchOn.collectAsState()
    val recording by viewModel.isRecording.collectAsState()
    val ready by viewModel.ready.collectAsState()

    var palette by remember { mutableStateOf(GlassPalette.Amber) }
    val hasFlash = remember { DeviceProfile.hasFlash(context) }
    val rawSupported = remember { DeviceProfile.supportsRaw(context) }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(permissionsGranted) {
        if (permissionsGranted) {
            viewModel.bind(lifecycleOwner, previewView.surfaceProvider)
        }
    }

    LaunchedEffect(lens, mode) {
        if (permissionsGranted) {
            viewModel.rebind(lifecycleOwner, previewView.surfaceProvider)
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.release(lifecycleOwner) }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        if (!permissionsGranted) {
            PermissionPanel(onRequestPermissions)
        } else {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassChip(
                text = "sapphiren",
                selected = true,
                onClick = {},
                accent = palette.pill,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasFlash && lens != Lens.Front) {
                    GlassIconButton(active = torch) { viewModel.toggleTorch() }
                }
                GlassChip(
                    text = if (rawSupported) "RAW" else "RAW n/a",
                    selected = mode == CaptureMode.Raw,
                    onClick = {
                        viewModel.setMode(
                            if (mode == CaptureMode.Raw) CaptureMode.Photo else CaptureMode.Raw
                        )
                    },
                    accent = palette.pill,
                )
            }
        }

        // Zoom pills
        if (lens != Lens.UltraWide) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 190.dp)
                    .clip(RoundedCornerShape(Glass.cornerPill))
                    .background(Glass.Black45)
                    .border(1.dp, Glass.hairline, RoundedCornerShape(Glass.cornerPill))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(0.5f, 1f, 2f, 3f, 5f, 10f).forEach { value ->
                    ZoomDot(
                        label = if (value == 1f) "1x" else "${value.toInt()}x",
                        selected = zoom in (value - 0.15f)..(value + 0.15f),
                        accent = palette.pill,
                    ) {
                        if (value == 0.5f) {
                            viewModel.setLens(Lens.UltraWide)
                        } else {
                            viewModel.setLens(Lens.Back)
                            viewModel.zoomTo(value)
                        }
                    }
                }
            }
        }

        // Mode carousel
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 120.dp),
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
            ) {
                items(CaptureMode.entries.toList()) { entry ->
                    GlassChip(
                        text = entry.label,
                        selected = mode == entry,
                        onClick = { viewModel.setMode(entry) },
                        accent = palette.pill,
                    )
                }
            }
        }

        // Bottom control cluster
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassPalette.entries.forEach { p ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (palette == p) p.pill else Glass.Black25)
                            .border(1.dp, Glass.hairline, CircleShape)
                            .clickable { palette = p },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassIconText("⟲") {
                    viewModel.setLens(if (lens == Lens.Front) Lens.Back else Lens.Front)
                }

                ShutterButton(
                    recording = recording,
                    accent = palette.pill,
                    onClick = {
                        if (mode == CaptureMode.Video || mode == CaptureMode.SlowMo) {
                            if (recording) viewModel.stopRecording()
                            else viewModel.startRecording(withAudio = true)
                        } else {
                            viewModel.capturePhoto()
                        }
                    },
                )

                GlassIconText("◧") { /* gallery slot */ }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (ready) "${DeviceProfile.MODEL} · ${DeviceProfile.CODENAME}"
                else "Camera starting…",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ZoomDot(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (selected) accent else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun GlassIconButton(active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (active) Glass.White55 else Glass.Black45)
            .border(1.dp, Glass.hairline, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (active) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
            contentDescription = "torch",
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun GlassIconText(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Glass.Black45)
            .border(1.dp, Glass.hairline, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 22.sp)
    }
}

@Composable
private fun ShutterButton(recording: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(78.dp)
            .clip(CircleShape)
            .border(4.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            .padding(6.dp)
            .clip(CircleShape)
            .background(if (recording) Glass.AccentPink else accent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (recording) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White),
            )
        }
    }
}

@Composable
private fun PermissionPanel(onRequest: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(tint = Glass.Black60) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("OneCam", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Camera + microphone access is required to shoot photos and video.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(16.dp))
                GlassChip("Allow access", true, onRequest, accent = Glass.AccentAmber)
            }
        }
    }
}
