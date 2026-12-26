package com.flashlight.app

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.lifecycleScope
import com.flashlight.app.ui.FlashlightScreen
import com.flashlight.app.ui.FlashlightUiState
import com.flashlight.app.ui.LightMode
import com.flashlight.app.ui.ScreenLightColor
import com.flashlight.app.ui.theme.FlashlightTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var controller: FlashlightController
    private var patternJob: Job? = null
    private var previousBrightness: Float = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

    private var uiState by mutableStateOf(FlashlightUiState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        controller = FlashlightController(this)
        uiState = FlashlightUiState(
            mode = if (controller.isTorchAvailable) LightMode.TORCH else LightMode.SCREEN,
            isTorchAvailable = controller.isTorchAvailable,
            supportsStrengthControl = controller.supportsStrengthControl,
            maxStrengthLevel = controller.maxStrengthLevel,
            strengthLevel = controller.defaultStrengthLevel
        )

        previousBrightness = window.attributes.screenBrightness

        controller.registerTorchCallback(
            onTorchChanged = { enabled ->
                // Ignore rapid updates caused by our own Strobe/SOS loop.
                if (patternJob?.isActive != true) {
                    if (uiState.mode == LightMode.TORCH) {
                        uiState = uiState.copy(
                            isActive = enabled,
                            isTorchLit = enabled,
                            error = if (enabled) null else uiState.error
                        )
                    } else {
                        uiState = uiState.copy(isTorchLit = enabled)
                    }
                }
            },
            onUnavailable = {
                if (patternJob?.isActive == true) {
                    stopPattern()
                }
                if (uiState.mode != LightMode.SCREEN) {
                    uiState = uiState.copy(
                        isActive = false,
                        isTorchLit = false,
                        error = FlashlightError.CAMERA_IN_USE
                    )
                }
            }
        )

        setContent {
            val view = LocalView.current
            FlashlightTheme {
                FlashlightScreen(
                    state = uiState,
                    onTogglePower = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        togglePower()
                    },
                    onSelectMode = { mode ->
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        selectMode(mode)
                    },
                    onStrengthChange = { level ->
                        updateStrength(level)
                    },
                    onStrobeSpeedChange = { hz ->
                        uiState = uiState.copy(strobeHz = hz.coerceIn(1, 10))
                    },
                    onSelectScreenColor = { color ->
                        uiState = uiState.copy(screenLightColor = color)
                    },
                    onCloseScreenLight = {
                        turnOffAll()
                    }
                )
            }
        }
    }

    private fun selectMode(newMode: LightMode) {
        if (newMode == uiState.mode) return
        val wasActive = uiState.isActive
        stopPattern()
        if (uiState.mode == LightMode.SCREEN) {
            setMaxScreenBrightness(false)
        }
        if (controller.isTorchAvailable) {
            controller.setTorch(false)
        }
        uiState = uiState.copy(
            mode = newMode,
            isActive = false,
            isTorchLit = false,
            activeSosIndex = -1,
            error = null
        )
        // If user switched directly to Screen mode while torch was on, turn it on seamlessly.
        if (wasActive && newMode == LightMode.SCREEN) {
            turnOnScreenLight()
        }
    }

    private fun togglePower() {
        if (uiState.isActive) {
            turnOffAll()
        } else {
            when (uiState.mode) {
                LightMode.TORCH -> turnOnTorchSteady()
                LightMode.STROBE -> startStrobe()
                LightMode.SOS -> startSos()
                LightMode.SCREEN -> turnOnScreenLight()
            }
        }
    }

    private fun turnOnTorchSteady() {
        val result = controller.setTorch(true, uiState.strengthLevel)
        result.onSuccess {
            uiState = uiState.copy(isActive = true, isTorchLit = true, error = null)
        }.onFailure { throwable ->
            val err = (throwable as? FlashlightException)?.error ?: FlashlightError.GENERIC
            uiState = uiState.copy(isActive = false, isTorchLit = false, error = err)
        }
    }

    private fun updateStrength(level: Int) {
        val clamped = level.coerceIn(1, controller.maxStrengthLevel)
        uiState = uiState.copy(strengthLevel = clamped)
        if (uiState.mode == LightMode.TORCH && uiState.isActive) {
            controller.setTorch(true, clamped).onFailure { throwable ->
                val err = (throwable as? FlashlightException)?.error ?: FlashlightError.GENERIC
                uiState = uiState.copy(error = err)
            }
        }
    }

    private fun startStrobe() {
        if (!controller.isTorchAvailable) {
            uiState = uiState.copy(error = FlashlightError.NO_FLASH)
            return
        }
        stopPattern()
        uiState = uiState.copy(isActive = true, error = null)
        patternJob = lifecycleScope.launch {
            var lit = false
            while (isActive) {
                lit = !lit
                val result = controller.setTorch(lit, uiState.strengthLevel)
                if (result.isFailure) {
                    val err = (result.exceptionOrNull() as? FlashlightException)?.error
                        ?: FlashlightError.GENERIC
                    uiState = uiState.copy(isActive = false, isTorchLit = false, error = err)
                    break
                }
                uiState = uiState.copy(isTorchLit = lit)
                val halfPeriodMs = (1000L / (uiState.strobeHz.coerceIn(1, 10) * 2)).coerceAtLeast(50L)
                delay(halfPeriodMs)
            }
        }
    }

    private fun startSos() {
        if (!controller.isTorchAvailable) {
            uiState = uiState.copy(error = FlashlightError.NO_FLASH)
            return
        }
        stopPattern()
        uiState = uiState.copy(isActive = true, error = null)
        patternJob = lifecycleScope.launch {
            while (isActive) {
                for (step in MorseSos.sequence) {
                    if (!isActive) break
                    val result = controller.setTorch(step.isTorchOn, uiState.strengthLevel)
                    if (result.isFailure) {
                        val err = (result.exceptionOrNull() as? FlashlightException)?.error
                            ?: FlashlightError.GENERIC
                        uiState = uiState.copy(
                            isActive = false,
                            isTorchLit = false,
                            activeSosIndex = -1,
                            error = err
                        )
                        return@launch
                    }
                    uiState = uiState.copy(
                        isTorchLit = step.isTorchOn,
                        activeSosIndex = step.symbolIndex
                    )
                    delay(step.durationMs)
                }
            }
        }
    }

    private fun turnOnScreenLight() {
        setMaxScreenBrightness(true)
        uiState = uiState.copy(isActive = true, isTorchLit = false, error = null)
    }

    private fun turnOffAll() {
        stopPattern()
        if (uiState.mode == LightMode.SCREEN) {
            setMaxScreenBrightness(false)
        }
        if (controller.isTorchAvailable) {
            controller.setTorch(false)
        }
        uiState = uiState.copy(
            isActive = false,
            isTorchLit = false,
            activeSosIndex = -1
        )
    }

    private fun stopPattern() {
        patternJob?.cancel()
        patternJob = null
    }

    private fun setMaxScreenBrightness(enable: Boolean) {
        val params = window.attributes
        if (enable) {
            previousBrightness = params.screenBrightness
            params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            params.screenBrightness = previousBrightness
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        window.attributes = params
    }

    override fun onDestroy() {
        stopPattern()
        setMaxScreenBrightness(false)
        if (isFinishing && controller.isTorchAvailable) {
            controller.setTorch(false)
        }
        controller.unregisterTorchCallback()
        super.onDestroy()
    }
}
