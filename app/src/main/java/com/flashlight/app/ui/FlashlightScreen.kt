package com.flashlight.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flashlight.app.FlashlightError
import com.flashlight.app.R
import com.flashlight.app.ui.theme.BackgroundDark
import com.flashlight.app.ui.theme.BorderSubtle
import com.flashlight.app.ui.theme.SosRed
import com.flashlight.app.ui.theme.SurfaceDark
import com.flashlight.app.ui.theme.SurfaceElevated
import com.flashlight.app.ui.theme.TextPrimary
import com.flashlight.app.ui.theme.TextSecondary
import com.flashlight.app.ui.theme.TorchAmber
import com.flashlight.app.ui.theme.TorchAmberBright
import com.flashlight.app.ui.theme.TorchAmberDeep
import kotlin.math.roundToInt

enum class LightMode {
    TORCH,
    STROBE,
    SOS,
    SCREEN
}

enum class ScreenLightColor(val color: Color, val labelRes: Int) {
    WHITE(Color(0xFFFFFFFF), R.string.screen_color_white),
    WARM(Color(0xFFFFE4B5), R.string.screen_color_warm),
    RED(Color(0xFFFF3B30), R.string.screen_color_red)
}

data class FlashlightUiState(
    val mode: LightMode = LightMode.TORCH,
    val isActive: Boolean = false,
    val isTorchLit: Boolean = false,
    val isTorchAvailable: Boolean = true,
    val supportsStrengthControl: Boolean = false,
    val maxStrengthLevel: Int = 1,
    val strengthLevel: Int = 1,
    val strobeHz: Int = 5,
    val activeSosIndex: Int = -1,
    val screenLightColor: ScreenLightColor = ScreenLightColor.WHITE,
    val error: FlashlightError? = null
)

@Composable
fun FlashlightScreen(
    state: FlashlightUiState,
    onTogglePower: () -> Unit,
    onSelectMode: (LightMode) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onStrobeSpeedChange: (Int) -> Unit,
    onSelectScreenColor: (ScreenLightColor) -> Unit,
    onCloseScreenLight: () -> Unit
) {
    val accentColor by animateColorAsState(
        targetValue = when {
            state.mode == LightMode.SOS && state.isActive -> SosRed
            state.isTorchLit || state.isActive -> TorchAmber
            else -> TextSecondary
        },
        animationSpec = tween(220),
        label = "accentColor"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (state.isTorchLit) Color(0xFF1A160B) else Color(0xFF121620),
                        BackgroundDark,
                        BackgroundDark
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HeaderSection(state = state, accentColor = accentColor)

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedVisibility(
                visible = state.error != null || !state.isTorchAvailable,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val messageRes = when {
                    !state.isTorchAvailable || state.error == FlashlightError.NO_FLASH ->
                        R.string.error_no_flash
                    state.error == FlashlightError.CAMERA_IN_USE ->
                        R.string.error_camera_in_use
                    else -> R.string.error_generic
                }
                ErrorBanner(message = stringResource(messageRes))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PowerButton(
                        isOn = state.isActive,
                        isLit = state.isTorchLit,
                        isSos = state.mode == LightMode.SOS,
                        enabled = state.isTorchAvailable || state.mode == LightMode.SCREEN,
                        onClick = onTogglePower
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = stringResource(
                            if (state.isActive) R.string.power_off_hint else R.string.power_on_hint
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Dynamic control panel depending on active mode
            ControlPanel(
                state = state,
                onStrengthChange = onStrengthChange,
                onStrobeSpeedChange = onStrobeSpeedChange
            )

            Spacer(modifier = Modifier.height(20.dp))

            ModeSelector(
                selectedMode = state.mode,
                onSelectMode = onSelectMode
            )
        }

        // Full-screen Screen Light overlay
        AnimatedVisibility(
            visible = state.mode == LightMode.SCREEN && state.isActive,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150))
        ) {
            BackHandler(onBack = onCloseScreenLight)
            ScreenLightOverlay(
                selectedColor = state.screenLightColor,
                onSelectColor = onSelectScreenColor,
                onClose = onCloseScreenLight
            )
        }
    }
}

