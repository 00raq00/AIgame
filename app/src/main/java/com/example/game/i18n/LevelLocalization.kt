package com.example.game.i18n

import com.example.game.model.LevelConfig
import com.example.game.model.TrapType

data class LocalizedLevelText(
    val title: String,
    val subtitle: String,
    val difficulty: String,
    val briefing: String,
)

data class LocalizedTrapText(
    val displayName: String,
    val shortName: String,
    val movieReference: String,
    val description: String,
)

/**
 * Provides full Polish (PL) and German (DE) translations for all 8 campaign levels
 * and all 9 iconic Home Alone traps.
 */
object LevelContentLocalization {

    fun levelText(level: LevelConfig, lang: AppLanguage): LocalizedLevelText {
        if (lang == AppLanguage.EN) {
            return LocalizedLevelText(level.title, level.subtitle, level.difficulty, level.briefing)
        }
        return when (lang) {
            AppLanguage.PL -> polishLevel(level)
            AppLanguage.DE -> germanLevel(level)
            AppLanguage.EN -> LocalizedLevelText(level.title, level.subtitle, level.difficulty, level.briefing)
        }
    }

    fun trapText(trap: TrapType, lang: AppLanguage): LocalizedTrapText {
        if (lang == AppLanguage.EN) {
            return LocalizedTrapText(trap.displayName, trap.shortName, trap.movieReference, trap.description)
        }
        return when (lang) {
            AppLanguage.PL -> polishTrap(trap)
            AppLanguage.DE -> germanTrap(trap)
            AppLanguage.EN -> LocalizedTrapText(trap.displayName, trap.shortName, trap.movieReference, trap.description)
        }
    }

    private fun polishLevel(level: LevelConfig): LocalizedLevelText = when (level.id) {
        1 -> LocalizedLevelText(
            title = "671 Lincoln Blvd",
            subtitle = "Dwupiętrowy dom McCallisterów",
            difficulty = "Wprowadzenie",
            briefing = "Harry podchodzi do drzwi wejściowych, a Marv skrada się do tylnych drzwi kuchni. Zastaw pułapki przy drzwiach, korytarzach i schodach, a potem chowaj się w szafach i pod łóżkami!",
        )
        2 -> LocalizedLevelText(
            title = "Piwnica i Piec-Demon",
            subtitle = "Wąskie korytarze kotłowni",
            difficulty = "Standardowy",
            briefing = "Mokrzy Bandyci włamują się przez piwniczny właz i drzwi garażowe! Wąskie przejścia i schody w przeciwległych rogach idealnie nadają się do łączenia klocków Lego, żelazka i palnika.",
        )
        3 -> LocalizedLevelText(
            title = "Zachodnie Skrzydło i Strych",
            subtitle = "Pętla oranżerii i podwójne schody",
            difficulty = "Taktyczny",
            briefing = "Korytarz okrąża centralną oranżerię, a podwójne schody prowadzą prosto na długi korytarz strychu. Wciągnij Harry'ego i Marva w pętlę i spuść na nich puszki z farbą!",
        )
        4 -> LocalizedLevelText(
            title = "Apartament w Hotelu Plaza",
            subtitle = "Sala balowa i centralne schody",
            difficulty = "Taktyczny",
            briefing = "Obsługa hotelowa odwołana! Otwarta sala balowa z marmurowymi kolumnami i wielkimi schodami na środku pozwala wabić włamywaczy telewizorem prosto w pułapki między apartamentami.",
        )
        5 -> LocalizedLevelText(
            title = "Sklep z Zabawkami Duncana",
            subtitle = "Alejki sklepowe i antresola",
            difficulty = "Trudny",
            briefing = "Ochroń świąteczną kasę charytatywną! Cztery wyspy z zabawkami tworzą skrzyżowania wokół wielkiej choinki, a boczne schody prowadzą na antresolę i do biura pana Duncana.",
        )
        6 -> LocalizedLevelText(
            title = "Północna Awaria Prądu",
            subtitle = "Ciemny garaż i kładka na piętrze",
            difficulty = "Trudny",
            briefing = "Śnieżyca odcięła prąd! Narożne schody łączą salon i garaż z ciemną kładką na piętrze między sypialniami. Śledź snopy latarek i zamień kładkę w śmiertelny korytarz pułapek!",
        )
        7 -> LocalizedLevelText(
            title = "Kamienica Wujka Roba",
            subtitle = "Nowojorski tor przeszkód w remoncie",
            difficulty = "Ekspert",
            briefing = "Kultowy dom pułapek z Nowego Jorku! Ścianki działowe tworzą zygzakowaty korytarz od schodków wejściowych do pożarowej klatki, z otwartym strychem idealnym na serię kombosów.",
        )
        else -> LocalizedLevelText(
            title = "To Jest Mój Dom!",
            subtitle = "Forteca z 3 klatkami schodowymi",
            difficulty = "Mistrzowski",
            briefing = "Wielki finał! Trzy klatki schodowe łączą ogromną świąteczną posiadłość z okrężnym korytarzem dowodzenia wokół skarbca. Wykorzystaj pełny arsenał 9 pułapek i pokonaj bandytów raz na zawsze!",
        )
    }

