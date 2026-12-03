package com.onecam.sapphiren.ui

import android.app.Application
import androidx.camera.core.Preview
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import com.onecam.sapphiren.CaptureMode
import com.onecam.sapphiren.Lens
import com.onecam.sapphiren.camera.CameraController
import kotlinx.coroutines.flow.StateFlow

class CameraViewModel(app: Application) : AndroidViewModel(app) {

    private val controller = CameraController(app.applicationContext)

    val lens: StateFlow<Lens> = controller.lens
    val mode: StateFlow<CaptureMode> = controller.mode
    val zoom: StateFlow<Float> = controller.zoom
    val torchOn: StateFlow<Boolean> = controller.torchOn
    val isRecording: StateFlow<Boolean> = controller.isRecording
    val ready: StateFlow<Boolean> = controller.ready
    val lastSavePath: StateFlow<String?> = controller.lastSavePath

    private var bound: Boolean = false

    fun bind(owner: LifecycleOwner, provider: Preview.SurfaceProvider) {
        if (bound) return
        bound = true
        controller.bind(owner, provider)
    }

    fun rebind(owner: LifecycleOwner, provider: Preview.SurfaceProvider) {
        controller.release(owner)
        bound = false
        bind(owner, provider)
    }

    fun setLens(lens: Lens) = controller.setLens(lens)
    fun setMode(mode: CaptureMode) = controller.setMode(mode)
    fun zoomTo(ratio: Float) = controller.zoomTo(ratio)
    fun toggleTorch() = controller.toggleTorch()
    fun capturePhoto() = controller.capturePhoto()
    fun startRecording(withAudio: Boolean) = controller.startRecording(withAudio)
    fun stopRecording() = controller.stopRecording()

    fun release(owner: LifecycleOwner) {
        controller.release(owner)
        bound = false
    }
}
