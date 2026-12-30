package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.draw.clip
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
import com.example.game.i18n.LevelContentLocalization
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.TrapType
import com.example.ui.theme.BlueprintBorder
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
fun TrapCodexScreen(
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val lang = LocalAppLanguage.current

    val blueprintPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_battle_plan_art_1798445517953)
    } else {
        null
    }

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
                modifier = Modifier.testTag("codex_back_button"),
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
                    text = GameStrings.trapCodex(lang),
                    style = MaterialTheme.typography.headlineSmall,
                    color = FrostWhite,
                )
                Text(
                    text = GameStrings.trapCodexSubtitle(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostMuted,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BlueprintBorder),
                    colors = CardDefaults.cardColors(containerColor = BlueprintSlate),
                ) {
                    AsyncImage(
                        model = R.drawable.img_battle_plan_art_1798445517953,
                        contentDescription = stringResource(R.string.cd_battle_plan),
                        placeholder = blueprintPainter,
                        error = blueprintPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(20.dp)),
                    )
                }
            }

            items(TrapType.entries, key = { it.id }) { trap ->
                TrapBlueprintCard(trap, lang)
            }
        }
    }
}

@Composable
private fun TrapBlueprintCard(trap: TrapType, lang: AppLanguage) {
    val loc = LevelContentLocalization.trapText(trap, lang)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BlueprintSlate),
        border = BorderStroke(1.dp, trap.accentColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = loc.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = FrostWhite,
                )
                Surface(
                    color = HolidayAmber.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = GameStrings.scrapUnit(lang, trap.cost),
                        style = MaterialTheme.typography.labelMedium,
                        color = HolidayAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "${GameStrings.filmRefPrefix(lang)}: ${loc.movieReference}",
                style = MaterialTheme.typography.labelSmall,
                color = trap.accentColor,
            )

            Text(
                text = loc.description,
                style = MaterialTheme.typography.bodyMedium,
                color = FrostMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (trap.damage > 0) {
                    StatChip(GameStrings.statDmg(lang, trap.damage), McCallisterCrimson)
                }
                if (trap.stunSec > 0f) {
                    StatChip(GameStrings.statStun(lang, trap.stunSec), HolidayAmber)
                }
                if (trap.slowSec > 0f) {
                    StatChip(GameStrings.statSlow(lang, trap.slowSec), EvergreenPine)
                }
                if (trap.blindSec > 0f) {
                    StatChip(GameStrings.statBlind(lang, trap.blindSec), TacticalCyan)
                }
                if (trap.isDecoy) {
                    StatChip(GameStrings.statCrossFloorLure(lang), TacticalCyan)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = GameStrings.placementHint(lang, trap.placementRule),
                    style = MaterialTheme.typography.labelSmall,
                    color = FrostMuted,
                )
                trap.bonusVs?.let { target ->
                    Text(
                        text = "+14 vs ${target.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EvergreenPine,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = BlueprintElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