    private fun germanLevel(level: LevelConfig): LocalizedLevelText = when (level.id) {
        1 -> LocalizedLevelText(
            title = "671 Lincoln Blvd",
            subtitle = "Das zweistöckige McCallister-Haus",
            difficulty = "Einstieg",
            briefing = "Harry nähert sich der Haustür, während Marv zur Hintertür schleicht. Sichere Türen, Flure und die große Treppe im OG und verstecke dich in Schränken oder unter Betten!",
        )
        2 -> LocalizedLevelText(
            title = "Keller & Dämonen-Ofen",
            subtitle = "Enge Heizungsraum-Engpässe",
            difficulty = "Standard",
            briefing = "Die Feuchten Banditen brechen durch die Kellertür und Garage ein! Enge Gänge und diagonale Treppen sind ideal für Kombos aus Legosteinen, Bügeleisen und Lötlampe.",
        )
        3 -> LocalizedLevelText(
            title = "Westflügel & Dachboden",
            subtitle = "Wintergarten-Rundgang & Zwillingstreppe",
            difficulty = "Taktisch",
            briefing = "Ein Rundgang umgibt den zentralen Wintergarten, während zwei Treppen direkt auf den langen Dachboden führen. Locke Harry und Marv im Kreis in deine Farbdosen!",
        )
        4 -> LocalizedLevelText(
            title = "Plaza Hotel Penthouse",
            subtitle = "Großer Ballsaal & Zentraltreppe",
            difficulty = "Taktisch",
            briefing = "Zimmerservice gestrichen! Der offene Ballsaal mit Marmorsäulen und doppelter Zentraltreppe bietet perfekte Sichtlinien, um Banditen mit TV-Ködern in Suiten-Fallen zu locken.",
        )
        5 -> LocalizedLevelText(
            title = "Duncans Spielzeugkiste",
            subtitle = "Kreuzgänge & Spielzeug-Empore",
            difficulty = "Schwer",
            briefing = "Beschütze die Weihnachtskasse in Duncans Spielzeugladen! Vier Verkaufsinseln rund um den riesigen Weihnachtsbaum und zwei Seitentreppen bieten clevere Hinterhalte.",
        )
        6 -> LocalizedLevelText(
            title = "Mitternachts-Stromausfall",
            subtitle = "Dunkle Garage & Himmelsbrücke",
            difficulty = "Schwer",
            briefing = "Ein Schneesturm hat den Strom gekappt! Ecktreppen verbinden Kaminzimmer und Garage mit einer stockdunklen Brücke im OG. Achte auf Taschenlampen und sichere die Brücke!",
        )
        7 -> LocalizedLevelText(
            title = "Onkel Robs Stadthaus",
            subtitle = "Manhattan-Renovierungs-Spießrutenlauf",
            difficulty = "Experte",
            briefing = "Das legendäre Fallen-Haus aus New York! Versetzte Baustellenwände bilden einen Zickzack-Parcours bis zum offenen Holz-Loft — perfekt für tödliche Lego- und Farbdosen-Ketten.",
        )
        else -> LocalizedLevelText(
            title = "Das Ist Mein Haus!",
            subtitle = "Festung mit 3 Treppenhäusern",
            difficulty = "Meister",
            briefing = "Das große Finale! Drei Treppenhäuser verbinden die Weihnachts-Festung mit einem durchgehenden Rundgang um den Tresorraum. Nutze alle 9 Fallen und stoppe Harry und Marv endgültig!",
        )
    }