@Composable
private fun HeaderSection(state: FlashlightUiState, accentColor: Color) {
    val statusText = when {
        !state.isTorchAvailable && state.mode != LightMode.SCREEN ->
            stringResource(R.string.status_no_flash)
        state.mode == LightMode.SOS && state.isActive ->
            stringResource(R.string.status_sos)
        state.mode == LightMode.STROBE && state.isActive ->
            stringResource(R.string.status_strobe)
        state.isActive -> stringResource(R.string.status_on)
        else -> stringResource(R.string.status_off)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(SurfaceDark)
                .border(1.dp, if (state.isActive) accentColor.copy(alpha = 0.55f) else BorderSubtle, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (state.isActive) accentColor else Color(0xFF4B5568))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (state.isActive) accentColor else TextSecondary
            )
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SosRed.copy(alpha = 0.14f)
    ) {
        Text(
            text = message,
            color = Color(0xFFFFB4B4),
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .border(1.dp, SosRed.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun PowerButton(
    isOn: Boolean,
    isLit: Boolean,
    isSos: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val activeColor = if (isSos) SosRed else TorchAmber
    val activeBright = if (isSos) Color(0xFFFF8A80) else TorchAmberBright
    val activeDeep = if (isSos) Color(0xFFD50000) else TorchAmberDeep

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (isOn) 1.03f else 1f,
        animationSpec = tween(220),
        label = "buttonScale"
    )

    val iconColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0xFF4A5263)
            isLit -> Color(0xFF1A1407)
            isOn -> activeBright
            else -> TextPrimary
        },
        animationSpec = tween(160),
        label = "iconColor"
    )

    val cdPower = stringResource(R.string.cd_power_button)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(260.dp)
    ) {
        // Outer radial glow halo when active
        Canvas(
            modifier = Modifier
                .size(260.dp)
                .scale(if (isLit) pulseScale else 1f)
        ) {
            if (isOn) {
                val glowAlpha = if (isLit) 0.40f else 0.16f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeColor.copy(alpha = glowAlpha),
                            activeColor.copy(alpha = glowAlpha * 0.3f),
                            Color.Transparent
                        ),
                        radius = size.minDimension / 2f
                    )
                )
            }
            // Subtle outer ring
            drawCircle(
                color = if (isOn) activeColor.copy(alpha = 0.45f) else BorderSubtle,
                radius = (size.minDimension / 2f) * 0.78f,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Main circular button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(168.dp)
                .scale(buttonScale)
                .clip(CircleShape)
                .background(
                    if (isLit) {
                        Brush.radialGradient(
                            colors = listOf(activeBright, activeColor, activeDeep),
                            center = Offset.Unspecified
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(SurfaceElevated, SurfaceDark)
                        )
                    }
                )
                .border(
                    width = if (isOn) 3.dp else 1.5.dp,
                    color = if (isOn) activeBright.copy(alpha = 0.85f) else BorderSubtle,
                    shape = CircleShape
                )
                .semantics { contentDescription = cdPower }
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            PowerSymbol(
                color = iconColor,
                modifier = Modifier.size(64.dp)
            )
        }
    }
}

@Composable
private fun PowerSymbol(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        val inset = size.minDimension * 0.14f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(inset, inset + size.height * 0.04f),
            size = arcSize,
            style = stroke
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2f, size.height * 0.06f),
            end = Offset(size.width / 2f, size.height * 0.44f),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ControlPanel(
    state: FlashlightUiState,
    onStrengthChange: (Int) -> Unit,
    onStrobeSpeedChange: (Int) -> Unit
) {
    when (state.mode) {
        LightMode.TORCH -> {
            if (state.supportsStrengthControl) {
                ControlCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.brightness_label),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${(state.strengthLevel * 100f / state.maxStrengthLevel).roundToInt()}%",
                            color = TorchAmber,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = state.strengthLevel.toFloat(),
                        onValueChange = { onStrengthChange(it.roundToInt()) },
                        valueRange = 1f..state.maxStrengthLevel.toFloat(),
                        steps = (state.maxStrengthLevel - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = TorchAmber,
                            activeTrackColor = TorchAmber,
                            inactiveTrackColor = BorderSubtle
                        )
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }

        LightMode.STROBE -> {
            ControlCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.strobe_speed_label),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.strobe_speed_value, state.strobeHz),
                        color = TorchAmber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = state.strobeHz.toFloat(),
                    onValueChange = { onStrobeSpeedChange(it.roundToInt()) },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = TorchAmber,
                        activeTrackColor = TorchAmber,
                        inactiveTrackColor = BorderSubtle
                    )
                )
            }
        }

        LightMode.SOS -> {
            ControlCard {
                Text(
                    text = stringResource(R.string.sos_description),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(9) { index ->
                        val isDash = index in 3..5
                        val isHighlighted = state.isActive && state.activeSosIndex == index && state.isTorchLit
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(10.dp)
                                .width(if (isDash) 26.dp else 10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (isHighlighted) SosRed
                                    else if (state.isActive && state.activeSosIndex == index) SosRed.copy(alpha = 0.35f)
                                    else BorderSubtle
                                )
                        )
                        if (index == 2 || index == 5) {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                }
            }
        }

        LightMode.SCREEN -> {
            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

@Composable
private fun ControlCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        content()
    }
}

@Composable
private fun ModeSelector(
    selectedMode: LightMode,
    onSelectMode: (LightMode) -> Unit
) {
    val items = listOf(
        LightMode.TORCH to R.string.mode_torch,
        LightMode.STROBE to R.string.mode_strobe,
        LightMode.SOS to R.string.mode_sos,
        LightMode.SCREEN to R.string.mode_screen
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { (mode, labelRes) ->
            val selected = mode == selectedMode
            val bg by animateColorAsState(
                targetValue = if (selected) {
                    if (mode == LightMode.SOS) SosRed.copy(alpha = 0.22f) else TorchAmber.copy(alpha = 0.18f)
                } else Color.Transparent,
                label = "modeBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) {
                    if (mode == LightMode.SOS) SosRed else TorchAmber
                } else TextSecondary,
                label = "modeFg"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(bg)
                    .clickable { onSelectMode(mode) }
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = fg,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ScreenLightOverlay(
    selectedColor: ScreenLightColor,
    onSelectColor: (ScreenLightColor) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(selectedColor.color)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScreenLightColor.entries.forEach { option ->
                    val isSelected = option == selectedColor
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(option.color)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) TorchAmber else Color.Black.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(option) }
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = stringResource(R.string.close_screen_light),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.screen_light_hint),
                color = Color.Black.copy(alpha = 0.65f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
