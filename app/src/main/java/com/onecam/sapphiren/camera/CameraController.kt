package com.onecam.sapphiren.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.onecam.sapphiren.CaptureMode
import com.onecam.sapphiren.DeviceProfile
import com.onecam.sapphiren.Lens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Sapphiren camera controller.
 *
 * Wires CameraX use-cases against the HAL profile from [DeviceProfile] and
 * exposes observable state to the Compose layer.
 */
class CameraController(private val context: Context) {

    private val providerFuture = ProcessCameraProvider.getInstance(context)
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null

    private val _lens = MutableStateFlow(Lens.Back)
    val lens: StateFlow<Lens> = _lens.asStateFlow()

    private val _mode = MutableStateFlow(CaptureMode.Photo)
    val mode: StateFlow<CaptureMode> = _mode.asStateFlow()

    private val _zoom = MutableStateFlow(1f)
    val zoom: StateFlow<Float> = _zoom.asStateFlow()

    private val _maxZoom = MutableStateFlow(10f)
    val maxZoom: StateFlow<Float> = _maxZoom.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _lastSavePath = MutableStateFlow<String?>(null)
    val lastSavePath: StateFlow<String?> = _lastSavePath.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    fun setLens(lens: Lens) { _lens.value = lens }
    fun setMode(mode: CaptureMode) { _mode.value = mode }

    /** bindUseCases must be called from Compose once the surface provider exists. */
    fun bind(lifecycleOwner: LifecycleOwner, surfaceProvider: Preview.SurfaceProvider) {
        val provider = providerFuture.get()
        cameraProvider = provider
        provider.unbindAll()

        val selector = when (_lens.value) {
            Lens.Back -> DeviceProfile.backSelector()
            Lens.Front -> DeviceProfile.frontSelector()
            Lens.UltraWide -> DeviceProfile.ultraWideSelector()
        }

        val previewUseCase = DeviceProfile.buildPreview().apply {
            this.setSurfaceProvider(surfaceProvider)
        }

        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setTargetResolution(Size(4000, 3000))
            .setJpegQuality(100)
            .build()
        imageCapture = capture

        val useCases: MutableList<UseCase> = mutableListOf(previewUseCase, capture)
        // Recorder is added only for video modes so photo-only sessions skip EGL work.
        if (_mode.value == CaptureMode.Video || _mode.value == CaptureMode.SlowMo) {
            val qualitySelector = if (_mode.value == CaptureMode.SlowMo) {
                DeviceProfile.slowMoQualitySelector()
            } else {
                DeviceProfile.backQualitySelector()
            }
            val recorder = Recorder.Builder()
                .setQualitySelector(qualitySelector)
                .build()
            videoCapture = VideoCapture.withOutput(recorder)
            useCases.add(videoCapture!!)
        }

        try {
            camera = provider.bindToLifecycle(lifecycleOwner, selector, *useCases.toTypedArray())
            camera?.let { cam ->
                _zoom.value = cam.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                _maxZoom.value = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 10f
                _ready.value = true
                _torchOn.value = false
            }
        } catch (_: Throwable) {
            _ready.value = false
        }
    }

    fun zoomTo(ratio: Float) {
        val cam = camera ?: return
        val zs: ZoomState? = cam.cameraInfo.zoomState.value
        val max = zs?.maxZoomRatio ?: 1f
        val min = zs?.minZoomRatio ?: 1f
        cam.cameraControl.setZoomRatio(ratio.coerceIn(min, max))
        _zoom.value = ratio.coerceIn(min, max)
    }

    fun toggleTorch() {
        val cam = camera ?: return
        val enable = !_torchOn.value
        cam.cameraControl.enableTorch(enable)
        _torchOn.value = enable
    }

    fun capturePhoto() {
        val capture = imageCapture ?: return
        val name = "OneCam_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DCIM + "/OneCam")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            resolver, collection, values
        ).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    _lastSavePath.value = outputFileResults.savedUri?.toString()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val uri = outputFileResults.savedUri ?: return
                        val done = ContentValues().apply {
                            put(MediaStore.MediaColumns.IS_PENDING, 0)
                        }
                        resolver.update(uri, done, null, null)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    _lastSavePath.value = null
                }
            },
        )
    }

    @SuppressLint("MissingPermission")
    fun startRecording(withAudio: Boolean) {
        val video = videoCapture ?: return
        val hasAudio = withAudio && ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val targetDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "OneCam")
            .apply { mkdirs() }
        val file = File(targetDir, "OneCam_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(file).build()

        var pending = video.output.prepareRecording(context, outputOptions)
        if (hasAudio) pending = pending.withAudioEnabled()

        recording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            if (event is VideoRecordEvent.Start) _isRecording.value = true
            if (event is VideoRecordEvent.Finalize) {
                _isRecording.value = false
                _lastSavePath.value = event.outputResults.outputUri?.toString() ?: file.absolutePath
            }
        }
    }

    fun stopRecording() {
        recording?.stop()
        recording = null
        _isRecording.value = false
    }

    fun release(lifecycleOwner: LifecycleOwner) {
        stopRecording()
        cameraProvider?.unbindAll()
        camera = null
        imageCapture = null
        videoCapture = null
        _ready.value = false
    }
}