    private fun polishTrap(trap: TrapType): LocalizedTrapText = when (trap) {
        TrapType.LEGO_BRICKS -> LocalizedTrapText(
            displayName = "Klocki Lego",
            shortName = "Lego",
            movieReference = "Ostre kolorowe klocki Lego rozsypane w korytarzu",
            description = "Zadają bolesne obrażenia i mocno spowalniają włamywaczy na 7,5s. 3 użycia — zabójcze na Marva!",
        )
        TrapType.HOT_DOORKNOB -> LocalizedTrapText(
            displayName = "Rozgrzana Klamka",
            shortName = "Klamka",
            movieReference = "Grzałka do grilla zawieszona na klamce drzwi wejściowych",
            description = "Parzy każdego włamywacza łapiącego za drzwi. Dodatkowe obrażenia przeciwko Harry'emu!",
        )
        TrapType.MICRO_MACHINES -> LocalizedTrapText(
            displayName = "Samochodziki",
            shortName = "Autka",
            movieReference = "Małe resoraki rozsypane na podłodze w przedpokoju",
            description = "Natychmiastowy poślizg i ogłuszenie! Tanie, wielorazowe i świetne do łączenia kombosów.",
        )
        TrapType.GLASS_ORNAMENTS -> LocalizedTrapText(
            displayName = "Szklane Bombki",
            shortName = "Bombki",
            movieReference = "Potłuczone bombki choinkowe pod oknem w salonie",
            description = "Drastycznie spowalniają ruch na 6,5s. Ogromny bonus obrażeń przeciwko Marvowi!",
        )
        TrapType.SWINGING_PAINT_CAN -> LocalizedTrapText(
            displayName = "Huśtająca się Puszka",
            shortName = "Farba",
            movieReference = "Puszki z farbą spuszczane na linie z poręczy schodów",
            description = "Montowana przy schodach! Zrzuca wchodzących włamywaczy z powrotem na parter!",
        )
        TrapType.TAR_AND_FEATHERS -> LocalizedTrapText(
            displayName = "Klej i Pióra z Wiatraka",
            shortName = "Pióra",
            movieReference = "Folia z klejem i pierze wystrzelone przez wentylator",
            description = "Oblepia bandytów piórami, zmniejszając zasięg ich wzroku o 65% dla łatwej ucieczki.",
        )
        TrapType.BLOWTORCH_DOOR -> LocalizedTrapText(
            displayName = "Palnik nad Drzwiami",
            shortName = "Palnik",
            movieReference = "Palnik gazowy wycelowany w czapkę Harry'ego przy drzwiach",
            description = "Potężny podmuch ognia przy wejściu! Dodatkowe obrażenia od ognia dla Harry'ego.",
        )
        TrapType.GANGSTER_DECOY -> LocalizedTrapText(
            displayName = "Wabik Film Gangsterski",
            shortName = "Wabik TV",
            movieReference = "Głośny film „Anioły o brudnych duszach” z telewizora",
            description = "Kliknij „Wabik TV”, aby puścić dźwięk na oba piętra i ściągnąć bandytów w pułapki!",
        )
        TrapType.LAUNDRY_IRON -> LocalizedTrapText(
            displayName = "Spadające Żelazko",
            shortName = "Żelazko",
            movieReference = "Ciężkie żelazko spadające z zsypu prosto na głowę Marva",
            description = "Potężne jednorazowe uderzenie z długim ogłuszeniem i spowolnieniem włamywacza.",
        )
    }

