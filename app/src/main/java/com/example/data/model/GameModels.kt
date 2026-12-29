package com.example.data.model

import androidx.annotation.Keep

@Keep
enum class Position(val shortName: String, val group: PositionGroup) {
    GK("GK", PositionGroup.GK),
    CB("CB", PositionGroup.DEF),
    LB("LB", PositionGroup.DEF),
    RB("RB", PositionGroup.DEF),
    CDM("CDM", PositionGroup.MID),
    CM("CM", PositionGroup.MID),
    CAM("CAM", PositionGroup.MID),
    LM("LM", PositionGroup.MID),
    RM("RM", PositionGroup.MID),
    LW("LW", PositionGroup.FWD),
    RW("RW", PositionGroup.FWD),
    ST("ST", PositionGroup.FWD),
}

@Keep
enum class PositionGroup { GK, DEF, MID, FWD }

@Keep
enum class PreferredFoot(val label: String) {
    RIGHT("Right"),
    LEFT("Left"),
    BOTH("Both"),
}

@Keep
enum class Confederation(val displayName: String) {
    UEFA("UEFA • Europe"),
    CONMEBOL("CONMEBOL • South America"),
    CONCACAF("CONCACAF • North/Central America"),
    CAF("CAF • Africa"),
    AFC("AFC • Asia"),
    OFC("OFC • Oceania"),
}

@Keep
enum class TeamKind { CLUB, NATIONAL, CAREER_CUSTOM }

@Keep
enum class KitPattern(val label: String) {
    SOLID("Solid"),
    STRIPES("Vertical Stripes"),
    HOOPS("Horizontal Hoops"),
    SASH("Diagonal Sash"),
    HALF_HALF("Split Half"),
    CHEVRON("Chevron"),
}

@Keep
enum class WeatherCondition(val label: String, val frictionMultiplier: Float, val visibility: Float) {
    CLEAR("Clear", 1.0f, 1.0f),
    NIGHT("Night", 0.98f, 0.96f),
    RAIN("Rain", 0.86f, 0.85f),
    FOG("Fog", 0.94f, 0.62f),
}

@Keep
enum class CameraAngle(val label: String, val shortLabel: String) {
    TV("TV Broadcast", "TV"),
    SIDELINE("Sideline Low", "SIDE"),
    GOAL_TO_GOAL("Goal-to-Goal", "G2G"),
    DYNAMIC("Dynamic Zoom", "DYN"),
}

@Keep
enum class Difficulty(val label: String, val aiReaction: Float, val aiAccuracy: Float, val aiPressing: Float) {
    AMATEUR("Amateur", 0.50f, 0.55f, 0.45f),
    SEMI_PRO("Semi-Pro", 0.65f, 0.68f, 0.60f),
    PROFESSIONAL("Professional", 0.78f, 0.78f, 0.74f),
    WORLD_CLASS("World Class", 0.90f, 0.88f, 0.86f),
    LEGENDARY("Legendary", 1.0f, 0.95f, 0.96f),
}

@Keep
enum class Formation(val label: String, val slots: List<Pair<Float, Float>>) {
    // Normalized coords (x: 0 = own goal, 1 = opponent goal; y: 0 = left touchline, 1 = right)
    F_4_4_2(
        "4-4-2",
        listOf(
            0.05f to 0.50f, // GK
            0.22f to 0.16f, 0.20f to 0.38f, 0.20f to 0.62f, 0.22f to 0.84f, // DEF
            0.46f to 0.16f, 0.44f to 0.38f, 0.44f to 0.62f, 0.46f to 0.84f, // MID
            0.70f to 0.37f, 0.70f to 0.63f, // FWD
        ),
    ),
    F_4_3_3(
        "4-3-3",
        listOf(
            0.05f to 0.50f,
            0.22f to 0.15f, 0.20f to 0.38f, 0.20f to 0.62f, 0.22f to 0.85f,
            0.43f to 0.28f, 0.38f to 0.50f, 0.43f to 0.72f,
            0.68f to 0.18f, 0.74f to 0.50f, 0.68f to 0.82f,
        ),
    ),
    F_3_5_2(
        "3-5-2",
        listOf(
            0.05f to 0.50f,
            0.20f to 0.25f, 0.18f to 0.50f, 0.20f to 0.75f,
            0.45f to 0.12f, 0.40f to 0.32f, 0.36f to 0.50f, 0.40f to 0.68f, 0.45f to 0.88f,
            0.71f to 0.37f, 0.71f to 0.63f,
        ),
    ),
    F_4_2_3_1(
        "4-2-3-1",
        listOf(
            0.05f to 0.50f,
            0.22f to 0.16f, 0.20f to 0.38f, 0.20f to 0.62f, 0.22f to 0.84f,
            0.36f to 0.36f, 0.36f to 0.64f,
            0.56f to 0.20f, 0.58f to 0.50f, 0.56f to 0.80f,
            0.75f to 0.50f,
        ),
    ),
}

