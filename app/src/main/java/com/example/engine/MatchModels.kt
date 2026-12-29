package com.example.engine

import com.example.data.model.CameraAngle
import com.example.data.model.Difficulty
import com.example.data.model.MatchMode
import com.example.data.model.TrainingDrill
import com.example.data.model.WeatherCondition

object PitchDim {
    const val LENGTH = 105f       // X: -52.5 .. +52.5
    const val WIDTH = 68f         // Y: -34.0 .. +34.0
    const val HALF_L = LENGTH / 2f
    const val HALF_W = WIDTH / 2f
    const val GOAL_WIDTH = 7.32f
    const val GOAL_HALF_W = GOAL_WIDTH / 2f
    const val GOAL_HEIGHT = 2.44f
    const val PENALTY_DEPTH = 16.5f
    const val PENALTY_HALF_W = 20.16f
    const val GOAL_AREA_DEPTH = 5.5f
    const val GOAL_AREA_HALF_W = 9.16f
    const val CENTER_CIRCLE_R = 9.15f
    const val PENALTY_SPOT_DIST = 11f
    const val BALL_RADIUS = 0.28f // slightly stylized for crisp phone readability
}

enum class MatchPhase {
    KICKOFF,
    LIVE,
    GOAL_CELEBRATION,
    REPLAY,
    FOUL_FREE_KICK,
    HALF_TIME,
    FULL_TIME,
    PAUSED,
}

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f)

data class BallState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = PitchDim.BALL_RADIUS,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spin: Float = 0f, // rad/s around Z for curl / Magnus curve
    val ownerId: Int? = null,
    val lastTouchTeam: Int = 0, // 0 = home, 1 = away
    val trail: List<Vec3> = emptyList(),
)

data class PlayerAgent(
    val id: Int,
    val team: Int, // 0 = home (attacks +X in H1), 1 = away (attacks -X in H1)
    val name: String,
    val shirtNumber: Int,
    val position: String,
    val isGk: Boolean,
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Float = 0f, // radians
    val anchorX: Float, // formation base X
    val anchorY: Float, // formation base Y
    val stamina: Float = 100f, // 0..100 live
    val speedRating: Float = 75f,
    val shootRating: Float = 75f,
    val passRating: Float = 75f,
    val tackleRating: Float = 75f,
    val gkRating: Float = 75f,
    val stridePhase: Float = 0f,
    val diveDir: Float = 0f, // -1 left, +1 right, 0 standing
    val diveTimer: Float = 0f,
    val slideTimer: Float = 0f,
    val skillTimer: Float = 0f,
    val yellowCards: Int = 0,
    val sentOff: Boolean = false,
)

data class ReplayFrame(
    val ballX: Float,
    val ballY: Float,
    val ballZ: Float,
    val players: List<Triple<Int, Float, Float>>, // id, x, y
)

data class TargetRing(
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val hit: Boolean = false,
)

data class ConeObstacle(val x: Float, val y: Float, val cleared: Boolean = false)

data class MatchHudEvent(
    val id: Long,
    val title: String,
    val subtitle: String,
    val accentType: String = "EMERALD", // EMERALD, GOLD, RED, CYAN
)

data class ControlInput(
    val moveX: Float = 0f, // -1..1 screen-mapped pitch X
    val moveY: Float = 0f, // -1..1 screen-mapped pitch Y
    val sprinting: Boolean = false,
    val shootCharging: Boolean = false,
    val shootPower: Float = 0f, // 0..1
    val passPressed: Boolean = false,
    val lobPressed: Boolean = false,
    val skillPressed: Boolean = false,
    val celebratePressed: Boolean = false,
)

data class MatchSnapshot(
    val mode: MatchMode = MatchMode.FRIENDLY,
    val phase: MatchPhase = MatchPhase.KICKOFF,
    val half: Int = 1,
    val clockSeconds: Float = 0f, // 0..90 match minutes scaled
    val totalMatchSeconds: Float = 180f,
    val homeTeamId: String = "",
    val awayTeamId: String = "",
    val homeName: String = "HOME",
    val awayName: String = "AWAY",
    val homeShort: String = "HOM",
    val awayShort: String = "AWY",
    val homePrimaryHex: String = "#10B981",
    val homeSecondaryHex: String = "#FFFFFF",
    val awayPrimaryHex: String = "#EF4444",
    val awaySecondaryHex: String = "#FFFFFF",
    val homeScore: Int = 0,
    val awayScore: Int = 0,
    val ball: BallState = BallState(),
    val players: List<PlayerAgent> = emptyList(),
    val controlledPlayerId: Int = 10,
    val awayControlledPlayerId: Int = 21,
    val cameraX: Float = 0f,
    val cameraY: Float = 0f,
    val cameraZoom: Float = 1.0f,
    val cameraAngle: CameraAngle = CameraAngle.TV,
    val weather: WeatherCondition = WeatherCondition.NIGHT,
    val difficulty: Difficulty = Difficulty.PROFESSIONAL,
    val stadiumName: String = "Apex Sovereign Arena",
    val homePossessionTicks: Int = 1,
    val awayPossessionTicks: Int = 1,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homeShotsOnTarget: Int = 0,
    val awayShotsOnTarget: Int = 0,
    val homeFouls: Int = 0,
    val awayFouls: Int = 0,
    val homeYellows: Int = 0,
    val awayYellows: Int = 0,
    val homeReds: Int = 0,
    val awayReds: Int = 0,
    val scorers: List<String> = emptyList(),
    val shootCharge: Float = 0f,
    val netRippleLeft: Float = 0f,
    val netRippleRight: Float = 0f,
    val bannerEvent: MatchHudEvent? = null,
    val replayProgress: Float = 0f,
    val isAttacking: Boolean = true,
    val activeFps: Int = 60,
    val pingMs: Int = 0,
    // Training-specific state
    val trainingDrill: TrainingDrill? = null,
    val trainingAttempts: Int = 0,
    val trainingHits: Int = 0,
    val trainingScore: Int = 0,
    val trainingTargets: List<TargetRing> = emptyList(),
    val trainingCones: List<ConeObstacle> = emptyList(),
    val trainingTimer: Float = 0f,
    val commentarySubtitle: String = "",
)
