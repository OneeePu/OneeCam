package com.onecam.sapphiren

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Size
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector

/**
 * Device profile for Xiaomi Redmi Note 13 4G NFC (codename: sapphiren).
 *
 * All values derived from the camera HAL dump (OneeCam.txt):
 *  - legacy/0 : back main  4000x3000, f/1.7, 5.31mm, flash
 *  - legacy/1 : front      2304x1728, f/2.4, no flash
 *  - legacy/2 : back ultra 3264x2448, f/2.2, 1.65mm
 *  - legacy/3..6 : back aux (macro / depth / aux)
 *
 * HAL limits honoured here:
 *  - android.control.availableHighSpeedVideoConfigurations:
 *      1280x720 30-120, 720x480 30-120, 640x480 30-120
 *  - android.scaler.availableMaxDigitalZoom = 10.0, cropping CENTER_ONLY
 *  - RAW + MANUAL_SENSOR + BURST_CAPTURE + PER_FRAME_CONTROL on 0/1/2
 *  - xiaomi.capabilities.isNightYuvReprocSupported = 1
 */
object DeviceProfile {

    const val CODENAME = "sapphiren"
    const val MODEL = "Redmi Note 13 4G NFC"

    const val ID_BACK_MAIN = "0"
    const val ID_FRONT = "1"
    const val ID_BACK_ULTRA = "2"

    val backMainSizes = listOf(
        Size(4000, 3000), Size(4000, 2256), Size(4000, 1800),
        Size(3264, 2448), Size(2304, 1728), Size(1920, 1080),
    )
    val frontSizes = listOf(
        Size(2304, 1728), Size(1920, 1080), Size(1600, 1200), Size(1280, 720),
    )

    val backHighSpeedFps = mapOf(
        Size(1280, 720) to intArrayOf(30, 120),
        Size(720, 480) to intArrayOf(30, 120),
        Size(640, 480) to intArrayOf(30, 120),
    )

    fun deviceTag(): String = android.os.Build.DEVICE + " " + android.os.Build.MODEL

    fun isTargetDevice(): Boolean = deviceTag().contains(CODENAME, true)

    fun defaultResolutionSelector(): ResolutionSelector =
        ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(4000, 3000),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                )
            )
            .build()

    fun backSelector(): CameraSelector =
        CameraSelector.Builder()
            .addCameraFilter { infos ->
                infos.filter { Camera2CameraInfo.from(it).cameraId == ID_BACK_MAIN }
                    .ifEmpty { infos.filter { matchesLens(it, CameraCharacteristics.LENS_FACING_BACK) } }
            }
            .build()

    fun frontSelector(): CameraSelector =
        CameraSelector.Builder()
            .addCameraFilter { infos ->
                infos.filter { Camera2CameraInfo.from(it).cameraId == ID_FRONT }
                    .ifEmpty { infos.filter { matchesLens(it, CameraCharacteristics.LENS_FACING_FRONT) } }
            }
            .build()

    fun ultraWideSelector(): CameraSelector =
        CameraSelector.Builder()
            .addCameraFilter { infos ->
                infos.filter { Camera2CameraInfo.from(it).cameraId == ID_BACK_ULTRA }
                    .ifEmpty { infos.filter { matchesLens(it, CameraCharacteristics.LENS_FACING_BACK) } }
            }
            .build()

    private fun matchesLens(info: CameraInfo, lens: Int): Boolean = try {
        Camera2CameraInfo.from(info)
            .getCameraCharacteristic(CameraCharacteristics.LENS_FACING) == lens
    } catch (_: Throwable) {
        false
    }

    private fun qualitySelector(qualities: List<Quality>, fallback: FallbackStrategy): QualitySelector =
        QualitySelector.fromOrderedList(qualities, fallback)

    fun backQualitySelector(): QualitySelector =
        qualitySelector(
            listOf(Quality.UHD, Quality.FHD, Quality.HD, Quality.SD),
            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD),
        )

    fun slowMoQualitySelector(): QualitySelector =
        QualitySelector.from(Quality.HD, FallbackStrategy.higherQualityThan(Quality.HD))

    fun hasFlash(context: Context): Boolean = try {
        val cm = context.getSystemService(CameraManager::class.java)
        cm.getCameraCharacteristics(ID_BACK_MAIN)[CameraCharacteristics.FLASH_INFO_AVAILABLE] ?: false
    } catch (_: Throwable) {
        false
    }

    fun supportsRaw(context: Context): Boolean = try {
        val cm = context.getSystemService(CameraManager::class.java)
        val caps = cm.getCameraCharacteristics(ID_BACK_MAIN)[
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
        ] ?: IntArray(0)
        caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
    } catch (_: Throwable) {
        false
    }

    fun buildPreview(): Preview =
        Preview.Builder()
            .setResolutionSelector(defaultResolutionSelector())
            .build()

    fun maxZoom(context: Context): Float = try {
        val cm = context.getSystemService(CameraManager::class.java)
        cm.getCameraCharacteristics(ID_BACK_MAIN)[CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM] ?: 1f
    } catch (_: Throwable) {
        1f
    }
}
