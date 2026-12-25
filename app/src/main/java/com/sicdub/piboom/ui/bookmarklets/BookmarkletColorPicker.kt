package com.sicdub.piboom.ui.bookmarklets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    val initialHsv = remember(selectedColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColor.toArgb(), it) }
    }
    var hue by remember(selectedColor) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(selectedColor) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(selectedColor) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.05f)) }
    var wheelExpanded by remember { mutableStateOf(false) }

    val selectedHex = BookmarkletIconCatalog.toHexString(selectedColor)
    val red = (selectedColor.red * 255f).roundToInt().coerceIn(0, 255)
    val green = (selectedColor.green * 255f).roundToInt().coerceIn(0, 255)
    val blue = (selectedColor.blue * 255f).roundToInt().coerceIn(0, 255)

    fun updateFromHsv(h: Float, s: Float, v: Float) {
        hue = ((h % 360f) + 360f) % 360f
        saturation = s.coerceIn(0f, 1f)
        value = v.coerceIn(0.05f, 1f)
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        onColorSelected(Color(argb), null)
    }

    fun updateFromRgb(r: Int, g: Int, b: Int) {
        val c = Color(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(c.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HsvColorWheel(
                        hue = hue,
                        saturation = saturation,
                        brightness = value,
                        onHueSaturationChange = { h, s -> updateFromHsv(h, s, value) },
                        modifier = Modifier.size(196.dp)
                    )

                    // Brightness / Value slider
                    RgbChannelSlider(
                        label = "Hell",
                        valueInt = (value * 100f).roundToInt(),
                        maxInt = 100,
                        trackColor = selectedColor,
                        onValueChange = { pct -> updateFromHsv(hue, saturation, pct / 100f) }
                    )

                    // RGB Sliders (Photoshop-style)
                    RgbChannelSlider(
                        label = "R",
                        valueInt = red,
                        maxInt = 255,
                        trackColor = Color(0xFFEF4444),
                        onValueChange = { r -> updateFromRgb(r, green, blue) }
                    )
                    RgbChannelSlider(
                        label = "G",
                        valueInt = green,
                        maxInt = 255,
                        trackColor = Color(0xFF16A34A),
                        onValueChange = { g -> updateFromRgb(red, g, blue) }
                    )
                    RgbChannelSlider(
                        label = "B",
                        valueInt = blue,
                        maxInt = 255,
                        trackColor = Color(0xFF2563EB),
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
        onHueSaturationChange(deg, sat)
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
    valueInt: Int,
    maxInt: Int,
    trackColor: Color,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.width(34.dp)
        )
        Slider(
            value = valueInt.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..maxInt.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor
            ),
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
        )
        Text(
            text = valueInt.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.width(34.dp)
        )
    }
}
