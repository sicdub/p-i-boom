package com.sicdub.piboom.ui.bookmarklets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sicdub.piboom.ui.icons.BookmarkletIconCatalog
import com.sicdub.piboom.ui.icons.PaletteColorOption
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import android.graphics.Color as AndroidColor

@Composable
fun BookmarkletColorPickerSection(
    selectedColor: Color,
    onColorSelected: (color: Color, paletteKey: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialHsv = remember {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var wheelExpanded by remember { mutableStateOf(false) }

    // Keep HSV in sync when selectedColor changes externally (e.g. swatch tap),
    // while preserving the last non-degenerate hue when going through black/white/gray.
    LaunchedEffect(selectedColor) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(selectedColor.toArgb(), hsv)
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) {
            hue = hsv[0]
        }
        if (hsv[2] > 0.001f) {
            saturation = hsv[1]
        }
        value = hsv[2]
    }

    val selectedHex = BookmarkletIconCatalog.toHexString(selectedColor)
    val red = (selectedColor.red * 255f).roundToInt().coerceIn(0, 255)
    val green = (selectedColor.green * 255f).roundToInt().coerceIn(0, 255)
    val blue = (selectedColor.blue * 255f).roundToInt().coerceIn(0, 255)

    fun updateFromHsv(h: Float, s: Float, v: Float) {
        hue = ((h % 360f) + 360f) % 360f
        saturation = s.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        onColorSelected(Color(argb), null)
    }

    fun updateFromRgb(r: Int, g: Int, b: Int) {
        val clampedR = r.coerceIn(0, 255)
        val clampedG = g.coerceIn(0, 255)
        val clampedB = b.coerceIn(0, 255)
        val c = Color(clampedR, clampedG, clampedB)
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(c.toArgb(), hsv)
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) {
            hue = hsv[0]
        }
        if (hsv[2] > 0.001f) {
            saturation = hsv[1]
        }
        value = hsv[2]
        onColorSelected(c, null)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Farbe",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(selectedColor)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = selectedHex,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Quick Palette 1: Vivid Rainbow
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Rainbow",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ColorSwatchRow(
                options = BookmarkletIconCatalog.rainbowPalette,
                selectedHex = selectedHex,
                onPick = { opt -> onColorSelected(opt.color, opt.key) }
            )
        }

        // Quick Palette 2: Pastel Rainbow
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Pastel Rainbow",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ColorSwatchRow(
                options = BookmarkletIconCatalog.pastelRainbowPalette,
                selectedHex = selectedHex,
                onPick = { opt -> onColorSelected(opt.color, opt.key) }
            )
        }

        // Expandable Photoshop-style HSV Color Wheel + RGB Sliders
        Surface(
            onClick = { wheelExpanded = !wheelExpanded },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Farbrad & RGB-Regler (Eigene Farbe)",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (wheelExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null
                )
            }
        }

        if (wheelExpanded) {
            val fullBrightnessColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HsvColorWheel(
                        hue = hue,
                        saturation = saturation,
                        brightness = value,
                        onHueSaturationChange = { h, s -> updateFromHsv(h, s, value.coerceAtLeast(0.05f)) },
                        modifier = Modifier.size(196.dp)
                    )

                    // Brightness / Value slider with color gradient + tappable number
                    RgbChannelSlider(
                        label = "Hell",
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        valueInt = (value * 100f).roundToInt(),
                        maxInt = 100,
                        startColor = Color.Black,
                        endColor = fullBrightnessColor,
                        thumbColor = selectedColor,
                        onValueChange = { pct -> updateFromHsv(hue, saturation, pct / 100f) }
                    )

                    // Individual RGB Sliders with live color gradients + tappable number input
                    RgbChannelSlider(
                        label = "R",
                        labelColor = Color(0xFFEF4444),
                        valueInt = red,
                        maxInt = 255,
                        startColor = Color(0, green, blue),
                        endColor = Color(255, green, blue),
                        thumbColor = selectedColor,
                        onValueChange = { r -> updateFromRgb(r, green, blue) }
                    )
                    RgbChannelSlider(
                        label = "G",
                        labelColor = Color(0xFF16A34A),
                        valueInt = green,
                        maxInt = 255,
                        startColor = Color(red, 0, blue),
                        endColor = Color(red, 255, blue),
                        thumbColor = selectedColor,
                        onValueChange = { g -> updateFromRgb(red, g, blue) }
                    )
                    RgbChannelSlider(
                        label = "B",
                        labelColor = Color(0xFF2563EB),
                        valueInt = blue,
                        maxInt = 255,
                        startColor = Color(red, green, 0),
                        endColor = Color(red, green, 255),
                        thumbColor = selectedColor,
                        onValueChange = { b -> updateFromRgb(red, green, b) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    options: List<PaletteColorOption>,
    selectedHex: String,
    onPick: (PaletteColorOption) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        options.forEach { opt ->
            val isSelected = selectedHex.equals(opt.hex, ignoreCase = true)
            val checkColor = BookmarkletIconCatalog.contrastContentColor(opt.color)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(opt.color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onPick(opt) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = opt.label,
                        tint = checkColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HsvColorWheel(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onHueSaturationChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onHueSaturationChange)
    val hueColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    fun pickFromOffset(pos: Offset, sizePx: Float) {
        val radius = sizePx / 2f
        if (radius <= 0f) return
        val dx = pos.x - radius
        val dy = pos.y - radius
        val dist = hypot(dx, dy).coerceAtMost(radius)
        val sat = (dist / radius).coerceIn(0f, 1f)
        val angleRad = atan2(dy, dx)
        val deg = ((angleRad * 180.0 / PI).toFloat() + 360f) % 360f
        latestOnChange(deg, sat)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    pickFromOffset(offset, size.width.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    pickFromOffset(change.position, size.width.toFloat())
                }
            }
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Hue sweep wheel
        drawCircle(
            brush = Brush.sweepGradient(hueColors, center = center),
            radius = radius,
            center = center
        )
        // White center -> transparent outer rim for saturation
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        // Brightness overlay
        if (brightness < 0.99f) {
            drawCircle(
                color = Color.Black.copy(alpha = (1f - brightness).coerceIn(0f, 0.92f)),
                radius = radius,
                center = center
            )
        }
        // Subtle outer border
        drawCircle(
            color = Color.Black.copy(alpha = 0.16f),
            radius = radius,
            center = center,
            style = Stroke(width = 2f)
        )

        // Thumb indicator
        val rad = hue * (PI / 180.0)
        val thumbX = center.x + (cos(rad) * saturation * radius).toFloat()
        val thumbY = center.y + (sin(rad) * saturation * radius).toFloat()
        val thumbCenter = Offset(thumbX, thumbY)

        drawCircle(
            color = Color.Black.copy(alpha = 0.65f),
            radius = 12.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 10.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    labelColor: Color,
    valueInt: Int,
    maxInt: Int,
    startColor: Color,
    endColor: Color,
    thumbColor: Color,
    onValueChange: (Int) -> Unit
) {
    val latestOnChange by rememberUpdatedState(onValueChange)
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var isEditing by remember { mutableStateOf(false) }
    var hasEverFocused by remember { mutableStateOf(false) }
    var textValue by remember {
        mutableStateOf(TextFieldValue(valueInt.toString()))
    }

    LaunchedEffect(valueInt, isEditing) {
        if (!isEditing) {
            val formatted = valueInt.toString()
            textValue = TextFieldValue(formatted, TextRange(formatted.length))
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            hasEverFocused = false
            val formatted = valueInt.toString()
            textValue = TextFieldValue(formatted, TextRange(0, formatted.length))
            focusRequester.requestFocus()
        }
    }

    fun commitTextAndExit() {
        val parsed = textValue.text.trim().toIntOrNull()
        if (parsed != null) {
            latestOnChange(parsed.coerceIn(0, maxInt))
        }
        isEditing = false
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = labelColor,
            modifier = Modifier.width(30.dp)
        )

        // Smooth individual gradient slider (tap or drag horizontally without breaking vertical scroll)
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .pointerInput(maxInt) {
                    detectTapGestures { offset ->
                        val pad = 11.dp.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val fraction = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                        latestOnChange((fraction * maxInt).roundToInt().coerceIn(0, maxInt))
                    }
                }
                .pointerInput(maxInt) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val pad = 11.dp.toPx()
                        val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                        val fraction = ((change.position.x - pad) / usable).coerceIn(0f, 1f)
                        latestOnChange((fraction * maxInt).roundToInt().coerceIn(0, maxInt))
                    }
                }
        ) {
            val pad = 11.dp.toPx()
            val trackHeight = 14.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f
            val trackWidth = (size.width - pad * 2f).coerceAtLeast(1f)
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(startColor, endColor),
                    startX = pad,
                    endX = pad + trackWidth
                ),
                topLeft = Offset(pad, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = corner
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(pad, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = corner,
                style = Stroke(width = 1.dp.toPx())
            )

            val fraction = (valueInt.toFloat() / maxInt.toFloat()).coerceIn(0f, 1f)
            val thumbCenter = Offset(pad + fraction * trackWidth, size.height / 2f)
            val thumbRadius = 10.dp.toPx()

            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = thumbRadius + 1.5.dp.toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = thumbCenter
            )
            drawCircle(
                color = thumbColor,
                radius = thumbRadius - 2.5.dp.toPx(),
                center = thumbCenter
            )
        }

        // Tappable numeric badge -> switches inline to direct numeric keyboard input
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isEditing) 1.5.dp else 1.dp,
                color = if (isEditing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .width(52.dp)
                .height(34.dp)
                .clickable(enabled = !isEditing) { isEditing = true }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                if (isEditing) {
                    BasicTextField(
                        value = textValue,
                        onValueChange = { incoming ->
                            val digits = incoming.text.filter { it.isDigit() }.take(3)
                            val clampedDigits = digits.toIntOrNull()?.let { n ->
                                val clamped = n.coerceIn(0, maxInt)
                                latestOnChange(clamped)
                                if (n > maxInt) clamped.toString() else digits
                            } ?: digits
                            textValue = incoming.copy(
                                text = clampedDigits,
                                selection = TextRange(
                                    incoming.selection.start.coerceAtMost(clampedDigits.length),
                                    incoming.selection.end.coerceAtMost(clampedDigits.length)
                                )
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                commitTextAndExit()
                                focusManager.clearFocus()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    hasEverFocused = true
                                } else if (hasEverFocused) {
                                    commitTextAndExit()
                                }
                            }
                    )
                } else {
                    Text(
                        text = valueInt.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