@Keep
enum class TrainingDrill(val title: String, val subtitle: String, val description: String) {
    FREE_KICKS(
        "Free Kicks",
        "Curl over the wall",
        "Beat the defensive wall and hit the top-corner target rings with lofted spin.",
    ),
    PENALTIES(
        "Penalties",
        "Ice-cold from 12 yards",
        "Aim low or high against a reactive diving goalkeeper. Beat your 5-shot streak.",
    ),
    CORNERS(
        "Corners",
        "Whip into the box",
        "Deliver curved crosses from the flag for your striker to bury on the volley or header.",
    ),
    DRIBBLING(
        "Dribbling Run",
        "Close control & pace",
        "Weave through training cones, fire sprint bursts, and finish cleanly on goal.",
    ),
}

@Keep
enum class MatchMode {
    FRIENDLY,
    AI_VS_AI,
    CAREER_LEAGUE,
    CAREER_CUP,
    CAREER_INTERNATIONAL,
    LAN_HOST,
    LAN_CLIENT,
    TRAINING,
}

@Keep
data class KitConfig(
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val pattern: KitPattern = KitPattern.SOLID,
    val customImagePath: String? = null,
)

@Keep
data class StadiumPreset(
    val id: String,
    val name: String,
    val city: String,
    val capacity: Int,
    val pitchTintHex: String,
    val tierCount: Int,
)

@Keep
data class MatchConfig(
    val mode: MatchMode,
    val homeTeamId: String,
    val awayTeamId: String,
    val stadiumName: String = "Apex Sovereign Arena",
    val stadiumCapacity: Int = 52000,
    val weather: WeatherCondition = WeatherCondition.NIGHT,
    val cameraAngle: CameraAngle = CameraAngle.TV,
    val difficulty: Difficulty = Difficulty.PROFESSIONAL,
    val durationMinutes: Int = 3, // Real-time minutes per match
    val trainingDrill: TrainingDrill? = null,
    val fixtureId: Long? = null,
    val cupFixtureId: Long? = null,
    val homeFormation: Formation = Formation.F_4_3_3,
    val awayFormation: Formation = Formation.F_4_4_2,
    val commentaryEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val autoLockLandscape: Boolean = false,
    val lanHostIp: String? = null,
    val lanPort: Int = 47779,
)

@Keep
data class MatchSummary(
    val homeTeamId: String,
    val awayTeamId: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int,
    val awayScore: Int,
    val homePossession: Int,
    val awayPossession: Int,
    val homeShots: Int,
    val awayShots: Int,
    val homeShotsOnTarget: Int,
    val awayShotsOnTarget: Int,
    val homeFouls: Int,
    val awayFouls: Int,
    val homeYellowCards: Int,
    val awayYellowCards: Int,
    val homeRedCards: Int,
    val awayRedCards: Int,
    val mode: MatchMode,
    val fixtureId: Long? = null,
    val cupFixtureId: Long? = null,
    val manOfTheMatch: String = "",
    val rewardEarned: Long = 0L,
    val scorers: List<String> = emptyList(),
)

@Keep
data class GameSettings(
    val defaultCamera: CameraAngle = CameraAngle.TV,
    val defaultDifficulty: Difficulty = Difficulty.PROFESSIONAL,
    val defaultWeather: WeatherCondition = WeatherCondition.NIGHT,
    val defaultDurationMinutes: Int = 3,
    val commentaryEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val showRadar: Boolean = true,
    val dynamicJoystick: Boolean = true,
    val hapticFeedback: Boolean = true,
    val targetFps: Int = 60,
    val autoSaveCareer: Boolean = true,
)

@Keep
data class KitClashCheck(
    val hasClash: Boolean,
    val distance: Float,
    val recommendation: String,
)

@Keep
object StadiumCatalog {
    val presets: List<StadiumPreset> = listOf(
        StadiumPreset("apex_arena", "Apex Sovereign Arena", "London", 62000, "#147A48", 3),
        StadiumPreset("emerald_bowl", "Emerald Crown Bowl", "Madrid", 78000, "#126F41", 3),
        StadiumPreset("harbour_park", "Atlantic Harbour Park", "Lagos", 45000, "#15804A", 2),
        StadiumPreset("nordic_dome", "Northern Lights Dome", "Stockholm", 38000, "#0F6940", 2),
        StadiumPreset("desert_jewel", "Golden Mirage Stadium", "Riyadh", 66000, "#167E4C", 3),
        StadiumPreset("andes_height", "Cordillera Heights", "Buenos Aires", 54000, "#137544", 3),
    )
}
