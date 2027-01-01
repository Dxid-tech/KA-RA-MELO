package com.app.melodic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.melodic.player.data.CatalogData
import com.app.melodic.player.data.MelodicStrings
import com.app.melodic.player.model.AudioEngineSettings
import com.app.melodic.player.model.EqPresetId
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    audio: AudioEngineSettings,
    strings: MelodicStrings,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectBandCount: (Int) -> Unit,
    onSelectPreset: (EqPresetId) -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onPreampChange: (Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit
) {
    val colors = LocalMelodicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val visibleIndices = remember(audio.eqBandCount) {
        when (audio.eqBandCount) {
            5 -> listOf(4, 10, 17, 23, 28)
            10 -> listOf(2, 5, 8, 11, 14, 17, 20, 23, 26, 29)
            16 -> (0 until 32 step 2).toList()
            else -> (0 until 32).toList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.equalizer, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${audio.eqBandCount}-Band DSP · -12dB to +12dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = audio.eqEnabled, onCheckedChange = onToggleEnabled)
                }
            }

            // Live EQ Response Curve Canvas
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A0C10),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val midY = h / 2f
                        drawLine(
                            Color.White.copy(alpha = 0.14f),
                            Offset(0f, midY),
                            Offset(w, midY),
                            1.5f
                        )
                        val gains = audio.eqGainsDb
                        val path = Path()
                        val fillPath = Path()
                        visibleIndices.forEachIndexed { idx, bandIdx ->
                            val x = if (visibleIndices.size > 1) w * (idx.toFloat() / (visibleIndices.size - 1)) else w / 2f
                            val g = gains.getOrElse(bandIdx) { 0f }.coerceIn(-12f, 12f)
                            val y = midY - (g / 12f) * (h * 0.44f)
                            if (idx == 0) {
                                path.moveTo(x, y)
                                fillPath.moveTo(x, midY)
                                fillPath.lineTo(x, y)
                            } else {
                                path.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        fillPath.lineTo(w, midY)
                        fillPath.close()
                        drawPath(
                            fillPath,
                            Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.3f), Color.Transparent))
                        )
                        drawPath(
                            path,
                            color = if (audio.eqEnabled) colors.accent else Color.White.copy(alpha = 0.35f),
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Band Count Selector
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 16, 32).forEach { count ->
                        FilterChip(
                            selected = audio.eqBandCount == count,
                            onClick = { onSelectBandCount(count) },
                            label = { Text("$count-B") }
                        )
                    }
                }
            }

            // Presets
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqPresetId.entries) { preset ->
                        FilterChip(
                            selected = audio.eqPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(if (strings.isEs) preset.labelEs else preset.labelEn) }
                        )
                    }
                }
            }

            // Band sliders
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visibleIndices.forEach { bandIdx ->
                        val hz = CatalogData.EQ_FREQUENCIES[bandIdx]
                        val gain = audio.eqGainsDb.getOrElse(bandIdx) { 0f }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = CatalogData.formatFrequency(hz),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(44.dp)
                            )
                            Slider(
                                value = gain,
                                onValueChange = { onBandGainChange(bandIdx, it) },
                                valueRange = -12f..12f,
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accent,
                                    activeTrackColor = colors.accent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = String.format("%+.1f", gain),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (gain != 0f) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(42.dp)
                            )
                        }
                    }
                }
            }

            // DSP Knobs
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("DSP Enhancements", style = MaterialTheme.typography.titleMedium)

                        DspSliderRow(
                            label = "Preamp",
                            valueText = String.format("%+.1f dB", audio.preampDb),
                            value = audio.preampDb,
                            range = -6f..6f,
                            onValueChange = onPreampChange
                        )
                        DspSliderRow(
                            label = "Bass Boost",
                            valueText = "${audio.bassBoostStrength / 10}%",
                            value = audio.bassBoostStrength.toFloat(),
                            range = 0f..1000f,
                            onValueChange = { onBassBoostChange(it.toInt()) }
                        )
                        DspSliderRow(
                            label = "Virtualizer",
                            valueText = "${audio.virtualizerStrength / 10}%",
                            value = audio.virtualizerStrength.toFloat(),
                            range = 0f..1000f,
                            onValueChange = { onVirtualizerChange(it.toInt()) }
                        )
                        DspSliderRow(
                            label = "Loudness",
                            valueText = "+${audio.loudnessGainMb / 100} dB",
                            value = audio.loudnessGainMb.toFloat(),
                            range = 0f..1200f,
                            onValueChange = { onLoudnessChange(it.toInt()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DspSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalMelodicColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = colors.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent
            )
        )
    }
}
