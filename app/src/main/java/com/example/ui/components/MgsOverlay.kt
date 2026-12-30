package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

private val CodecGreen = Color(0xFF7CFFB0)

/** Odprawa przez Codec przed akcją i wykrzyknik, gdy zaczyna się pościg. */
@Composable
fun MgsOverlay(levelKey: Any, isPrep: Boolean, chasing: Boolean, polish: Boolean) {
    var line by rememberSaveable(levelKey.toString()) { mutableIntStateOf(0) }
    var alert by remember { mutableStateOf(false) }
    LaunchedEffect(chasing) {
        alert = chasing
        if (chasing) {
            delay(1100)
            alert = false
        }
    }

    val lines = if (polish) listOf(
        "DOWÓDZTWO" to "Kevin, tu Codec. Dwóch intruzów krąży wokół domu. Jesteś sam.",
        "KEVIN" to "Sam? To mój dom. I znam w nim każdą skrzypiącą deskę.",
        "DOWÓDZTWO" to "Zbierz sprzęt, rozstaw pułapki i nie daj się zobaczyć.",
        "KEVIN" to "Przyjąłem. Zaczynam Operację Wigilia.",
    ) else listOf(
        "COMMAND" to "Kevin, do you copy? Two intruders are circling the house. You are alone.",
        "KEVIN" to "Alone? This is my house. I know every creaky board.",
        "COMMAND" to "Gather gear, set your traps and stay out of sight.",
        "KEVIN" to "Copy that. Starting Operation Christmas Eve.",
    )

    if (isPrep && line < lines.size) {
        val (who, text) = lines[line]
        Box(
            Modifier.fillMaxSize().zIndex(10f).background(Color(0xE6030A07)).clickable { line++ },
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.padding(24.dp).border(1.dp, CodecGreen).padding(18.dp)) {
                Text("CODEC  140.85", color = CodecGreen, fontFamily = FontFamily.Monospace, fontSize = 22.sp)
                Spacer(Modifier.height(18.dp))
                Text(who, color = CodecGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(text, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 17.sp)
                Spacer(Modifier.height(18.dp))
                Text(if (polish) "▶ dotknij" else "▶ tap", color = CodecGreen.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }
    }

    if (alert) {
        Box(Modifier.fillMaxSize().zIndex(9f), contentAlignment = Alignment.Center) {
            Text("!", color = Color(0xFFFF3B30), fontSize = 160.sp, fontWeight = FontWeight.Black)
        }
    }
}
