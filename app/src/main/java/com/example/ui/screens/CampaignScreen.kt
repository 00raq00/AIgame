package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.GameStrings
import com.example.game.i18n.LevelContentLocalization
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.LevelConfig
import com.example.game.model.LevelRecord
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
fun CampaignScreen(
    levels: List<LevelConfig>,
    records: Map<Int, LevelRecord>,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit,
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("campaign_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_button),
                    tint = FrostWhite,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = GameStrings.campaignLevels(lang),
                    style = MaterialTheme.typography.headlineSmall,
                    color = FrostWhite,
                )
                Text(
                    text = GameStrings.campaignSubtitle(lang, levels.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostMuted,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(levels, key = { it.id }) { level ->
                val record = records[level.id]
                LevelMissionCard(
                    level = level,
                    lang = lang,
                    record = record,
                    onPlay = { onSelectLevel(level.id) },
                )
            }
        }
    }
}

@Composable
private fun LevelMissionCard(
    level: LevelConfig,
    lang: AppLanguage,
    record: LevelRecord?,
    onPlay: () -> Unit,
) {
    val loc = LevelContentLocalization.levelText(level, lang)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BlueprintSlate),
        border = BorderStroke(
            width = if (level.id == 1) 1.5.dp else 1.dp,
            color = if (level.id == 1) HolidayAmber.copy(alpha = 0.7f) else BlueprintBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = if (level.id == 1) HolidayAmber else TacticalCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = GameStrings.levelBadge(lang, level.id),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (level.id == 1) MidnightNavy else TacticalCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = BlueprintElevated,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = loc.difficulty,
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = McCallisterCrimson.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = GameStrings.themeLabel(lang, level.theme),
                            style = MaterialTheme.typography.labelSmall,
                            color = FrostWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (level.isNightBlackout) {
                        Icon(
                            imageVector = Icons.Filled.DarkMode,
                            contentDescription = "Night Blackout",
                            tint = HolidayAmber,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val stars = record?.stars ?: 0
                    repeat(3) { idx ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (idx < stars) HolidayAmber else BlueprintCard,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = loc.title, style = MaterialTheme.typography.titleLarge, color = FrostWhite)
                Text(text = loc.subtitle, style = MaterialTheme.typography.labelMedium, color = HolidayAmber)
            }

            Text(
                text = loc.briefing,
                style = MaterialTheme.typography.bodyMedium,
                color = FrostMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = null,
                        tint = TacticalCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    val stairCount = (level.stairLinks.size / 2).coerceAtLeast(1)
                    Text(
                        text = GameStrings.levelMetaLine(lang, stairCount, level.hidingSpots.size, level.startingScrap),
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostMuted,
                    )
                }

                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (level.id == 1) HolidayAmber else EvergreenPine,
                        contentColor = MidnightNavy,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("play_level_${level.id}"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(GameStrings.deployButton(lang), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
