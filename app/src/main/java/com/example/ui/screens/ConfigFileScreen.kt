package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.PerformanceMode
import com.example.data.model.UserPreferences
import com.example.data.system.ConfigFileFormat
import com.example.data.system.ConfigGenerationOptions
import com.example.data.system.DeviceTier
import com.example.data.system.SavedConfigFile
import com.example.ui.PulseUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.strings.AppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConfigFileScreen(
    uiState: PulseUiState,
    preferences: UserPreferences,
    deviceTier: DeviceTier,
    effectiveFps: Int,
    fileNamePreview: String,
    fileContentPreview: String,
    strings: AppStrings,
    onUpdateOptions: ((ConfigGenerationOptions) -> ConfigGenerationOptions) -> Unit,
    onAutoDetect: () -> Unit,
    onSaveInternal: () -> Unit,
    onExportDevice: () -> Unit,
    onShareCurrent: () -> Unit,
    onImportJson: () -> Unit,
    onCopied: () -> Unit,
    onShareSaved: (SavedConfigFile) -> Unit,
    onDeleteSaved: (SavedConfigFile) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    val isKhmer = preferences.language == AppLanguage.KHMER
    val options = uiState.configOptions
    val clipboardManager = LocalClipboardManager.current
    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Import button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.configTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.configSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Detected Device Tier & Recommended Graphics Card
        item {
            TacticalCard(
                cornerRadius = 20.dp,
                borderColor = colors.cyan.copy(alpha = 0.45f),
                containerColor = colors.cyanContainer.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.detectedTierLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.cyan
                            )
                            Text(
                                text = if (isKhmer) deviceTier.labelKm else deviceTier.labelEn,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = onAutoDetect,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("auto_detect_config_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.autoDetectBtn, color = colors.emerald)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TierSpecChip("FPS", "$effectiveFps", colors.emerald)
                        TierSpecChip("GFX", deviceTier.recommendedGraphics.substringBefore(" "), colors.cyan)
                        TierSpecChip("SCALE", "${deviceTier.recommendedRenderScale}%", MaterialTheme.colorScheme.onSurface)
                        TierSpecChip("SHDW", deviceTier.recommendedShadows, colors.amber)
                    }
                }
            }
        }

        // Config Builder Card
        item {
            TacticalCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = options.customProfileName,
                        onValueChange = { value ->
                            onUpdateOptions { it.copy(customProfileName = value.take(28)) }
                        },
                        label = { Text(strings.profileNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_profile_name_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.emerald,
                            unfocusedBorderColor = colors.border
                        )
                    )

                    // File format chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.fileFormatLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConfigFileFormat.entries.forEach { format ->
                                val selected = options.format == format
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateOptions { it.copy(format = format) } },
                                    label = {
                                        Text(
                                            text = format.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.emeraldContainer,
                                        selectedLabelColor = colors.emerald
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("config_format_${format.extension}")
                                )
                            }
                        }
                    }

                    // Target FPS Mode chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PerformanceMode.entries.forEach { mode ->
                            val selected = options.targetMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateOptions { it.copy(targetMode = mode) } },
                                label = {
                                    Text(
                                        text = "${mode.targetFps}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.cyanContainer,
                                    selectedLabelColor = colors.cyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("config_mode_${mode.id}")
                            )
                        }
                    }

                    HorizontalDivider(color = colors.divider)

                    ConfigSwitchRow(
                        label = strings.includeSpecs,
                        checked = options.includeHardwareSpecs,
                        onCheckedChange = { checked ->
                            onUpdateOptions { it.copy(includeHardwareSpecs = checked) }
                        }
                    )
                    ConfigSwitchRow(
                        label = strings.includeGames,
                        checked = options.includeGameProfiles,
                        onCheckedChange = { checked ->
                            onUpdateOptions { it.copy(includeGameProfiles = checked) }
                        }
                    )
                    ConfigSwitchRow(
                        label = strings.thermalCap,
                        checked = options.applyThermalCap,
                        onCheckedChange = { checked ->
                            onUpdateOptions { it.copy(applyThermalCap = checked) }
                        }
                    )
                }
            }
        }

        // Live File Preview Card
        item {
            SectionHeader(
                title = strings.livePreviewLabel,
                trailing = {
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(fileContentPreview))
                            onCopied()
                        },
                        modifier = Modifier.testTag("copy_config_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.copyBtn,
                            tint = colors.cyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.copyBtn, color = colors.cyan)
                    }
                }
            )
        }
        item {
            TacticalCard(cornerRadius = 16.dp, borderColor = colors.border) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = fileNamePreview,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = colors.emerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(
                            text = options.format.label,
                            color = colors.cyan
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = fileContentPreview,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }

        // Action Buttons Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onSaveInternal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_config_file_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.generateSaveBtn, style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportDevice,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_config_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = colors.cyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportDeviceBtn, color = colors.cyan)
                    }
                    OutlinedButton(
                        onClick = onShareCurrent,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_config_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shareFileBtn, color = colors.emerald)
                    }
                }

                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_config_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.importJsonBtn, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Saved Helper Files List
        item {
            SectionHeader(title = strings.savedFilesTitle)
        }

        if (uiState.savedConfigFiles.isEmpty()) {
            item {
                TacticalCard(cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = colors.muted
                            )
                        }
                        Text(
                            text = strings.noSavedFiles,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.savedConfigFiles, key = { it.file.absolutePath }) { saved ->
                TacticalCard(cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            text = saved.format.label,
                            color = if (saved.format == ConfigFileFormat.JSON) colors.cyan else colors.emerald
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = saved.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${saved.sizeBytes} B • ${dateFormatter.format(Date(saved.lastModified))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onShareSaved(saved) }) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.shareFileBtn,
                                tint = colors.emerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteSaved(saved) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = colors.crimson,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Play-compliant safety notice
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.safeConfigNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TierSpecChip(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConfigSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = PulseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = colors.emerald
            )
        )
    }
}
