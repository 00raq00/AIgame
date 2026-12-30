package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.GameStrings
import com.example.game.model.GraphicsQuality
import com.example.game.model.LevelRecord
import com.example.game.model.TrapType
import com.example.ui.theme.BlueprintBorder
import com.example.ui.theme.BlueprintCard
import com.example.ui.theme.BlueprintElevated
import com.example.ui.theme.BlueprintSlate
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan

@Composable
fun HomeScreen(
    records: Map<Int, LevelRecord>,
    totalLevels: Int,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    graphicsQuality: GraphicsQuality,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    autoFollowCamera: Boolean,
    onToggleAutoFollowCamera: (Boolean) -> Unit,
    onPlayLevelOne: () -> Unit,
    onOpenCampaign: () -> Unit,
    onOpenTrapCodex: () -> Unit,
) {
    val totalStars = records.values.sumOf { it.stars }
    val completedCount = records.values.count { it.completed }
    val heroPreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mccallister_hero_1798445518473)
    } else {
        null
    }
    val blueprintPreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_battle_plan_art_1798445517953)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, BlueprintSlate, MidnightNavy),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Top Language Switcher Bar (PL / DE / EN)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = TacticalCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = GameStrings.languageLabel(currentLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostMuted,
                        )
                    }
                    LanguageSelectorRow(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                    )
                }

                // Hero Key Art Banner
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, BlueprintBorder),
                    colors = CardDefaults.cardColors(containerColor = BlueprintSlate),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_mccallister_hero_1798445518473,
                            contentDescription = stringResource(R.string.cd_hero_mansion),
                            placeholder = heroPreviewPainter,
                            error = heroPreviewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x220B1220),
                                            Color(0x660B1220),
                                            Color(0xEE0B1220),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = McCallisterCrimson.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = GameStrings.heroSubtitle(currentLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FrostWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = GameStrings.appName(currentLanguage),
                                style = MaterialTheme.typography.displaySmall,
                                color = FrostWhite,
                            )
                            Text(
                                text = GameStrings.heroTagline(currentLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = FrostMuted,
                            )
                        }
                    }
                }

                // Primary Play Level 1 CTA
                Button(
                    onClick = onPlayLevelOne,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HolidayAmber,
                        contentColor = MidnightNavy,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_level_one_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = GameStrings.playLevelOne(currentLanguage),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                // Graphics Quality Switcher Card (Standard vs Ultra 4K)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BlueprintElevated),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (graphicsQuality == GraphicsQuality.ULTRA_4K) {
                            HolidayAmber.copy(alpha = 0.65f)
                        } else {
                            BlueprintBorder
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.HighQuality,
                                    contentDescription = null,
                                    tint = if (graphicsQuality == GraphicsQuality.ULTRA_4K) HolidayAmber else TacticalCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = GameStrings.graphicsLabel(currentLanguage),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite,
                                )
                            }
                            Text(
                                text = GameStrings.graphicsQualityDesc(currentLanguage, graphicsQuality),
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostMuted,
                            )
                        }
                        GraphicsQualitySelectorRow(
                            currentQuality = graphicsQuality,
                            language = currentLanguage,
                            onSelectQuality = onSelectGraphicsQuality,
                        )
                    }
                }

                // Auto-Turn Camera Switch Card (Behind & 1st Person)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BlueprintElevated),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (autoFollowCamera) EvergreenPine.copy(alpha = 0.65f) else BlueprintBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleAutoFollowCamera(!autoFollowCamera) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = null,
                                    tint = if (autoFollowCamera) EvergreenPine else FrostMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = GameStrings.autoTurnLabel(currentLanguage),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite,
                                )
                            }
                            Text(
                                text = GameStrings.autoTurnDesc(currentLanguage, autoFollowCamera),
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostMuted,
                            )
                        }
                        Switch(
                            checked = autoFollowCamera,
                            onCheckedChange = onToggleAutoFollowCamera,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MidnightNavy,
                                checkedTrackColor = EvergreenPine,
                                uncheckedThumbColor = FrostMuted,
                                uncheckedTrackColor = MidnightNavy,
                                uncheckedBorderColor = BlueprintBorder,
                            ),
                            modifier = Modifier.testTag("auto_turn_camera_switch"),
                        )
                    }
                }

                // Bento Menu Row: Campaign + Trap Codex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = BlueprintElevated),
                        border = BorderStroke(1.dp, BlueprintBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_campaign_button")
                            .clickable(onClick = onOpenCampaign),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = EvergreenPine.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = null,
                                    tint = EvergreenPine,
                                    modifier = Modifier.padding(10.dp).size(22.dp),
                                )
                            }
                            Text(
                                text = GameStrings.campaignLevels(currentLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                color = FrostWhite,
                            )
                            Text(
                                text = GameStrings.clearedProgress(currentLanguage, completedCount, totalLevels),
                                style = MaterialTheme.typography.bodyMedium,
                                color = FrostMuted,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = HolidayAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "$totalStars / ${totalLevels * 3}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HolidayAmber,
                                )
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = BlueprintElevated),
                        border = BorderStroke(1.dp, BlueprintBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_codex_button")
                            .clickable(onClick = onOpenTrapCodex),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = R.drawable.img_battle_plan_art_1798445517953,
                                contentDescription = stringResource(R.string.cd_battle_plan),
                                placeholder = blueprintPreviewPainter,
                                error = blueprintPreviewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                            )
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = GameStrings.trapCodex(currentLanguage),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FrostWhite,
                                )
                                Text(
                                    text = GameStrings.trapCodexCount(currentLanguage, TrapType.entries.size),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TacticalCyan,
                                )
                            }
                        }
                    }
                }

                // Tactical Field Guide Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = BlueprintCard.copy(alpha = 0.72f)),
                    border = BorderStroke(1.dp, BlueprintBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = GameStrings.battlePlanHeader(currentLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            color = HolidayAmber,
                        )
                        BriefingItem(
                            icon = Icons.Filled.Layers,
                            tint = TacticalCyan,
                            title = GameStrings.briefing1Title(currentLanguage),
                            body = GameStrings.briefing1Body(currentLanguage),
                        )
                        BriefingItem(
                            icon = Icons.Filled.Videocam,
                            tint = EvergreenPine,
                            title = GameStrings.briefing2Title(currentLanguage),
                            body = GameStrings.briefing2Body(currentLanguage),
                        )
                        BriefingItem(
                            icon = Icons.Filled.AutoAwesome,
                            tint = McCallisterCrimson,
                            title = GameStrings.briefing3Title(currentLanguage),
                            body = GameStrings.briefing3Body(currentLanguage),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageSelectorRow(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = BlueprintElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BlueprintBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = lang == currentLanguage
                Surface(
                    color = if (selected) HolidayAmber else Color.Transparent,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("lang_chip_${lang.code}")
                        .clickable { onSelectLanguage(lang) },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = lang.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MidnightNavy else FrostWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GraphicsQualitySelectorRow(
    currentQuality: GraphicsQuality,
    language: AppLanguage,
    onSelectQuality: (GraphicsQuality) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MidnightNavy.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BlueprintBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GraphicsQuality.entries.forEach { quality ->
                val selected = quality == currentQuality
                val activeColor = if (quality == GraphicsQuality.ULTRA_4K) HolidayAmber else TacticalCyan
                Surface(
                    color = if (selected) activeColor else Color.Transparent,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("graphics_chip_${quality.code}")
                        .clickable { onSelectQuality(quality) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 11.dp),
                    ) {
                        if (quality == GraphicsQuality.ULTRA_4K) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (selected) MidnightNavy else HolidayAmber,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = GameStrings.graphicsQualityName(language, quality),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MidnightNavy else FrostWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefingItem(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            color = tint.copy(alpha = 0.16f),
            shape = RoundedCornerShape(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.padding(8.dp).size(20.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = FrostWhite)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = FrostMuted)
        }
    }
}
