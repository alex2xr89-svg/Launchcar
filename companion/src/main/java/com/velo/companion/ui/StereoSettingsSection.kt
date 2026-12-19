package com.velo.companion.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.velo.companion.StereoAaLaunchOption
import com.velo.companion.StereoAccentOption
import com.velo.companion.StereoBackgroundOption
import com.velo.companion.StereoDashboardConfig
import com.velo.companion.StereoEqPresetOption
import com.velo.companion.StereoGpsSourceOption
import com.velo.companion.StereoOdometerBgOption
import com.velo.companion.StereoOdometerModeOption
import com.velo.companion.StereoThemeOption
import com.velo.companion.StereoVisualizerOption
import com.velo.companion.VeloLinkProtocol
import kotlin.math.roundToInt

@Composable
fun StereoDashboardSettingsCards(
    config: StereoDashboardConfig,
    isConnected: Boolean,
    onSettingChanged: (String, String) -> Unit,
    onPushAll: () -> Unit,
    onPullAll: () -> Unit,
    onResetCards: () -> Unit
) {
    // 1. Live Sync Toolbar Card
    StereoCard(
        title = "Control en tiempo real del estéreo",
        icon = Icons.Outlined.Sync
    ) {
        Text(
            text = if (isConnected) {
                "Conectado: cada cambio se aplica al instante en el autoestéreo."
            } else {
                "Sin conexión: los cambios se guardan y podrás enviarlos al conectar."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPushAll,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("btn_push_all_settings")
            ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enviar todo", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
                onClick = onPullAll,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("btn_pull_all_settings")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Leer estéreo", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 2. Theme, Accent Colors, Background, Opacity & Scale
    StereoCard(
        title = "Apariencia, color y fondo",
        icon = Icons.Outlined.Palette
    ) {
        FieldLabel("Tema")
        OptionChipFlow {
            StereoThemeOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.themeMode == option.key,
                    testTag = "stereo_theme_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_THEME_MODE, option.key) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        FieldLabel("Color del sistema (reloj, letras, acentos y odómetro)")
        OptionChipFlow {
            StereoAccentOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.accentStyle == option.key,
                    dotColor = option.previewColor,
                    testTag = "stereo_accent_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_ACCENT_STYLE, option.key) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        FieldLabel("Fondo del tablero")
        OptionChipFlow {
            StereoBackgroundOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.backgroundStyle == option.key,
                    testTag = "stereo_bg_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_BACKGROUND_STYLE, option.key) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        val transparencyPct = ((1f - config.cardOpacity.coerceIn(0f, 1f)) * 100f).roundToInt()
        FieldLabel("Transparencia de tarjetas: $transparencyPct%")
        Slider(
            value = 1f - config.cardOpacity.coerceIn(0f, 1f),
            onValueChange = { trans ->
                val opacity = (1f - trans).coerceIn(0f, 1f)
                onSettingChanged(
                    VeloLinkProtocol.KEY_CARD_OPACITY,
                    String.format(java.util.Locale.US, "%.2f", opacity)
                )
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("slider_card_transparency")
        )

        val scalePct = (config.uiScale.coerceIn(0.55f, 1.25f) * 100f).roundToInt()
        FieldLabel("Escala de interfaz: $scalePct%")
        Slider(
            value = config.uiScale.coerceIn(0.55f, 1.25f),
            onValueChange = { scale ->
                onSettingChanged(
                    VeloLinkProtocol.KEY_UI_SCALE,
                    String.format(java.util.Locale.US, "%.2f", scale)
                )
            },
            valueRange = 0.55f..1.25f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("slider_ui_scale")
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 3. Odometer Style & Background
    StereoCard(
        title = "Odómetro",
        icon = Icons.Outlined.Speed
    ) {
        FieldLabel("Tipo de velocímetro")
        OptionChipFlow {
            StereoOdometerModeOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.odometerMode == option.key,
                    testTag = "stereo_odo_mode_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_ODOMETER_MODE, option.key) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        FieldLabel("Fondo de la tarjeta de odómetro")
        OptionChipFlow {
            StereoOdometerBgOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.odometerBg == option.key,
                    dotColor = option.previewColor,
                    testTag = "stereo_odo_bg_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_ODOMETER_BG, option.key) }
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 4. Visualizer & Equalizer
    StereoCard(
        title = "Visualizador y ecualizador",
        icon = Icons.Outlined.GraphicEq
    ) {
        FieldLabel("Estilo de visualizador de música")
        OptionChipFlow {
            StereoVisualizerOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.visualizerStyle == option.key,
                    testTag = "stereo_viz_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_VISUALIZER_STYLE, option.key) }
                )
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            modifier = Modifier.padding(vertical = 10.dp)
        )

        CompactSwitchRow(
            icon = Icons.Outlined.Equalizer,
            title = "Ecualizador activo",
            checked = config.eqEnabled,
            testTag = "stereo_switch_eq_enabled",
            onCheckedChange = { onSettingChanged(VeloLinkProtocol.KEY_EQ_ENABLED, it.toString()) }
        )

        Spacer(modifier = Modifier.height(6.dp))
        FieldLabel("Preset de audio")
        OptionChipFlow {
            StereoEqPresetOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.eqPreset == option.key,
                    testTag = "stereo_eq_preset_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_EQ_PRESET, option.key) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        FieldLabel("Refuerzo de bajos: ${config.eqBassBoost}%")
        Slider(
            value = config.eqBassBoost.coerceIn(0, 100).toFloat(),
            onValueChange = { value ->
                onSettingChanged(VeloLinkProtocol.KEY_EQ_BASS_BOOST, value.roundToInt().toString())
            },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("slider_bass_boost")
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 5. Dashboard Cards Visibility
    StereoCard(
        title = "Tarjetas visibles en el tablero",
        icon = Icons.Outlined.Dashboard
    ) {
        val cardItems = listOf(
            Triple(VeloLinkProtocol.KEY_SHOW_PLAYER, "Reproductor de música", config.showPlayer),
            Triple(VeloLinkProtocol.KEY_SHOW_MAPS, "Mapas", config.showMaps),
            Triple(VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO, "Android Auto", config.showAndroidAuto),
            Triple(VeloLinkProtocol.KEY_SHOW_ODOMETER, "Odómetro", config.showOdometer),
            Triple(VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS, "Mensajes", config.showNotifications),
            Triple(VeloLinkProtocol.KEY_SHOW_EQUALIZER, "Ecualizador", config.showEqualizer),
            Triple(VeloLinkProtocol.KEY_SHOW_CLOCK, "Reloj", config.showClock),
            Triple(VeloLinkProtocol.KEY_SHOW_PHOTOS, "Fotos", config.showPhotos)
        )
        cardItems.forEachIndexed { idx, (key, label, checked) ->
            CompactSwitchRow(
                icon = Icons.Outlined.Dashboard,
                title = label,
                checked = checked,
                testTag = "stereo_card_$key",
                onCheckedChange = { onSettingChanged(key, it.toString()) }
            )
            if (idx < cardItems.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onResetCards,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_reset_stereo_cards")
        ) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Restablecer tarjetas y tamaños en el estéreo")
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 6. System, GPS, Photos & Android Auto
    StereoCard(
        title = "Sistema, GPS, Fotos y Android Auto",
        icon = Icons.Outlined.DirectionsCar
    ) {
        FieldLabel("Origen de GPS en el estéreo")
        OptionChipFlow {
            StereoGpsSourceOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.gpsSourceMode == option.key,
                    testTag = "stereo_gps_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_GPS_SOURCE_MODE, option.key) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        FieldLabel("Modo de Android Auto")
        OptionChipFlow {
            StereoAaLaunchOption.entries.forEach { option ->
                SelectableOptionChip(
                    label = option.label,
                    selected = config.aaLaunchMode == option.key,
                    testTag = "stereo_aa_mode_${option.key}",
                    onClick = { onSettingChanged(VeloLinkProtocol.KEY_AA_LAUNCH_MODE, option.key) }
                )
            }
        }

        var aaPkgDraft by remember(config.aaPackage) { mutableStateOf(config.aaPackage) }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = aaPkgDraft,
                onValueChange = { aaPkgDraft = it },
                label = { Text("Paquete receptor AA (opcional)") },
                placeholder = { Text("ej. gb.xxy.hr") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = { onSettingChanged(VeloLinkProtocol.KEY_AA_PACKAGE, aaPkgDraft.trim()) },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Fijar")
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            modifier = Modifier.padding(vertical = 10.dp)
        )

        CompactSwitchRow(
            icon = Icons.Outlined.AccessTime,
            title = "Reloj en formato 24 horas",
            checked = config.use24HourClock,
            testTag = "stereo_switch_24h",
            onCheckedChange = { onSettingChanged(VeloLinkProtocol.KEY_USE_24H_CLOCK, it.toString()) }
        )
        CompactSwitchRow(
            icon = Icons.Outlined.Apps,
            title = "Mostrar iconos de apps",
            checked = config.showIcons,
            testTag = "stereo_switch_show_icons",
            onCheckedChange = { onSettingChanged(VeloLinkProtocol.KEY_SHOW_ICONS, it.toString()) }
        )
        CompactSwitchRow(
            icon = Icons.Outlined.Search,
            title = "Abrir coincidencia única al buscar",
            checked = config.autoLaunchSingle,
            testTag = "stereo_switch_auto_launch",
            onCheckedChange = { onSettingChanged(VeloLinkProtocol.KEY_AUTO_LAUNCH_SINGLE, it.toString()) }
        )
        CompactSwitchRow(
            icon = Icons.Outlined.PowerSettingsNew,
            title = "Iniciar estéreo al arrancar",
            checked = config.startOnBoot,
            testTag = "stereo_switch_start_on_boot",
            onCheckedChange = { onSettingChanged(VeloLinkProtocol.KEY_START_ON_BOOT, it.toString()) }
        )
        CompactSwitchRow(
            icon = Icons.Outlined.PhotoLibrary,
            title = "Pausar presentación de fotos",
            checked = config.photosPaused,
            testTag = "stereo_switch_photos_paused",
            onCheckedChange = { onSettingChanged(VeloLinkProtocol.KEY_PHOTOS_PAUSED, it.toString()) }
        )

        Spacer(modifier = Modifier.height(6.dp))
        FieldLabel("Intervalo de fotos: ${config.photoIntervalSeconds} s")
        Slider(
            value = config.photoIntervalSeconds.coerceIn(3, 60).toFloat(),
            onValueChange = { secs ->
                onSettingChanged(VeloLinkProtocol.KEY_PHOTO_INTERVAL, secs.roundToInt().toString())
            },
            valueRange = 3f..60f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("slider_photo_interval")
        )
    }
}

@Composable
private fun StereoCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    testTag: String,
    dotColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun OptionChipFlow(
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Layout(content = content) { measurables, constraints ->
        val hGap = horizontalSpacing.roundToPx()
        val vGap = verticalSpacing.roundToPx()
        val maxW = constraints.maxWidth
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val rows = mutableListOf<MutableList<androidx.compose.ui.layout.Placeable>>()
        var currentRow = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var rowW = 0
        for (p in placeables) {
            val nextW = if (currentRow.isEmpty()) p.width else rowW + hGap + p.width
            if (currentRow.isNotEmpty() && nextW > maxW) {
                rows.add(currentRow)
                currentRow = mutableListOf(p)
                rowW = p.width
            } else {
                currentRow.add(p)
                rowW = nextW
            }
        }
        if (currentRow.isNotEmpty()) rows.add(currentRow)
        val totalH = rows.sumOf { r -> r.maxOfOrNull { it.height } ?: 0 } +
            (rows.size - 1).coerceAtLeast(0) * vGap
        layout(maxW, totalH) {
            var y = 0
            for (r in rows) {
                var x = 0
                val rowH = r.maxOfOrNull { it.height } ?: 0
                for (p in r) {
                    p.placeRelative(x, y + (rowH - p.height) / 2)
                    x += p.width + hGap
                }
                y += rowH + vGap
            }
        }
    }
}