    private fun germanTrap(trap: TrapType): LocalizedTrapText = when (trap) {
        TrapType.LEGO_BRICKS -> LocalizedTrapText(
            displayName = "Legosteine",
            shortName = "Lego",
            movieReference = "Scharfkantige bunte Legosteine im Flur verstreut",
            description = "Verursacht scharfen Schmerz und verlangsamt Einbrecher 7,5s lang. 3x nutzbar — brutal gegen Marv!",
        )
        TrapType.HOT_DOORKNOB -> LocalizedTrapText(
            displayName = "Glühender Türknauf",
            shortName = "Türknauf",
            movieReference = "Grillanzünder am Knauf der Haustür aufgehängt",
            description = "Verbrennt jeden Einbrecher an der Tür. Extra Brandschaden gegen Harry!",
        )
        TrapType.MICRO_MACHINES -> LocalizedTrapText(
            displayName = "Spielzeugautos",
            shortName = "Autos",
            movieReference = "Kleine Spielzeugautos im Eingangsbereich verstreut",
            description = "Sofortiger Ausrutscher & Betäubung! Günstig, wiederverwendbar und ideal für Kombos.",
        )
        TrapType.GLASS_ORNAMENTS -> LocalizedTrapText(
            displayName = "Glaskugeln",
            shortName = "Kugeln",
            movieReference = "Zerbrochene Christbaumkugeln unter dem Wohnzimmerfenster",
            description = "Verlangsamt Einbrecher 6,5s lang. Verheerender Bonusschaden gegen barfüßigen Marv!",
        )
        TrapType.SWINGING_PAINT_CAN -> LocalizedTrapText(
            displayName = "Schwingende Farbdose",
            shortName = "Farbdose",
            movieReference = "Farbeimer am Seil vom oberen Treppengeländer geschwungen",
            description = "An Treppen montiert! Schleudert kletternde Einbrecher direkt zurück ins EG!",
        )
        TrapType.TAR_AND_FEATHERS -> LocalizedTrapText(
            displayName = "Kleber & Feder-Ventilator",
            shortName = "Federn",
            movieReference = "Klebefolie und Kissenfedern vor einem laufenden Ventilator",
            description = "Bedeckt Banditen mit Federn und verkürzt ihre Sichtweite um 65% für leichte Flucht.",
        )
        TrapType.BLOWTORCH_DOOR -> LocalizedTrapText(
            displayName = "Tür-Lötlampe",
            shortName = "Lötlampe",
            movieReference = "Ausgelöste Lötlampe über der Hintertür auf Harrys Mütze",
            description = "Heftiger Feuerstoß beim Öffnen! Extra Verbrennungsschaden gegen Harry.",
        )
        TrapType.GANGSTER_DECOY -> LocalizedTrapText(
            displayName = "Gangsterfilm-Köder",
            shortName = "TV-Köder",
            movieReference = "Lautstarker Gangsterfilm aus dem Fernseher",
            description = "Tippe auf „TV-Köder“, um Geräusche über beide Etagen zu senden und Banditen anzulocken!",
        )
        TrapType.LAUNDRY_IRON -> LocalizedTrapText(
            displayName = "Fallendes Bügeleisen",
            shortName = "Bügeleisen",
            movieReference = "Schweres Bügeleisen aus dem Wäscheschacht direkt auf Marv",
            description = "Wuchtiger Einmal-Treffer mit enormer Betäubung und starker Verlangsamung.",
        )
    }
}
