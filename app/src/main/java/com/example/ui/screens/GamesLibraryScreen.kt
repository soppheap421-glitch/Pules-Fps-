package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.GameProfileEntity
import com.example.data.model.InstalledAppInfo
import com.example.data.model.PerformanceMode
import com.example.data.model.UserPreferences
import com.example.ui.PulseUiState
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.strings.AppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesLibraryScreen(
    uiState: PulseUiState,
    gameProfiles: List<GameProfileEntity>,
    preferences: UserPreferences,
    strings: AppStrings,
    onOpenAddSheet: () -> Unit,
    onCloseAddSheet: () -> Unit,
    onToggleAddApp: (InstalledAppInfo) -> Unit,
    onRescanApps: () -> Unit,
    onUpdateProfileMode: (GameProfileEntity, PerformanceMode) -> Unit,
    onBoostAndLaunch: (GameProfileEntity) -> Unit,
    onRemoveProfile: (String) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PulseTheme.colors
    val isKhmer = preferences.language == AppLanguage.KHMER
    val iconMap = remember(uiState.installedApps) {
        uiState.installedApps.associate { it.packageName to it.icon }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.gamesTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.gamesSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenAddSheet,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_game_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.addGames,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Empty State with Generated Controller Artwork
        if (gameProfiles.isEmpty()) {
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_games_empty_state)
                } else null

                TacticalCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_games_empty_state,
                            contentDescription = strings.emptyGamesTitle,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = strings.emptyGamesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.emptyGamesBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onOpenAddSheet,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_add_game_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.emerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addGames, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            items(gameProfiles, key = { it.packageName }) { profile ->
                GameProfileCard(
                    profile = profile,
                    iconDrawable = iconMap[profile.packageName],
                    isKhmer = isKhmer,
                    isBoosting = uiState.isBoosting,
                    strings = strings,
                    onSelectMode = { mode -> onUpdateProfileMode(profile, mode) },
                    onBoostAndLaunch = { onBoostAndLaunch(profile) },
                    onRemove = { onRemoveProfile(profile.packageName) },
                    onOpenSettings = { onOpenAppSettings(profile.packageName) }
                )
            }
        }
    }

    if (uiState.showAddGamesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseAddSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            AddGamesSheetContent(
                installedApps = uiState.installedApps,
                addedPackages = gameProfiles.map { it.packageName }.toSet(),
                isScanning = uiState.isScanningApps,
                strings = strings,
                onToggleApp = onToggleAddApp,
                onRescan = onRescanApps,
                onDone = onCloseAddSheet
            )
        }
    }
}

@Composable
private fun GameProfileCard(
    profile: GameProfileEntity,
    iconDrawable: Drawable?,
    isKhmer: Boolean,
    isBoosting: Boolean,
    strings: AppStrings,
    onSelectMode: (PerformanceMode) -> Unit,
    onBoostAndLaunch: () -> Unit,
    onRemove: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = PulseTheme.colors
    val currentMode = PerformanceMode.fromId(profile.modeId)
    val appIconBitmap = remember(iconDrawable) { iconDrawable?.toSafeImageBitmap() }

    TacticalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_profile_card_${profile.packageName}"),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap,
                            contentDescription = profile.displayName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = profile.displayName,
                            tint = colors.emerald,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(
                            text = "${strings.targetFps} ${profile.targetFps} FPS",
                            color = colors.cyan
                        )
                        if (profile.boostCount > 0) {
                            Text(
                                text = "${strings.boostedCountPrefix} ${profile.boostCount}×",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("game_settings_${profile.packageName}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "App info",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_game_${profile.packageName}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.removeGame,
                        tint = colors.crimson,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Per-game mode chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (mode in PerformanceMode.entries) {
                    val selected = currentMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = "${mode.targetFps}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emerald
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onBoostAndLaunch,
                enabled = !isBoosting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("launch_game_${profile.packageName}"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.emerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${strings.boostAndLaunch} • ${if (isKhmer) currentMode.labelKm else currentMode.labelEn}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun AddGamesSheetContent(
    installedApps: List<InstalledAppInfo>,
    addedPackages: Set<String>,
    isScanning: Boolean,
    strings: AppStrings,
    onToggleApp: (InstalledAppInfo) -> Unit,
    onRescan: () -> Unit,
    onDone: () -> Unit
) {
    val colors = PulseTheme.colors
    var query by remember { mutableStateOf("") }
    var gamesOnly by remember { mutableStateOf(false) }

    val filtered = remember(installedApps, query, gamesOnly) {
        installedApps.filter { app ->
            val matchesFilter = !gamesOnly || app.isDetectedGame
            val matchesQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.addGames,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRescan) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rescan",
                        tint = colors.cyan
                    )
                }
                IconButton(onClick = onDone) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.done,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchApps) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_search_input"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.emerald,
                unfocusedBorderColor = colors.border
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !gamesOnly,
                onClick = { gamesOnly = false },
                label = { Text(strings.allApps) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.cyanContainer,
                    selectedLabelColor = colors.cyan
                )
            )
            FilterChip(
                selected = gamesOnly,
                onClick = { gamesOnly = true },
                label = { Text(strings.detectedGamesOnly) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.emeraldContainer,
                    selectedLabelColor = colors.emerald
                )
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isScanning) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.emerald)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isAdded = app.packageName in addedPackages
                    val bitmap = remember(app.icon) { app.icon?.toSafeImageBitmap() }
                    TacticalCard(
                        onClick = { onToggleApp(app) },
                        borderColor = if (isAdded) colors.emerald else colors.border,
                        containerColor = if (isAdded) colors.emeraldContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                        cornerRadius = 14.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = app.appName,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.SportsEsports,
                                        contentDescription = null,
                                        tint = colors.emerald
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (app.isDetectedGame) {
                                        StatusBadge(text = "GAME", color = colors.cyan)
                                    }
                                }
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isAdded) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = strings.addedBadge,
                                    tint = colors.emerald
                                )
                            } else {
                                Text(
                                    text = strings.tapToAdd,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.emerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Drawable.toSafeImageBitmap(): ImageBitmap? {
    return try {
        val width = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(128) ?: 96
        val height = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(128) ?: 96
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bitmap.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
