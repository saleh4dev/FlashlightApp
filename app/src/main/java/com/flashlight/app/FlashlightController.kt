package com.flashlight.app

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper

enum class FlashlightError {
    NO_FLASH,
    CAMERA_IN_USE,
    GENERIC
}

class FlashlightException(val error: FlashlightError, cause: Throwable? = null) :
    Exception(error.name, cause)

/**
 * Wraps Android's Camera2 torch APIs (API 23+), including optional multi-level
 * brightness control on Android 13+ (API 33+) and external state callbacks.
 */
class FlashlightController(context: Context) {

    private val cameraManager =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())

    val cameraId: String? = findFlashCameraId()
    val isTorchAvailable: Boolean = cameraId != null

    val maxStrengthLevel: Int = readMaxStrengthLevel()
    val defaultStrengthLevel: Int = readDefaultStrengthLevel()
    val supportsStrengthControl: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrengthLevel > 1

    private var activeCallback: CameraManager.TorchCallback? = null

    private fun findFlashCameraId(): String? {
        return try {
            var fallbackId: String? = null
            for (id in cameraManager.cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallbackId == null) {
                    fallbackId = id
                }
            }
            fallbackId
        } catch (_: CameraAccessException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private fun readMaxStrengthLevel(): Int {
        val id = cameraId ?: return 1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
            } catch (_: Exception) {
                1
            }
        } else {
            1
        }
    }

    private fun readDefaultStrengthLevel(): Int {
        val id = cameraId ?: return 1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: maxStrengthLevel
            } catch (_: Exception) {
                maxStrengthLevel
            }
        } else {
            1
        }
    }

    /**
     * Turns the flashlight torch on or off. On Android 13+, applies [strengthLevel]
     * when the device supports multiple brightness levels.
     */
    fun setTorch(enabled: Boolean, strengthLevel: Int? = null): Result<Unit> {
        val id = cameraId ?: return Result.failure(FlashlightException(FlashlightError.NO_FLASH))
        return try {
            if (enabled && supportsStrengthControl && strengthLevel != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                val clamped = strengthLevel.coerceIn(1, maxStrengthLevel)
                cameraManager.turnOnTorchWithStrengthLevel(id, clamped)
            } else {
                cameraManager.setTorchMode(id, enabled)
            }
            Result.success(Unit)
        } catch (e: CameraAccessException) {
            val err = when (e.reason) {
                CameraAccessException.CAMERA_IN_USE,
                CameraAccessException.MAX_CAMERAS_IN_USE -> FlashlightError.CAMERA_IN_USE
                else -> FlashlightError.GENERIC
            }
            Result.failure(FlashlightException(err, e))
        } catch (e: IllegalArgumentException) {
            Result.failure(FlashlightException(FlashlightError.NO_FLASH, e))
        } catch (e: Exception) {
            Result.failure(FlashlightException(FlashlightError.GENERIC, e))
        }
    }

    /**
     * Registers a callback so UI stays in sync if the torch is toggled externally
     * (e.g., from the system Quick Settings tile) or becomes unavailable.
     */
    fun registerTorchCallback(
        onTorchChanged: (Boolean) -> Unit,
        onUnavailable: () -> Unit
    ) {
        val targetId = cameraId ?: return
        unregisterTorchCallback()
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == targetId) {
                    onTorchChanged(enabled)
                }
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == targetId) {
                    onUnavailable()
                }
            }
        }
        activeCallback = callback
        try {
            cameraManager.registerTorchCallback(callback, mainHandler)
        } catch (_: Exception) {
            activeCallback = null
        }
    }

    fun unregisterTorchCallback() {
        activeCallback?.let {
            try {
                cameraManager.unregisterTorchCallback(it)
            } catch (_: Exception) {
                // Ignore if already unregistered or system service unavailable.
            }
        }
        activeCallback = null
    }
}
