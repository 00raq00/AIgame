package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.GameStrings
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.GameUiState
import com.example.game.model.GraphicsQuality
import com.example.ui.theme.BlueprintBorder
import com.example.ui.theme.BlueprintCard
import com.example.ui.theme.BlueprintElevated
import com.example.ui.theme.BlueprintSlate
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.MgsHudHairline
import com.example.ui.theme.MgsOliveKhaki
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan

@Composable
internal fun PauseOverlay(
    levelTitle: String,
    soundEnabled: Boolean,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    graphicsQuality: GraphicsQuality,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    autoFollowCamera: Boolean,
    onToggleAutoFollowCamera: () -> Unit,
    onToggleSound: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    ModalScrim {
        Card(
            colors = CardDefaults.cardColors(containerColor = BlueprintSlate.copy(alpha = 0.96f)),
            border = BorderStroke(1.2.dp, MgsHudHairline),
            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = MgsOliveKhaki, modifier = Modifier.size(34.dp))
                Text(GameStrings.pauseTitle(lang), style = MaterialTheme.typography.headlineSmall, color = FrostWhite)
                Text(levelTitle, style = MaterialTheme.typography.bodyMedium, color = FrostMuted)
                LanguageSelectorRow(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                )
                GraphicsQualitySelectorRow(
                    currentQuality = graphicsQuality,
                    language = currentLanguage,
                    onSelectQuality = onSelectGraphicsQuality,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = MgsOliveKhaki, contentColor = MidnightNavy),
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button"),
                ) {
                    Text(GameStrings.resume(lang), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onToggleAutoFollowCamera,
                    border = BorderStroke(1.2.dp, if (autoFollowCamera) MgsOliveKhaki else BlueprintBorder),
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_auto_turn_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        tint = if (autoFollowCamera) MgsOliveKhaki else FrostMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = GameStrings.autoTurnShort(lang, autoFollowCamera),
                        color = if (autoFollowCamera) MgsOliveKhaki else FrostWhite,
                    )
                }
                OutlinedButton(
                    onClick = onToggleSound,
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sound_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(GameStrings.soundStatus(lang, soundEnabled))
                }
                OutlinedButton(
                    onClick = onRestart,
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(GameStrings.retryLevel(lang))
                }
                OutlinedButton(
                    onClick = onQuit,
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_quit_button"),
                ) {
                    Text(GameStrings.backToHq(lang))
                }
            }
        }
    }
}

@Composable
internal fun VictoryOverlay(
    state: GameUiState,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    ModalScrim {
        Card(
            colors = CardDefaults.cardColors(containerColor = BlueprintSlate.copy(alpha = 0.96f)),
            border = BorderStroke(1.8.dp, MgsOliveKhaki),
            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (idx < state.earnedStars) HolidayAmber else BlueprintCard,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                Text(
                    text = GameStrings.victoryTitle(lang),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MgsOliveKhaki,
                )
                Text(
                    text = GameStrings.victoryQuote(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostMuted,
                )
                Surface(
                    color = BlueprintElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatRow(GameStrings.statScore(lang), "${state.score}", HolidayAmber)
                        StatRow(GameStrings.statTrapsTriggered(lang), "${state.trapsTriggered}", TacticalCyan)
                        StatRow(GameStrings.statBestCombo(lang), "${state.maxCombo}x", EvergreenPine)
                        StatRow(GameStrings.statTimesSpotted(lang), "${state.timesSpotted}", FrostWhite)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        colors = ButtonDefaults.buttonColors(containerColor = MgsOliveKhaki, contentColor = MidnightNavy),
                        shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("next_level_button"),
                    ) {
                        Text(GameStrings.nextMission(lang), style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedButton(
                    onClick = onRestart,
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("victory_replay_button"),
                ) {
                    Text(GameStrings.retryLevel(lang))
                }
                OutlinedButton(
                    onClick = onQuit,
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("victory_hq_button"),
                ) {
                    Text(GameStrings.backToHq(lang))
                }
            }
        }
    }
}

@Composable
internal fun DefeatOverlay(
    reason: String,
    score: Int,
    onRestart: () -> Unit,
    onQuit: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    ModalScrim {
        Card(
            colors = CardDefaults.cardColors(containerColor = BlueprintSlate.copy(alpha = 0.96f)),
            border = BorderStroke(1.8.dp, McCallisterCrimson),
            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = GameStrings.defeatTitle(lang),
                    style = MaterialTheme.typography.headlineSmall,
                    color = McCallisterCrimson,
                )
                Text(
                    text = reason.ifBlank { GameStrings.defeatTitle(lang) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostWhite,
                )
                Text(
                    text = GameStrings.defeatTip(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostMuted,
                )
                Text("${GameStrings.statScore(lang)}: $score", style = MaterialTheme.typography.labelLarge, color = HolidayAmber)
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = HolidayAmber, contentColor = MidnightNavy),
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("defeat_retry_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(GameStrings.retryLevel(lang), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onQuit,
                    shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("defeat_hq_button"),
                ) {
                    Text(GameStrings.backToHq(lang))
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FrostMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ModalScrim(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC06090D))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
