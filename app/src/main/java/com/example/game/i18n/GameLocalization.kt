package com.example.game.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.game.model.CameraMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.HidingSpotType
import com.example.game.model.LevelTheme
import com.example.game.model.TrapPlacementRule
import com.example.game.model.TrapType
import java.util.Locale

enum class AppLanguage(val code: String, val shortLabel: String, val nativeName: String) {
    PL("pl", "PL", "Polski"),
    DE("de", "DE", "Deutsch"),
    EN("en", "EN", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase(Locale.ROOT)) {
            "pl" -> PL
            "de" -> DE
            "en" -> EN
            else -> fromSystemLocale()
        }

        fun fromSystemLocale(): AppLanguage = when (Locale.getDefault().language.lowercase(Locale.ROOT)) {
            "pl" -> PL
            "de" -> DE
            else -> EN
        }
    }
}

object LanguagePrefs {
    private const val PREFS_NAME = "kevins_traps_prefs"
    private const val KEY_LANG = "app_language"

    fun load(context: Context): AppLanguage {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LANG, null)
        return if (saved == null) AppLanguage.EN else AppLanguage.fromCode(saved)
    }

    fun save(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, language.code)
            .apply()
    }
}

object GraphicsPrefs {
    private const val PREFS_NAME = "kevins_traps_prefs"
    private const val KEY_QUALITY = "graphics_quality"

    fun load(context: Context): GraphicsQuality {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_QUALITY, null)
        return GraphicsQuality.fromCode(saved)
    }

    fun save(context: Context, quality: GraphicsQuality) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUALITY, quality.code)
            .apply()
    }
}

object CameraPrefs {
    private const val PREFS_NAME = "kevins_traps_prefs"
    private const val KEY_AUTO_TURN = "auto_follow_camera"

    fun loadAutoTurn(context: Context): Boolean = false

    fun saveAutoTurn(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_TURN, enabled)
            .apply()
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }

/**
 * Runtime multi-language dictionary (Polish, German, English) so switching languages
 * inside the app immediately translates every screen, HUD element, camera mode, and overlay.
 */
object GameStrings {

    fun appName(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Pułapki Kevina"
        AppLanguage.DE -> "Kevins Fallen"
        AppLanguage.EN -> "Kevin's Traps"
    }

    fun heroSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "OPERACJA WIGILIA"
        AppLanguage.DE -> "OPERATION HEILIGABEND"
        AppLanguage.EN -> "OPERATION CHRISTMAS EVE"
    }

    fun heroTagline(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Broń dwupiętrowych lokacji kultowymi pułapkami, sprytnymi kryjówkami i skradaniem."
        AppLanguage.DE -> "Verteidige zweistöckige Häuser mit legendären Fallen, cleveren Verstecken und Schleichtechnik."
        AppLanguage.EN -> "Defend two-story locations with iconic traps, clever hiding spots, and stealth tactics."
    }

    fun playLevelOne(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Graj Poziom 1: Dom McCallisterów"
        AppLanguage.DE -> "Level 1 starten: McCallister-Haus"
        AppLanguage.EN -> "Play Level 1: McCallister House"
    }

    fun campaignLevels(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Poziomy Kampanii"
        AppLanguage.DE -> "Kampagnen-Level"
        AppLanguage.EN -> "Campaign Levels"
    }

    fun clearedProgress(lang: AppLanguage, done: Int, total: Int): String = when (lang) {
        AppLanguage.PL -> "Ukończono $done/$total"
        AppLanguage.DE -> "$done/$total abgeschlossen"
        AppLanguage.EN -> "$done/$total Cleared"
    }

    fun trapCodex(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Księga Pułapek"
        AppLanguage.DE -> "Fallen-Baupläne"
        AppLanguage.EN -> "Trap Blueprints"
    }

    fun trapCodexCount(lang: AppLanguage, count: Int): String = when (lang) {
        AppLanguage.PL -> "$count Filmowych Pułapek"
        AppLanguage.DE -> "$count Film-Fallen & Kombos"
        AppLanguage.EN -> "$count Movie Traps & Combos"
    }

    fun trapCodexSubtitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Kultowe konstrukcje Kevina i taktyczne kombinacje"
        AppLanguage.DE -> "Kevins legendäre Konstruktionen & taktische Kombos"
        AppLanguage.EN -> "Kevin's movie-inspired contraptions & tactical synergies"
    }

    fun languageLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Język"
        AppLanguage.DE -> "Sprache"
        AppLanguage.EN -> "Language"
    }

    fun battlePlanHeader(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "PLAN OBRONY KEVINA"
        AppLanguage.DE -> "KEVINS SCHLACHTPLAN"
        AppLanguage.EN -> "BATTLE PLAN BRIEFING"
    }

    fun briefing1Title(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "8 unikalnych dwupiętrowych lokacji"
        AppLanguage.DE -> "8 einzigartige zweistöckige Orte"
        AppLanguage.EN -> "8 Unique Two-Story Locations"
    }

    fun briefing1Body(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Przełączaj parter i piętro, aby zastawiać pułapki przy drzwiach, korytarzach i schodach. Harry i Marv patrolują oba piętra."
        AppLanguage.DE -> "Wechsle zwischen EG und OG, um Türen, Flure und Treppen mit Fallen zu sichern. Harry & Marv patrouillieren auf beiden Etagen."
        AppLanguage.EN -> "Toggle 1F & 2F to rig doors, hallways, and staircases. Harry & Marv patrol both floors using A* pathfinding."
    }

    fun briefing2Title(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Widok z oczu (FPP) i zza postaci (TPP)"
        AppLanguage.DE -> "Ego-Perspektive (FPP) & Verfolgerkamera (TPP)"
        AppLanguage.EN -> "First-Person (FPP) & Behind-Character Views"
    }

    fun briefing2Body(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Przełączaj kamerę między widokiem z oczu Kevina, kamerą zza pleców i taktyczną mapą. Chowaj się w szafach i pod łóżkami!"
        AppLanguage.DE -> "Schalte jederzeit zwischen Kevins Ego-Sicht, der Verfolgerkamera und der Taktikkarte um. Verstecke dich in Schränken und unter Betten!"
        AppLanguage.EN -> "Switch seamlessly between Kevin's eye-level POV, behind-the-back chase camera, and tactical dollhouse map. Hide in closets & under beds!"
    }

    fun briefing3Title(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Łącz kultowe kombosy z filmu"
        AppLanguage.DE -> "Verkette legendäre Film-Kombos"
        AppLanguage.EN -> "Chain Iconic Movie Combos"
    }

    fun briefing3Body(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Rozsyp klocki Lego, zawieś puszki z farbą i spadające żelazko, a potem zwab bandytów wabikiem TV po potrójne obrażenia!"
        AppLanguage.DE -> "Verstreue Legosteine, hänge Farbdosen und das fallende Bügeleisen auf und locke Einbrecher mit dem TV-Köder in 3x-Kombos!"
        AppLanguage.EN -> "Scatter Lego Bricks, rig Swinging Paint Cans & Falling Irons, then blast TV Lures to pull bandits into 3x damage chains!"
    }

    fun campaignSubtitle(lang: AppLanguage, count: Int): String = when (lang) {
        AppLanguage.PL -> "Wszystkie $count unikalnych lokacji odblokowane"
        AppLanguage.DE -> "Alle $count einzigartigen Schauplätze freigeschaltet"
        AppLanguage.EN -> "All $count unique Home Alone locations unlocked"
    }

    fun levelBadge(lang: AppLanguage, id: Int): String = when (lang) {
        AppLanguage.PL -> "POZ $id"
        AppLanguage.DE -> "LVL $id"
        AppLanguage.EN -> "LVL $id"
    }

    fun deployButton(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Graj"
        AppLanguage.DE -> "Starten"
        AppLanguage.EN -> "Deploy"
    }

    fun levelMetaLine(lang: AppLanguage, stairs: Int, hiding: Int, scrap: Int): String = when (lang) {
        AppLanguage.PL -> "2P • $stairs Schody • $hiding Kryjówek • $scrap Złomu"
        AppLanguage.DE -> "2E • $stairs Treppen • $hiding Verstecke • $scrap Teile"
        AppLanguage.EN -> "2F • $stairs Stairs • $hiding Hiding • $scrap Scrap"
    }

    fun floorShort(lang: AppLanguage, floor: Int): String = when (lang) {
        AppLanguage.PL -> if (floor == 0) "1P" else "2P"
        AppLanguage.DE -> if (floor == 0) "EG" else "OG"
        AppLanguage.EN -> if (floor == 0) "1F" else "2F"
    }

    fun scrapUnit(lang: AppLanguage, amount: Int): String = when (lang) {
        AppLanguage.PL -> "$amount Złom"
        AppLanguage.DE -> "$amount Teile"
        AppLanguage.EN -> "$amount Scrap"
    }

    fun cameraModeLabel(lang: AppLanguage, mode: CameraMode): String = when (lang) {
        AppLanguage.PL -> when (mode) {
            CameraMode.OVERVIEW -> "Mapa"
            CameraMode.THIRD_PERSON -> "Zza postaci"
            CameraMode.FIRST_PERSON -> "Z oczu"
        }
        AppLanguage.DE -> when (mode) {
            CameraMode.OVERVIEW -> "Karte"
            CameraMode.THIRD_PERSON -> "Verfolger"
            CameraMode.FIRST_PERSON -> "Ego-Sicht"
        }
        AppLanguage.EN -> when (mode) {
            CameraMode.OVERVIEW -> "MAP"
            CameraMode.THIRD_PERSON -> "OTS"
            CameraMode.FIRST_PERSON -> "FPV"
        }
    }

    fun prepTime(lang: AppLanguage, seconds: Int): String = when (lang) {
        AppLanguage.PL -> "PRZYGOTOWANIE: ${seconds}s"
        AppLanguage.DE -> "VORBEREITUNG: ${seconds}s"
        AppLanguage.EN -> "PREP TIME: ${seconds}s"
    }

    fun prepHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Zbieraj domowe przedmioty (darmowe pułapki +25%) i zastawiaj podłogi oraz schody."
        AppLanguage.DE -> "Sammle Haushaltsgegenstände (Gratis-Fallen +25%) und sichere Böden & Treppen."
        AppLanguage.EN -> "Collect glowing items for free +25% traps & rig floors, doors, or stairs."
    }

    fun startRaid(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Start Nalotu!"
        AppLanguage.DE -> "Überfall starten!"
        AppLanguage.EN -> "Start Raid!"
    }

    fun safeBadge(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "UKRYTY"
        AppLanguage.DE -> "SICHER"
        AppLanguage.EN -> "SAFE"
    }

    fun actionHide(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Schowaj"
        AppLanguage.DE -> "Verstecken"
        AppLanguage.EN -> "Hide"
    }

    fun actionEmerge(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wyjdź"
        AppLanguage.DE -> "Raus"
        AppLanguage.EN -> "Emerge"
    }

    fun actionSneak(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Skradaj"
        AppLanguage.DE -> "Schleichen"
        AppLanguage.EN -> "Sneak"
    }

    fun actionSprint(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Bieg"
        AppLanguage.DE -> "Sprint"
        AppLanguage.EN -> "Sprint"
    }

    fun actionStairs(lang: AppLanguage, targetFloor: Int?): String = when (lang) {
        AppLanguage.PL -> when (targetFloor) {
            1 -> "Na 2P"
            0 -> "Na 1P"
            else -> "Schody"
        }
        AppLanguage.DE -> when (targetFloor) {
            1 -> "Ins OG"
            0 -> "Ins EG"
            else -> "Treppe"
        }
        AppLanguage.EN -> when (targetFloor) {
            1 -> "Go 2F"
            0 -> "Go 1F"
            else -> "Stairs"
        }
    }

    fun actionLure(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wabik TV"
        AppLanguage.DE -> "TV-Köder"
        AppLanguage.EN -> "Trigger Lure"
    }

    fun hidingSpotLabel(lang: AppLanguage, type: HidingSpotType): String = when (lang) {
        AppLanguage.PL -> when (type) {
            HidingSpotType.CLOSET -> "Szafa"
            HidingSpotType.BED -> "Pod łóżko"
            HidingSpotType.CHRISTMAS_TREE -> "Choinka"
            HidingSpotType.LAUNDRY_HAMPER -> "Kosz na pranie"
        }
        AppLanguage.DE -> when (type) {
            HidingSpotType.CLOSET -> "Schrank"
            HidingSpotType.BED -> "Unters Bett"
            HidingSpotType.CHRISTMAS_TREE -> "Weihnachtsbaum"
            HidingSpotType.LAUNDRY_HAMPER -> "Wäschekorb"
        }
        AppLanguage.EN -> type.label
    }

    fun themeLabel(lang: AppLanguage, theme: LevelTheme): String = when (lang) {
        AppLanguage.PL -> when (theme) {
            LevelTheme.MCCALLISTER_MANSION -> "Rezydencja"
            LevelTheme.BASEMENT_WORKSHOP -> "Piwnica i Piec"
            LevelTheme.ATTIC_AND_WING -> "Strych i Oranżeria"
            LevelTheme.PLAZA_HOTEL_SUITE -> "Hotel Plaza"
            LevelTheme.DUNCANS_TOY_CHEST -> "Sklep z Zabawkami"
            LevelTheme.NEW_YORK_BROWNSTONE -> "Kamienica NY"
        }
        AppLanguage.DE -> when (theme) {
            LevelTheme.MCCALLISTER_MANSION -> "Villa McCallister"
            LevelTheme.BASEMENT_WORKSHOP -> "Keller & Heizofen"
            LevelTheme.ATTIC_AND_WING -> "Dachboden & Flügel"
            LevelTheme.PLAZA_HOTEL_SUITE -> "Plaza Penthouse"
            LevelTheme.DUNCANS_TOY_CHEST -> "Spielzeugladen"
            LevelTheme.NEW_YORK_BROWNSTONE -> "NY Stadthaus"
        }
        AppLanguage.EN -> theme.label
    }

    fun placementHint(lang: AppLanguage, rule: TrapPlacementRule): String = when (lang) {
        AppLanguage.PL -> when (rule) {
            TrapPlacementRule.FLOOR_ONLY -> "Ustaw na otwartej podłodze"
            TrapPlacementRule.FLOOR_AND_STAIRS -> "Ustaw na podłodze lub SCHODACH"
            TrapPlacementRule.DOOR_ONLY -> "Zamontuj w futrynie drzwi"
            TrapPlacementRule.UPPER_STAIRS -> "Zawieś na schodach lub podeście"
            TrapPlacementRule.ANY_WALKABLE -> "Ustaw na podłodze, w drzwiach lub na podeście"
        }
        AppLanguage.DE -> when (rule) {
            TrapPlacementRule.FLOOR_ONLY -> "Auf freiem Boden platzieren"
            TrapPlacementRule.FLOOR_AND_STAIRS -> "Auf Boden oder TREPPEN platzieren"
            TrapPlacementRule.DOOR_ONLY -> "Am Türrahmen anbringen"
            TrapPlacementRule.UPPER_STAIRS -> "An Treppen oder Treppenabsatz anbringen"
            TrapPlacementRule.ANY_WALKABLE -> "Auf Boden, Türen oder Absätzen platzieren"
        }
        AppLanguage.EN -> rule.hint
    }

    fun craftedKitBadge(lang: AppLanguage, count: Int): String = when (lang) {
        AppLanguage.PL -> "×$count ZESTAW"
        AppLanguage.DE -> "×$count SET"
        AppLanguage.EN -> "×$count KIT"
    }

    fun pauseTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "PAUZA MISJI"
        AppLanguage.DE -> "MISSION PAUSIERT"
        AppLanguage.EN -> "MISSION PAUSED"
    }

    fun resume(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wznów"
        AppLanguage.DE -> "Weiter"
        AppLanguage.EN -> "Resume"
    }

    fun soundStatus(lang: AppLanguage, enabled: Boolean): String = when (lang) {
        AppLanguage.PL -> if (enabled) "Dźwięk: WŁ." else "Dźwięk: WYŁ."
        AppLanguage.DE -> if (enabled) "Ton: AN" else "Ton: AUS"
        AppLanguage.EN -> if (enabled) "Sound: ON" else "Sound: OFF"
    }

    fun retryLevel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Powtórz poziom"
        AppLanguage.DE -> "Level neu starten"
        AppLanguage.EN -> "Retry Level"
    }

    fun nextMission(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Następna misja"
        AppLanguage.DE -> "Nächste Mission"
        AppLanguage.EN -> "Next Mission"
    }

    fun backToHq(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Powrót do bazy"
        AppLanguage.DE -> "Zurück zum HQ"
        AppLanguage.EN -> "Back to HQ"
    }

    fun victoryTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Mokrzy Bandyci pokonani!"
        AppLanguage.DE -> "Feuchte Banditen besiegt!"
        AppLanguage.EN -> "Wet Bandits Defeated!"
    }

    fun victoryQuote(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "„To jest mój dom, muszę go bronić!”"
        AppLanguage.DE -> "„Das ist mein Haus, ich muss es verteidigen!“"
        AppLanguage.EN -> "\"This is my house, I have to defend it!\""
    }

    fun defeatTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Złapany przez włamywaczy!"
        AppLanguage.DE -> "Von den Einbrechern erwischt!"
        AppLanguage.EN -> "Caught by the Bandits!"
    }

    fun defeatTip(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wskazówka: Ukryj się w szafie lub pod łóżkiem, zanim sięgnie Cię latarka, i użyj wabika TV, aby zwabić bandytów w pułapki!"
        AppLanguage.DE -> "Tipp: Verstecke dich in Schränken oder unter Betten, bevor dich Taschenlampen erfassen, und locke Banditen per TV-Köder in Fallen!"
        AppLanguage.EN -> "Tip: Duck into Closets or under Beds before their flashlights spot you, and trigger TV Lures to lead them into Paint Cans!"
    }

    fun statScore(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wynik"
        AppLanguage.DE -> "Punkte"
        AppLanguage.EN -> "Total Score"
    }

    fun statTrapsTriggered(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Uruchomione pułapki"
        AppLanguage.DE -> "Ausgelöste Fallen"
        AppLanguage.EN -> "Traps Triggered"
    }

    fun statBestCombo(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Najlepsze kombo"
        AppLanguage.DE -> "Beste Kombo"
        AppLanguage.EN -> "Best Trap Combo"
    }

    fun statTimesSpotted(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wykrycia"
        AppLanguage.DE -> "Entdeckt"
        AppLanguage.EN -> "Times Spotted"
    }

    fun filmRefPrefix(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Nawiązanie z filmu"
        AppLanguage.DE -> "Film-Referenz"
        AppLanguage.EN -> "Film Reference"
    }

    fun statDmg(lang: AppLanguage, dmg: Int): String = when (lang) {
        AppLanguage.PL -> "OBR $dmg"
        AppLanguage.DE -> "SCHADEN $dmg"
        AppLanguage.EN -> "DMG $dmg"
    }

    fun statStun(lang: AppLanguage, sec: Float): String = when (lang) {
        AppLanguage.PL -> "OGŁUSZ ${sec}s"
        AppLanguage.DE -> "BETÄUBT ${sec}s"
        AppLanguage.EN -> "STUN ${sec}s"
    }

    fun statSlow(lang: AppLanguage, sec: Float): String = when (lang) {
        AppLanguage.PL -> "SPOWOLN. ${sec}s"
        AppLanguage.DE -> "LANGSAM ${sec}s"
        AppLanguage.EN -> "SLOW ${sec}s"
    }

    fun statBlind(lang: AppLanguage, sec: Float): String = when (lang) {
        AppLanguage.PL -> "OŚLEP. ${sec}s"
        AppLanguage.DE -> "BLIND ${sec}s"
        AppLanguage.EN -> "BLIND ${sec}s"
    }

    fun statCrossFloorLure(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "WABIK NA 2 PIĘTRA"
        AppLanguage.DE -> "ETAGEN-KÖDER"
        AppLanguage.EN -> "CROSS-FLOOR LURE"
    }

    fun graphicsLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Jakość grafiki"
        AppLanguage.DE -> "Grafikqualität"
        AppLanguage.EN -> "Graphics Quality"
    }

    fun graphicsQualityName(lang: AppLanguage, quality: GraphicsQuality): String = when (quality) {
        GraphicsQuality.STANDARD -> when (lang) {
            AppLanguage.PL -> "Standard"
            AppLanguage.DE -> "Standard"
            AppLanguage.EN -> "Standard"
        }
        GraphicsQuality.ULTRA_4K -> "Ultra"
    }

    fun graphicsQualityDesc(lang: AppLanguage, quality: GraphicsQuality): String = when (quality) {
        GraphicsQuality.STANDARD -> when (lang) {
            AppLanguage.PL -> "Klasyczny wygląd • wyższa wydajność"
            AppLanguage.DE -> "Klassischer Modus • hohe Leistung"
            AppLanguage.EN -> "Classic mode • lighter performance"
        }
        GraphicsQuality.ULTRA_4K -> when (lang) {
            AppLanguage.PL -> "Pełna rozdzielczość • MSAA 4x • dokładniejsze cienie"
            AppLanguage.DE -> "Volle Auflösung • 4x MSAA • feinere Schatten"
            AppLanguage.EN -> "Native resolution • 4x MSAA • finer shadows"
        }
    }

    fun graphicsShortBadge(quality: GraphicsQuality): String = when (quality) {
        GraphicsQuality.STANDARD -> "SD"
        GraphicsQuality.ULTRA_4K -> "4K"
    }

    fun autoTurnLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Auto-obrót kamery"
        AppLanguage.DE -> "Auto-Kamera drehen"
        AppLanguage.EN -> "Auto-Turn Camera"
    }

    fun autoTurnDesc(lang: AppLanguage, enabled: Boolean): String = when (lang) {
        AppLanguage.PL -> if (enabled) {
            "Kamera sama skręca w widoku zza postaci i z oczu"
        } else {
            "Ręczne obracanie kamery palcem na ekranie"
        }
        AppLanguage.DE -> if (enabled) {
            "Kamera dreht in Verfolger- & Ego-Sicht automatisch mit"
        } else {
            "Kamera manuell per Wischen drehen"
        }
        AppLanguage.EN -> if (enabled) {
            "Camera turns automatically in Behind & 1st Person views"
        } else {
            "Rotate camera manually by swiping the viewport"
        }
    }

    fun autoTurnShort(lang: AppLanguage, enabled: Boolean): String = when (lang) {
        AppLanguage.PL -> if (enabled) "Auto-obrót: WŁ." else "Auto-obrót: WYŁ."
        AppLanguage.DE -> if (enabled) "Auto-Dreh: AN" else "Auto-Dreh: AUS"
        AppLanguage.EN -> if (enabled) "Auto-Turn: ON" else "Auto-Turn: OFF"
    }

    fun autoTurnChip(lang: AppLanguage, enabled: Boolean): String = when (lang) {
        AppLanguage.PL -> if (enabled) "Auto-obrót" else "Ręczna"
        AppLanguage.DE -> if (enabled) "Auto-Dreh" else "Manuell"
        AppLanguage.EN -> if (enabled) "Auto-Turn" else "Manual"
    }

    fun radarAlert(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "ALARM"
        AppLanguage.DE -> "ALARM"
        AppLanguage.EN -> "ALERT"
    }

    fun radarCaution(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "UWAGA"
        AppLanguage.DE -> "VORSICHT"
        AppLanguage.EN -> "CAUTION"
    }

    fun radarTitle(lang: AppLanguage, floor: Int): String = when (lang) {
        AppLanguage.PL -> "RADAR ${floorShort(lang, floor)}"
        AppLanguage.DE -> "RADAR ${floorShort(lang, floor)}"
        AppLanguage.EN -> "SOLITON ${floorShort(lang, floor)}"
    }

    fun radarLive(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "NA ŻYWO"
        AppLanguage.DE -> "LIVE"
        AppLanguage.EN -> "LIVE"
    }

    fun hudLife(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "ŻYCIE"
        AppLanguage.DE -> "LEBEN"
        AppLanguage.EN -> "LIFE"
    }

    fun hudCamo(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "KAMUFLAŻ"
        AppLanguage.DE -> "TARNUNG"
        AppLanguage.EN -> "CAMO"
    }

    fun hudPhaseInfiltration(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "INFILTRACJA"
        AppLanguage.DE -> "INFILTRATION"
        AppLanguage.EN -> "INFILTRATION"
    }

    fun hudPhaseEvasion(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "UNIK"
        AppLanguage.DE -> "AUSWEICHEN"
        AppLanguage.EN -> "EVASION"
    }

    fun hudTraps(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "PUŁAPKI"
        AppLanguage.DE -> "FALLEN"
        AppLanguage.EN -> "TRAPS"
    }

    fun hudShoulderShort(rightShoulder: Boolean): String = if (rightShoulder) "R" else "L"

    fun cdSwapShoulder(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Zmień ramię kamery"
        AppLanguage.DE -> "Kameraschulter wechseln"
        AppLanguage.EN -> "Swap Camera Shoulder"
    }

    fun cdToggleTraps(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Pokaż lub ukryj pasek pułapek"
        AppLanguage.DE -> "Fallenleiste umschalten"
        AppLanguage.EN -> "Toggle Trap Quick-Slots"
    }

    fun cdRotateCamera(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Obróć kamerę 3D"
        AppLanguage.DE -> "3D-Kamera drehen"
        AppLanguage.EN -> "Rotate 3D Camera"
    }

    fun cdSwitchCamera(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Zmień kamerę 3D"
        AppLanguage.DE -> "3D-Kamera wechseln"
        AppLanguage.EN -> "Switch 3D Camera Perspective"
    }

    fun bannerCameraSwitched(lang: AppLanguage, mode: CameraMode): String = when (lang) {
        AppLanguage.PL -> "Kamera: ${cameraModeLabel(lang, mode)}"
        AppLanguage.DE -> "Kamera: ${cameraModeLabel(lang, mode)}"
        AppLanguage.EN -> "Camera: ${cameraModeLabel(lang, mode)}"
    }

    fun bannerEmergedFromHiding(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wyszedłeś z kryjówki"
        AppLanguage.DE -> "Aus dem Versteck gekommen"
        AppLanguage.EN -> "Emerged from hiding"
    }

    fun quipSawYouHide(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Widziałem, jak tam włazisz!"
        AppLanguage.DE -> "Ich hab dich da reingehen sehen!"
        AppLanguage.EN -> "I saw you hide in there!"
    }

    fun bannerSeenHiding(lang: AppLanguage, spotLabel: String): String = when (lang) {
        AppLanguage.PL -> "Uwaga! Zobaczyli, jak chowasz się w: $spotLabel!"
        AppLanguage.DE -> "Achtung! Sie haben dich gesehen: $spotLabel!"
        AppLanguage.EN -> "Watch out! They saw you duck into $spotLabel!"
    }

    fun bannerHiddenSafely(lang: AppLanguage, spotLabel: String): String = when (lang) {
        AppLanguage.PL -> "Bezpiecznie ukryty: $spotLabel"
        AppLanguage.DE -> "Sicher versteckt: $spotLabel"
        AppLanguage.EN -> "Hidden safely in $spotLabel"
    }

    fun bannerMovedFloor(lang: AppLanguage, floor: Int): String = when (lang) {
        AppLanguage.PL -> if (floor == 1) "Przejście na piętro (2P)" else "Przejście na parter (1P)"
        AppLanguage.DE -> if (floor == 1) "Ins Obergeschoss (OG)" else "Ins Erdgeschoss (EG)"
        AppLanguage.EN -> if (floor == 1) "Moved to Upper Floor (2F)" else "Moved to Ground Floor (1F)"
    }

    fun bannerFloorShort(lang: AppLanguage, floor: Int): String = when (lang) {
        AppLanguage.PL -> if (floor == 1) "Piętro (2P)" else "Parter (1P)"
        AppLanguage.DE -> if (floor == 1) "Obergeschoss (OG)" else "Erdgeschoss (EG)"
        AppLanguage.EN -> if (floor == 1) "Upstairs (2F)" else "Ground Floor (1F)"
    }

    fun lureFloatingQuote(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "„Reszty nie trzeba!”"
        AppLanguage.DE -> "„Behalt den Rest!”"
        AppLanguage.EN -> "\"Keep the change!\""
    }

    fun quipLureHeard(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Chyba mają tam imprezę!"
        AppLanguage.DE -> "Da drüben ist wohl Party!"
        AppLanguage.EN -> "Sounds like a party over there!"
    }

    fun bannerLureTriggered(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wabik TV uruchomiony! Bandyci idą do dźwięku!"
        AppLanguage.DE -> "TV-Köder aktiviert! Banditen laufen zum Ton!"
        AppLanguage.EN -> "Gangster Movie Lure triggered! Bandits are heading toward the stereo!"
    }

    fun bannerTrapRemovedKit(lang: AppLanguage, trapName: String): String = when (lang) {
        AppLanguage.PL -> "Usunięto: $trapName (+1 Zestaw)"
        AppLanguage.DE -> "Entfernt: $trapName (+1 Set)"
        AppLanguage.EN -> "Removed $trapName (+1 Kit)"
    }

    fun bannerTrapRemovedScrap(lang: AppLanguage, trapName: String, cost: Int): String = when (lang) {
        AppLanguage.PL -> "Usunięto: $trapName (+$cost Złom)"
        AppLanguage.DE -> "Entfernt: $trapName (+$cost Teile)"
        AppLanguage.EN -> "Removed $trapName (+$cost Scrap)"
    }

    fun floatingPickupKit(lang: AppLanguage, shortName: String): String = when (lang) {
        AppLanguage.PL -> "+1 Zestaw: $shortName!"
        AppLanguage.DE -> "+1 Set: $shortName!"
        AppLanguage.EN -> "+1 $shortName Kit!"
    }

    fun floatingPickupScrap(lang: AppLanguage, amount: Int): String = when (lang) {
        AppLanguage.PL -> "+$amount Złomu!"
        AppLanguage.DE -> "+$amount Teile!"
        AppLanguage.EN -> "+$amount Scrap!"
    }

    fun bannerCollectedCratePrep(lang: AppLanguage, itemName: String): String = when (lang) {
        AppLanguage.PL -> "Zebrano: $itemName! Darmowa pułapka (+25% OBR)!"
        AppLanguage.DE -> "Gesammelt: $itemName! Gratis-Falle (+25% SCHADEN)!"
        AppLanguage.EN -> "Collected $itemName! Ready to construct for FREE (+25% DMG)!"
    }

    fun bannerCollectedCrateLive(lang: AppLanguage, itemName: String, trapName: String): String = when (lang) {
        AppLanguage.PL -> "Zebrano: $itemName! Zbuduj $trapName za DARMO!"
        AppLanguage.DE -> "Gesammelt: $itemName! Baue $trapName GRATIS!"
        AppLanguage.EN -> "Collected $itemName! Construct $trapName FREE!"
    }

    fun bannerNotEnoughScrap(lang: AppLanguage, cost: Int): String = when (lang) {
        AppLanguage.PL -> "Za mało złomu! Potrzeba $cost — zbieraj przedmioty w pokojach!"
        AppLanguage.DE -> "Zu wenig Teile! Brauche $cost — sammle Gegenstände!"
        AppLanguage.EN -> "Not enough Scrap! Need $cost — collect household items in rooms!"
    }

    fun bannerEmergeBeforeTrap(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Wyjdź z kryjówki, zanim zastawisz pułapkę!"
        AppLanguage.DE -> "Verlasse das Versteck, bevor du Fallen legst!"
        AppLanguage.EN -> "Emerge from hiding before setting traps!"
    }

    fun bannerMovingToConstruct(lang: AppLanguage, trapName: String): String = when (lang) {
        AppLanguage.PL -> "Podchodzenie, by ustawić: $trapName..."
        AppLanguage.DE -> "Gehe näher für: $trapName..."
        AppLanguage.EN -> "Moving closer to construct $trapName..."
    }

    fun floatingTrapCrafted(lang: AppLanguage, shortName: String): String = when (lang) {
        AppLanguage.PL -> "Zbudowano $shortName (+25%)!"
        AppLanguage.DE -> "Gebaut: $shortName (+25%)!"
        AppLanguage.EN -> "Crafted $shortName (+25%)!"
    }

    fun floatingTrapArmed(lang: AppLanguage, shortName: String): String = when (lang) {
        AppLanguage.PL -> "Uzbrojono: $shortName!"
        AppLanguage.DE -> "Scharf: $shortName!"
        AppLanguage.EN -> "$shortName Armed!"
    }

    fun quipHeardFootsteps(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Ej, słyszałem kroki!"
        AppLanguage.DE -> "Hey, ich hab Schritte gehört!"
        AppLanguage.EN -> "Hey, I heard footsteps!"
    }

    fun quipSpottedKevin(lang: AppLanguage, isHarry: Boolean): String = when (lang) {
        AppLanguage.PL -> if (isHarry) "Tam jest ten dzieciak! Łapać go!" else "Harry! Znalazłem go!"
        AppLanguage.DE -> if (isHarry) "Da ist der Kleine! Schnapp ihn!" else "Harry! Ich hab ihn!"
        AppLanguage.EN -> if (isHarry) "There's the little kid! Get him!" else "Harry! I found him!"
    }

    fun quipLostKevin(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Gdzie on zniknął?!"
        AppLanguage.DE -> "Wo ist er hin?!"
        AppLanguage.EN -> "Where'd he go?!"
    }

    fun floatingComboTag(lang: AppLanguage, combo: Int): String = when (lang) {
        AppLanguage.PL -> " ${combo}x KOMBO!"
        AppLanguage.DE -> " ${combo}x KOMBO!"
        AppLanguage.EN -> " ${combo}x COMBO!"
    }

    fun floatingSlowTag(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> " SPOWOLN.!"
        AppLanguage.DE -> " LANGSAM!"
        AppLanguage.EN -> " SLOW!"
    }

    fun bannerStairKnockdown(lang: AppLanguage, banditName: String): String = when (lang) {
        AppLanguage.PL -> "TRAFIENIE! $banditName spadł ze schodów!"
        AppLanguage.DE -> "VOLLTREFFER! $banditName fiel die Treppe runter!"
        AppLanguage.EN -> "DIRECT HIT! $banditName tumbled down the stairs!"
    }

    fun quipGiveUp(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Poddaję się!! Dzwońcie na policję!!"
        AppLanguage.DE -> "Ich geb auf!! Ruft die Polizei!!"
        AppLanguage.EN -> "I give up!! Call the cops!!"
    }

    fun quipCaughtKevin(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Mam cię, mały!"
        AppLanguage.DE -> "Hab dich, Kleiner!"
        AppLanguage.EN -> "Gotcha, kid!"
    }

    fun defeatCaughtReason(lang: AppLanguage, catcherName: String): String = when (lang) {
        AppLanguage.PL -> "$catcherName złapał Kevina w domu McCallisterów!"
        AppLanguage.DE -> "$catcherName hat Kevin im McCallister-Haus erwischt!"
        AppLanguage.EN -> "$catcherName caught Kevin in the McCallister house!"
    }

    fun bannerCloseCall(lang: AppLanguage, catcherName: String): String = when (lang) {
        AppLanguage.PL -> "Było blisko! Kevin wyrwał się ($catcherName) — schowaj się szybko!"
        AppLanguage.DE -> "Knapp! Kevin entkam $catcherName — schnell verstecken!"
        AppLanguage.EN -> "Close call! Kevin slipped free from $catcherName — find a Closet or Bed fast!"
    }

    fun quipBanditStairs(lang: AppLanguage, goingUp: Boolean): String = when (lang) {
        AppLanguage.PL -> if (goingUp) "Sprawdź piętro!" else "Schodzę na dół!"
        AppLanguage.DE -> if (goingUp) "Oben nachsehen!" else "Ich geh nach unten!"
        AppLanguage.EN -> if (goingUp) "Check upstairs!" else "Heading downstairs!"
    }

    fun quipHeardCraftOrClick(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Co to za stukot?! Sprawdzam!"
        AppLanguage.DE -> "Was war das für ein Geräusch?!"
        AppLanguage.EN -> "What was that clatter?!"
    }

    fun quipHeardTrapImpact(lang: AppLanguage, isHarry: Boolean): String = when (lang) {
        AppLanguage.PL -> if (isHarry) "Marv?! Coś tam huknęło!" else "Harry?! Co to za hałas?!"
        AppLanguage.DE -> if (isHarry) "Marv?! Was war das?!" else "Harry?! Alles okay da?!"
        AppLanguage.EN -> if (isHarry) "Marv?! What was that crash?!" else "Harry?! Did you hear that?!"
    }

    fun quipPartnerCallout(lang: AppLanguage, isHarry: Boolean): String = when (lang) {
        AppLanguage.PL -> if (isHarry) "Marv! Odcinamy mu drogę!" else "Harry! Mam go na oku!"
        AppLanguage.DE -> if (isHarry) "Marv! Schneid ihm den Weg ab!" else "Harry! Ich hab ihn hier!"
        AppLanguage.EN -> if (isHarry) "Marv! Cut him off — over here!" else "Harry! Eyes on the kid!"
    }

    fun quipAdaptedPatrol(lang: AppLanguage, isHarry: Boolean): String = when (lang) {
        AppLanguage.PL -> if (isHarry) "Zmieniam trasę — uważaj na pułapki!" else "Sprawdzę te drugie pokoje!"
        AppLanguage.DE -> if (isHarry) "Neue Route — pass auf Fallen auf!" else "Ich check die anderen Zimmer!"
        AppLanguage.EN -> if (isHarry) "Changing patrol — watch for traps!" else "Checking the hot rooms!"
    }

    fun quipPeripheralMotion(lang: AppLanguage): String = when (lang) {
        AppLanguage.PL -> "Zaraz... coś się tam ruszyło?"
        AppLanguage.DE -> "Moment... hat sich da was bewegt?"
        AppLanguage.EN -> "Wait... did something move?"
    }

    fun trapTriggerQuip(lang: AppLanguage, trap: TrapType): String = when (lang) {
        AppLanguage.PL -> when (trap) {
            TrapType.LEGO_BRICKS -> "AŁA! Moja stopa!! Klocki LEGO?!"
            TrapType.HOT_DOORKNOB -> "AAARGH! Moja ręka! Ta klamka parzy!!"
            TrapType.MICRO_MACHINES -> "O nie—! *ŁUP!* Moje plecy!!"
            TrapType.GLASS_ORNAMENTS -> "AŁA! Moje bose stopy!!"
            TrapType.SWINGING_PAINT_CAN -> "BRZDĘK!! Skąd wzięła się ta puszka?!"
            TrapType.TAR_AND_FEATHERS -> "Nic nie widzę! Wszędzie pióra!!"
            TrapType.BLOWTORCH_DOOR -> "PALI SIĘ!! Moja czapka płonie!!"
            TrapType.GANGSTER_DECOY -> "Ej, kto tam krzyczy w środku?!"
            TrapType.LAUNDRY_IRON -> "ŁUP!! Dostałem żelazkiem w głowę!!"
        }
        AppLanguage.DE -> when (trap) {
            TrapType.LEGO_BRICKS -> "AUTSCH! Mein Fuß!! LEGO-Steine?!"
            TrapType.HOT_DOORKNOB -> "AAARGH! Meine Hand! Der Knauf glüht!!"
            TrapType.MICRO_MACHINES -> "Whoa—! *KRACH!* Mein Rücken!!"
            TrapType.GLASS_ORNAMENTS -> "AUTSCH! Meine nackten Füße!!"
            TrapType.SWINGING_PAINT_CAN -> "KLONK!! Wo kam die Farbdose her?!"
            TrapType.TAR_AND_FEATHERS -> "Ich seh nichts! Überall Federn!!"
            TrapType.BLOWTORCH_DOOR -> "FEUER!! Meine Mütze brennt!!"
            TrapType.GANGSTER_DECOY -> "Hey, wer schreit denn da drin?!"
            TrapType.LAUNDRY_IRON -> "BUMM!! Ein Bügeleisen auf den Kopf!!"
        }
        AppLanguage.EN -> trap.triggerQuip
    }
}
