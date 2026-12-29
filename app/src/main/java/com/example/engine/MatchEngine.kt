package com.example.engine

import com.example.data.db.PlayerEntity
import com.example.data.db.TeamEntity
import com.example.data.model.CameraAngle
import com.example.data.model.Difficulty
import com.example.data.model.Formation
import com.example.data.model.MatchConfig
import com.example.data.model.MatchMode
import com.example.data.model.MatchSummary
import com.example.data.model.TrainingDrill
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Fixed-timestep 60 FPS 3D-space football match & training engine.
 * Supports: ball physics with gravity/curl/bounce, smart off-the-ball AI runs,
 * diving goalkeeper saves, tactical fouls & cards, skippable goal replays,
 * 4 camera angles, weather friction/visibility, and 4 interactive training drills.
 */
class MatchEngine(
    private val config: MatchConfig,
    private val homeTeam: TeamEntity,
    private val awayTeam: TeamEntity,
    private val homeSquad: List<PlayerEntity>,
    private val awaySquad: List<PlayerEntity>,
    private val audio: CommentaryAudio? = null,
) {
    private val _snapshot = MutableStateFlow(MatchSnapshot())
    val snapshot: StateFlow<MatchSnapshot> = _snapshot.asStateFlow()

    @Volatile private var pendingInput = ControlInput()
    @Volatile private var remoteInput = ControlInput() // for LAN client
    @Volatile private var passQueued = false
    @Volatile private var lobQueued = false
    @Volatile private var skillQueued = false
    @Volatile private var celebrateQueued = false
    @Volatile private var shootReleasedPower = 0f

    private val replayBuffer = ArrayDeque<ReplayFrame>(190)
    private var replayCursor = 0
    private var phaseTimer = 1.4f
    private var shootChargeInternal = 0f
    private var eventSeq = 1L
    private var lastEventClear = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var reportedFps = 60

    private var state: MatchSnapshot

    init {
        audio?.commentaryEnabled = config.commentaryEnabled
        audio?.sfxEnabled = config.sfxEnabled
        val initialPlayers = buildAgents()
        val isTraining = config.mode == MatchMode.TRAINING && config.trainingDrill != null

        state = MatchSnapshot(
            mode = config.mode,
            phase = if (isTraining) MatchPhase.LIVE else MatchPhase.KICKOFF,
            half = 1,
            clockSeconds = 0f,
            totalMatchSeconds = (config.durationMinutes.coerceIn(1, 10) * 60).toFloat(),
            homeTeamId = homeTeam.id,
            awayTeamId = awayTeam.id,
            homeName = homeTeam.name,
            awayName = awayTeam.name,
            homeShort = homeTeam.shortCode,
            awayShort = awayTeam.shortCode,
            homePrimaryHex = homeTeam.primaryHex,
            homeSecondaryHex = homeTeam.secondaryHex,
            awayPrimaryHex = awayTeam.primaryHex,
            awaySecondaryHex = awayTeam.secondaryHex,
            players = initialPlayers,
            controlledPlayerId = initialPlayers.lastOrNull { it.team == 0 }?.id ?: 10,
            awayControlledPlayerId = initialPlayers.lastOrNull { it.team == 1 }?.id ?: 21,
            cameraAngle = config.cameraAngle,
            weather = config.weather,
            difficulty = config.difficulty,
            stadiumName = config.stadiumName,
            trainingDrill = config.trainingDrill,
        )
        if (isTraining && config.trainingDrill != null) {
            setupTrainingDrill(config.trainingDrill)
        } else {
            resetPositionsForKickoff(0)
            emitBanner("KICKOFF", "${homeTeam.shortCode} vs ${awayTeam.shortCode}", "EMERALD")
            audio?.playWhistle()
            audio?.speak("Welcome to ${config.stadiumName}. ${homeTeam.name} take on ${awayTeam.name}.", force = true)
        }
        _snapshot.value = state
    }

    private fun buildAgents(): List<PlayerAgent> {
        val agents = mutableListOf<PlayerAgent>()
        val hSlots = config.homeFormation.slots
        val aSlots = config.awayFormation.slots

        val hStarters = homeSquad.sortedByDescending { it.isStarting }.take(11)
        val aStarters = awaySquad.sortedByDescending { it.isStarting }.take(11)

        for (i in 0 until 11) {
            val (nx, ny) = hSlots[i]
            val p = hStarters.getOrNull(i)
            val ax = (nx - 0.5f) * PitchDim.LENGTH * 0.90f
            val ay = (ny - 0.5f) * PitchDim.WIDTH * 0.88f
            agents.add(
                PlayerAgent(
                    id = i,
                    team = 0,
                    name = p?.name ?: "Player ${i + 1}",
                    shirtNumber = p?.shirtNumber ?: (i + 1),
                    position = p?.position ?: if (i == 0) "GK" else "CM",
                    isGk = i == 0,
                    x = ax,
                    y = ay,
                    facing = 0f,
                    anchorX = ax,
                    anchorY = ay,
                    speedRating = (p?.speed ?: homeTeam.overallRating).toFloat(),
                    shootRating = (p?.shooting ?: homeTeam.attackRating).toFloat(),
                    passRating = (p?.passing ?: homeTeam.midfieldRating).toFloat(),
                    tackleRating = (p?.tackling ?: homeTeam.defenseRating).toFloat(),
                    gkRating = (p?.goalkeeping ?: homeTeam.defenseRating).toFloat(),
                ),
            )
        }
        for (i in 0 until 11) {
            val (nx, ny) = aSlots[i]
            val p = aStarters.getOrNull(i)
            val ax = (0.5f - nx) * PitchDim.LENGTH * 0.90f
            val ay = (0.5f - ny) * PitchDim.WIDTH * 0.88f
            agents.add(
                PlayerAgent(
                    id = 11 + i,
                    team = 1,
                    name = p?.name ?: "Opponent ${i + 1}",
                    shirtNumber = p?.shirtNumber ?: (i + 1),
                    position = p?.position ?: if (i == 0) "GK" else "CM",
                    isGk = i == 0,
                    x = ax,
                    y = ay,
                    facing = PI.toFloat(),
                    anchorX = ax,
                    anchorY = ay,
                    speedRating = (p?.speed ?: awayTeam.overallRating).toFloat(),
                    shootRating = (p?.shooting ?: awayTeam.attackRating).toFloat(),
                    passRating = (p?.passing ?: awayTeam.midfieldRating).toFloat(),
                    tackleRating = (p?.tackling ?: awayTeam.defenseRating).toFloat(),
                    gkRating = (p?.goalkeeping ?: awayTeam.defenseRating).toFloat(),
                ),
            )
        }
        return agents
    }

    fun updateJoystick(x: Float, y: Float, sprinting: Boolean) {
        pendingInput = pendingInput.copy(moveX = x.coerceIn(-1f, 1f), moveY = y.coerceIn(-1f, 1f), sprinting = sprinting)
    }

    fun setShootHeld(held: Boolean) {
        if (held) {
            pendingInput = pendingInput.copy(shootCharging = true)
        } else if (pendingInput.shootCharging) {
            shootReleasedPower = shootChargeInternal.coerceIn(0.28f, 1.0f)
            pendingInput = pendingInput.copy(shootCharging = false)
            shootChargeInternal = 0f
        }
    }

    fun triggerPassOrSwitch() { passQueued = true }
    fun triggerLobOrPress() { lobQueued = true }
    fun triggerSkillMove() { skillQueued = true }
    fun triggerCelebration() { celebrateQueued = true }

    fun setRemoteInput(input: ControlInput) {
        remoteInput = input
    }

    fun applyRemoteSnapshot(remote: MatchSnapshot) {
        state = remote
        _snapshot.value = remote
    }

    fun cycleCamera(): CameraAngle {
        val values = CameraAngle.entries
        val next = values[(values.indexOf(state.cameraAngle) + 1) % values.size]
        state = state.copy(cameraAngle = next)
        _snapshot.value = state
        return next
    }

    fun togglePause() {
        state = when (state.phase) {
            MatchPhase.PAUSED -> state.copy(phase = MatchPhase.LIVE)
            MatchPhase.LIVE, MatchPhase.KICKOFF -> state.copy(phase = MatchPhase.PAUSED)
            else -> state
        }
        _snapshot.value = state
    }

    fun skipReplay() {
        if (state.phase == MatchPhase.REPLAY || state.phase == MatchPhase.GOAL_CELEBRATION) {
            resetPositionsForKickoff(if (state.ball.lastTouchTeam == 0) 1 else 0)
            state = state.copy(phase = MatchPhase.LIVE, replayProgress = 0f)
            _snapshot.value = state
        }
    }

    fun startSecondHalf() {
        if (state.phase == MatchPhase.HALF_TIME) {
            state = state.copy(half = 2, phase = MatchPhase.KICKOFF)
            resetPositionsForKickoff(1)
            phaseTimer = 1.2f
            emitBanner("SECOND HALF", "45:00", "CYAN")
            audio?.playWhistle()
            audio?.speak("Second half is underway.", force = true)
            _snapshot.value = state
        }
    }

    fun restartDrill() {
        val drill = state.trainingDrill ?: return
        setupTrainingDrill(drill)
        _snapshot.value = state
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        fpsAccum += rawDt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            reportedFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsAccum = 0f
            fpsFrames = 0
        }

        if (state.phase == MatchPhase.PAUSED || state.phase == MatchPhase.FULL_TIME || state.phase == MatchPhase.HALF_TIME) {
            return
        }

        // Handle banner decay
        if (state.bannerEvent != null) {
            lastEventClear -= dt
            if (lastEventClear <= 0f) {
                state = state.copy(bannerEvent = null)
            }
        }

        // Decay net ripples
        val rippleL = (state.netRippleLeft - dt * 1.4f).coerceAtLeast(0f)
        val rippleR = (state.netRippleRight - dt * 1.4f).coerceAtLeast(0f)
        state = state.copy(netRippleLeft = rippleL, netRippleRight = rippleR, activeFps = reportedFps)

        if (state.phase == MatchPhase.KICKOFF) {
            phaseTimer -= dt
            if (phaseTimer <= 0f) {
                state = state.copy(phase = MatchPhase.LIVE)
            }
            _snapshot.value = state
            return
        }

        if (state.phase == MatchPhase.GOAL_CELEBRATION) {
            phaseTimer -= dt
            if (phaseTimer <= 0f) {
                if (replayBuffer.size > 30) {
                    replayCursor = 0
                    state = state.copy(phase = MatchPhase.REPLAY, replayProgress = 0f)
                } else {
                    resetPositionsForKickoff(if (state.ball.lastTouchTeam == 0) 1 else 0)
                    state = state.copy(phase = MatchPhase.LIVE)
                }
            }
            _snapshot.value = state
            return
        }

        if (state.phase == MatchPhase.REPLAY) {
            replayCursor += 1
            if (replayCursor >= replayBuffer.size) {
                resetPositionsForKickoff(if (state.ball.lastTouchTeam == 0) 1 else 0)
                state = state.copy(phase = MatchPhase.LIVE, replayProgress = 0f)
            } else {
                val frame = replayBuffer.elementAt(replayCursor)
                val byId = frame.players.associateBy { it.first }
                val updatedPlayers = state.players.map { p ->
                    val fp = byId[p.id]
                    if (fp != null) p.copy(x = fp.second, y = fp.third) else p
                }
                state = state.copy(
                    ball = state.ball.copy(x = frame.ballX, y = frame.ballY, z = frame.ballZ, ownerId = null),
                    players = updatedPlayers,
                    replayProgress = replayCursor.toFloat() / replayBuffer.size.coerceAtLeast(1),
                )
            }
            _snapshot.value = state
            return
        }

        if (state.phase == MatchPhase.FOUL_FREE_KICK) {
            phaseTimer -= dt
            if (phaseTimer <= 0f) {
                state = state.copy(phase = MatchPhase.LIVE)
            }
            _snapshot.value = state
            return
        }

        // Charge shot power bar while held
        if (pendingInput.shootCharging) {
            shootChargeInternal = (shootChargeInternal + dt * 1.35f).coerceAtMost(1.0f)
        }

        if (state.mode == MatchMode.TRAINING && state.trainingDrill != null) {
            stepTraining(dt)
            _snapshot.value = state
            return
        }

        stepLiveMatch(dt)
        recordReplayFrame()
        _snapshot.value = state
    }

    private fun stepLiveMatch(dt: Float) {
        val prevClock = state.clockSeconds
        val newClock = prevClock + dt
        val halfLimit = state.totalMatchSeconds / 2f

        if (state.half == 1 && newClock >= halfLimit) {
            state = state.copy(clockSeconds = halfLimit, phase = MatchPhase.HALF_TIME)
            emitBanner("HALF TIME", "${state.homeScore} - ${state.awayScore}", "GOLD")
            audio?.playWhistle(doubleBlast = true)
            audio?.speak("Half time. The score is ${state.homeScore} to ${state.awayScore}.", force = true)
            return
        }
        if (state.half == 2 && newClock >= state.totalMatchSeconds) {
            state = state.copy(clockSeconds = state.totalMatchSeconds, phase = MatchPhase.FULL_TIME)
            emitBanner("FULL TIME", "${state.homeScore} - ${state.awayScore}", "GOLD")
            audio?.playWhistle(doubleBlast = true)
            audio?.speak("Full time! Final score ${state.homeName} ${state.homeScore}, ${state.awayName} ${state.awayScore}.", force = true)
            return
        }

        val players = state.players.toMutableList()
        var ball = state.ball
        val diff = state.difficulty
        val isAiVsAi = state.mode == MatchMode.AI_VS_AI
        val isLanHost = state.mode == MatchMode.LAN_HOST
        val homeAttacksPositiveX = state.half == 1

        // Pick controlled player when pass button used on defense or ball moves far
        var controlledId = state.controlledPlayerId
        val ballOwner = players.firstOrNull { it.id == ball.ownerId }
        val isUserAttacking = ballOwner?.team == 0 || (ballOwner == null && ball.lastTouchTeam == 0)

        if (passQueued && !isUserAttacking && !isAiVsAi) {
            val closest = players.filter { it.team == 0 && !it.isGk && !it.sentOff && it.id != controlledId }
                .minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }
            if (closest != null) controlledId = closest.id
            passQueued = false
        }

        if (ballOwner != null && ballOwner.team == 0 && !isAiVsAi) {
            controlledId = ballOwner.id
        }

        // Auto-switch closest defender when opponent has the ball
        if (!isUserAttacking && !isAiVsAi) {
            val current = players.firstOrNull { it.id == controlledId }
            val closest = players.filter { it.team == 0 && !it.isGk && !it.sentOff }
                .minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }
            if (closest != null && (current == null || hypot(current.x - ball.x, current.y - ball.y) - hypot(closest.x - ball.x, closest.y - ball.y) > 7f)) {
                controlledId = closest.id
            }
        }

        // Process user input actions
        val controlledIdx = players.indexOfFirst { it.id == controlledId }
        if (controlledIdx >= 0 && !isAiVsAi) {
            val userP = players[controlledIdx]
            if (skillQueued) {
                players[controlledIdx] = userP.copy(skillTimer = 0.45f)
                emitBanner("SKILL MOVE", "Stepover burst", "CYAN")
                skillQueued = false
            }
            if (celebrateQueued && ball.ownerId == userP.id) {
                celebrateQueued = false
            }
            // Handle Attack actions (Pass / Lob / Shoot)
            if (ball.ownerId == userP.id) {
                val attackDir = if (homeAttacksPositiveX) 1f else -1f
                if (passQueued) {
                    passQueued = false
                    ball = performPass(userP, players, attackDir, lob = false)
                    audio?.playKick(0.55f)
                } else if (lobQueued) {
                    lobQueued = false
                    ball = performPass(userP, players, attackDir, lob = true)
                    audio?.playKick(0.75f)
                } else if (shootReleasedPower > 0f) {
                    val pwr = shootReleasedPower
                    shootReleasedPower = 0f
                    ball = performShot(userP, attackDir, pwr)
                    state = state.copy(homeShots = state.homeShots + 1)
                    if (abs(ball.vy) < 4.5f) state = state.copy(homeShotsOnTarget = state.homeShotsOnTarget + 1)
                    audio?.playKick(pwr)
                    audio?.speak("Shot from ${userP.name}!")
                }
            } else {
                // Defensive actions (Slide tackle on Shoot release / Press on Lob)
                if (shootReleasedPower > 0f) {
                    shootReleasedPower = 0f
                    val dirX = if (pendingInput.moveX == 0f && pendingInput.moveY == 0f) cos(userP.facing) else pendingInput.moveX
                    val dirY = if (pendingInput.moveX == 0f && pendingInput.moveY == 0f) sin(userP.facing) else pendingInput.moveY
                    val len = hypot(dirX, dirY).coerceAtLeast(0.01f)
                    players[controlledIdx] = userP.copy(
                        vx = (dirX / len) * 10.5f,
                        vy = (dirY / len) * 10.5f,
                        slideTimer = 0.42f,
                    )
                }
                if (lobQueued) {
                    lobQueued = false
                    // Quick teammate press towards ball
                    val tx = ball.x - userP.x
                    val ty = ball.y - userP.y
                    val d = hypot(tx, ty).coerceAtLeast(0.1f)
                    players[controlledIdx] = userP.copy(vx = (tx / d) * 8.4f, vy = (ty / d) * 8.4f)
                }
            }
        } else {
            passQueued = false; lobQueued = false; skillQueued = false; shootReleasedPower = 0f
        }

        // Update all 22 players
        val oppGoalXHome = if (homeAttacksPositiveX) PitchDim.HALF_L else -PitchDim.HALF_L
        for (i in players.indices) {
            var p = players[i]
            if (p.sentOff) continue

            val slideT = (p.slideTimer - dt).coerceAtLeast(0f)
            val skillT = (p.skillTimer - dt).coerceAtLeast(0f)
            val diveT = (p.diveTimer - dt).coerceAtLeast(0f)
            p = p.copy(slideTimer = slideT, skillTimer = skillT, diveTimer = diveT)

            val maxSpeedBase = 5.4f + (p.speedRating / 100f) * 3.1f
            val staminaFactor = 0.78f + (p.stamina / 100f) * 0.22f
            val skillBoost = if (skillT > 0f) 1.32f else 1.0f

            if (p.id == controlledId && !isAiVsAi && slideT <= 0f) {
                val mx = pendingInput.moveX
                val my = pendingInput.moveY
                val mag = hypot(mx, my)
                val sprintBoost = if (pendingInput.sprinting && p.stamina > 8f) 1.24f else 1.0f
                val targetSpeed = maxSpeedBase * staminaFactor * sprintBoost * skillBoost
                if (mag > 0.08f) {
                    val nx = mx / mag.coerceAtLeast(1f)
                    val ny = my / mag.coerceAtLeast(1f)
                    val nextVx = nx * targetSpeed
                    val nextVy = ny * targetSpeed
                    val nextStam = if (pendingInput.sprinting) (p.stamina - dt * 6.5f).coerceAtLeast(0f) else (p.stamina + dt * 2.5f).coerceAtMost(100f)
                    p = p.copy(
                        vx = nextVx,
                        vy = nextVy,
                        facing = atan2(ny, nx),
                        stamina = nextStam,
                        stridePhase = p.stridePhase + dt * targetSpeed * 1.9f,
                    )
                } else {
                    p = p.copy(vx = p.vx * 0.72f, vy = p.vy * 0.72f, stamina = (p.stamina + dt * 4f).coerceAtMost(100f))
                }
            } else if (isLanHost && p.id == state.awayControlledPlayerId && slideT <= 0f) {
                val mx = remoteInput.moveX
                val my = remoteInput.moveY
                val mag = hypot(mx, my)
                val speed = maxSpeedBase * staminaFactor * if (remoteInput.sprinting) 1.22f else 1.0f
                p = p.copy(
                    vx = if (mag > 0.08f) (mx / mag) * speed else p.vx * 0.75f,
                    vy = if (mag > 0.08f) (my / mag) * speed else p.vy * 0.75f,
                    facing = if (mag > 0.08f) atan2(my, mx) else p.facing,
                    stridePhase = p.stridePhase + dt * speed * 1.7f,
                )
            } else if (slideT <= 0f) {
                // Smart AI Movement & Goalkeeper Positioning
                val teamAttacksPos = if (p.team == 0) homeAttacksPositiveX else !homeAttacksPositiveX
                val dir = if (teamAttacksPos) 1f else -1f
                if (p.isGk) {
                    val goalX = if (teamAttacksPos) -PitchDim.HALF_L + 1.8f else PitchDim.HALF_L - 1.8f
                    val desiredY = ball.y.coerceIn(-PitchDim.GOAL_HALF_W - 0.5f, PitchDim.GOAL_HALF_W + 0.5f)
                    val dx = goalX - p.x
                    val dy = desiredY - p.y
                    val d = hypot(dx, dy)
                    // Diving save check
                    if (ball.ownerId == null && abs(ball.x - goalX) < 5.5f && abs(ball.vx) > 9f && diveT <= 0f && abs(ball.y - p.y) > 0.8f && abs(ball.y - p.y) < 5.2f) {
                        val diveDir = if (ball.y > p.y) 1f else -1f
                        p = p.copy(diveDir = diveDir, diveTimer = 0.55f, vy = diveDir * (5.2f + p.gkRating / 25f))
                    } else if (d > 0.35f) {
                        val gkSpd = (5.0f + p.gkRating / 28f) * diff.aiReaction
                        p = p.copy(vx = (dx / d) * gkSpd, vy = (dy / d) * gkSpd, facing = if (teamAttacksPos) 0f else PI.toFloat())
                    } else {
                        p = p.copy(vx = 0f, vy = 0f)
                    }
                } else {
                    val aiResult = computeOutfieldAi(p, ball, players, dir, diff, if (p.team == 0) 1f else diff.aiReaction)
                    p = aiResult.first
                    if (aiResult.second != null) {
                        ball = aiResult.second!!
                    }
                }
            }

            val nextX = (p.x + p.vx * dt).coerceIn(-PitchDim.HALF_L + 0.6f, PitchDim.HALF_L - 0.6f)
            val nextY = (p.y + p.vy * dt).coerceIn(-PitchDim.HALF_W + 0.6f, PitchDim.HALF_W - 0.6f)
            p = p.copy(x = nextX, y = nextY)
            players[i] = p
        }

        // Update Ball Physics (3D trajectory, gravity, spin curl, turf drag, goalpost bounce)
        val owner = players.firstOrNull { it.id == ball.ownerId }
        if (owner != null) {
            val lead = if (owner.skillTimer > 0f) 0.9f else 0.72f
            ball = ball.copy(
                x = owner.x + cos(owner.facing) * lead,
                y = owner.y + sin(owner.facing) * lead,
                z = PitchDim.BALL_RADIUS + abs(sin(owner.stridePhase)) * 0.08f,
                vx = owner.vx,
                vy = owner.vy,
                vz = 0f,
                spin = 0f,
                lastTouchTeam = owner.team,
            )
            // Check tackles / interceptions from opponents
            for (defender in players) {
                if (defender.team == owner.team || defender.sentOff) continue
                val dist = hypot(defender.x - owner.x, defender.y - owner.y)
                val tackleRange = if (defender.slideTimer > 0f) 1.65f else if (defender.isGk) 1.55f else 1.05f
                if (dist < tackleRange) {
                    val cleanWinChance = 0.58f + (defender.tackleRating - owner.speedRating) * 0.004f
                    if (defender.slideTimer > 0f && Random.nextFloat() > cleanWinChance) {
                        // Tactical foul & potential card!
                        val yellow = Random.nextFloat() < 0.55f
                        val idx = players.indexOfFirst { it.id == defender.id }
                        if (idx >= 0) {
                            val newYellows = defender.yellowCards + if (yellow) 1 else 0
                            val sentOff = newYellows >= 2
                            players[idx] = defender.copy(yellowCards = newYellows, sentOff = sentOff, slideTimer = 0f)
                            if (defender.team == 0) {
                                state = state.copy(homeFouls = state.homeFouls + 1, homeYellows = state.homeYellows + if (yellow) 1 else 0, homeReds = state.homeReds + if (sentOff) 1 else 0)
                            } else {
                                state = state.copy(awayFouls = state.awayFouls + 1, awayYellows = state.awayYellows + if (yellow) 1 else 0, awayReds = state.awayReds + if (sentOff) 1 else 0)
                            }
                            emitBanner(
                                if (sentOff) "RED CARD" else if (yellow) "YELLOW CARD" else "FOUL",
                                defender.name,
                                if (sentOff) "RED" else "GOLD",
                            )
                            audio?.playWhistle()
                            if (sentOff) audio?.speak("Red card! ${defender.name} is sent off!", force = true)
                            else if (yellow) audio?.speak("Yellow card shown to ${defender.name}.")
                        }
                        ball = ball.copy(ownerId = owner.id, vx = 0f, vy = 0f, vz = 0f)
                        phaseTimer = 0.75f
                        state = state.copy(phase = MatchPhase.FOUL_FREE_KICK, players = players, ball = ball)
                        return
                    } else {
                        ball = ball.copy(ownerId = defender.id, lastTouchTeam = defender.team)
                        if (defender.isGk) {
                            emitBanner("GREAT SAVE", defender.name, "CYAN")
                            audio?.speak("What a diving save by ${defender.name}!")
                        }
                        break
                    }
                }
            }
        } else {
            // Free ball 3D physics integration
            val weatherFriction = state.weather.frictionMultiplier
            val isOnGround = ball.z <= PitchDim.BALL_RADIUS + 0.05f
            val drag = if (isOnGround) 0.968f * (0.985f + (1f - weatherFriction) * 0.03f) else 0.992f

            // Magnus lateral curl force
            val curlAx = -ball.vy * ball.spin * 0.045f
            val curlAy = ball.vx * ball.spin * 0.045f

            var vx = (ball.vx + curlAx * dt) * drag
            var vy = (ball.vy + curlAy * dt) * drag
            var vz = ball.vz - 9.81f * dt * 1.45f

            var nx = ball.x + vx * dt
            var ny = ball.y + vy * dt
            var nz = ball.z + vz * dt

            if (nz < PitchDim.BALL_RADIUS) {
                nz = PitchDim.BALL_RADIUS
                if (abs(vz) > 1.8f) {
                    vz = -vz * (0.58f * weatherFriction)
                } else {
                    vz = 0f
                }
            }

            // Check goal posts & crossbar / GOAL SCORED!
            if (nx > PitchDim.HALF_L) {
                if (abs(ny) < PitchDim.GOAL_HALF_W && nz < PitchDim.GOAL_HEIGHT) {
                    if (abs(ny) > PitchDim.GOAL_HALF_W - 0.35f || nz > PitchDim.GOAL_HEIGHT - 0.28f) {
                        nx = PitchDim.HALF_L - 0.2f
                        vx = -abs(vx) * 0.62f
                        audio?.playPostClang()
                        emitBanner("WOODWORK!", "Off the post", "GOLD")
                    } else {
                        val scoringTeam = if (homeAttacksPositiveX) 0 else 1
                        handleGoalScored(scoringTeam, players, isRightGoal = true)
                        return
                    }
                } else {
                    nx = PitchDim.HALF_L - 0.5f; vx = -abs(vx) * 0.4f
                }
            } else if (nx < -PitchDim.HALF_L) {
                if (abs(ny) < PitchDim.GOAL_HALF_W && nz < PitchDim.GOAL_HEIGHT) {
                    if (abs(ny) > PitchDim.GOAL_HALF_W - 0.35f || nz > PitchDim.GOAL_HEIGHT - 0.28f) {
                        nx = -PitchDim.HALF_L + 0.2f
                        vx = abs(vx) * 0.62f
                        audio?.playPostClang()
                        emitBanner("WOODWORK!", "Off the crossbar", "GOLD")
                    } else {
                        val scoringTeam = if (homeAttacksPositiveX) 1 else 0
                        handleGoalScored(scoringTeam, players, isRightGoal = false)
                        return
                    }
                } else {
                    nx = -PitchDim.HALF_L + 0.5f; vx = abs(vx) * 0.4f
                }
            }

            // Touchline bounce-in keep-play fluid
            if (abs(ny) > PitchDim.HALF_W) {
                ny = ny.coerceIn(-PitchDim.HALF_W + 0.3f, PitchDim.HALF_W - 0.3f)
                vy = -vy * 0.52f
            }

            val nextTrail = (ball.trail + Vec3(nx, ny, nz)).takeLast(10)
            ball = ball.copy(
                x = nx,
                y = ny,
                z = nz,
                vx = vx,
                vy = vy,
                vz = vz,
                spin = ball.spin * 0.985f,
                trail = nextTrail,
            )

            // Check pickup / goalkeeper diving save
            val speed = hypot(vx, vy)
            for (p in players) {
                if (p.sentOff) continue
                val d = hypot(p.x - nx, p.y - ny)
                val reach = if (p.isGk) {
                    if (p.diveTimer > 0f) 2.6f else 1.75f
                } else 1.05f
                if (d < reach && nz < (if (p.isGk) 2.3f else 1.65f)) {
                    if (p.team == ball.lastTouchTeam && speed > 13f && d < 0.8f) continue
                    ball = ball.copy(ownerId = p.id, lastTouchTeam = p.team, trail = emptyList())
                    if (p.isGk && speed > 9f) {
                        emitBanner("SAVED!", p.name, "CYAN")
                        audio?.speak("Saved by ${p.name}!")
                    }
                    break
                }
            }
        }

        // Camera follow smoothly based on chosen CameraAngle
        val camTargetX = when (state.cameraAngle) {
            CameraAngle.GOAL_TO_GOAL -> ball.x * 0.85f
            CameraAngle.DYNAMIC -> (ball.x * 0.72f + (if (abs(ball.x) > 30f) ball.x * 0.14f else 0f))
            else -> ball.x * 0.65f
        }
        val camTargetY = ball.y * 0.45f
        val zoomTarget = when (state.cameraAngle) {
            CameraAngle.DYNAMIC -> if (abs(ball.x) > 30f) 1.24f else 1.0f
            CameraAngle.SIDELINE -> 1.12f
            else -> 1.0f
        }

        state = state.copy(
            clockSeconds = newClock,
            ball = ball,
            players = players,
            controlledPlayerId = controlledId,
            cameraX = state.cameraX + (camTargetX - state.cameraX) * 0.08f,
            cameraY = state.cameraY + (camTargetY - state.cameraY) * 0.08f,
            cameraZoom = state.cameraZoom + (zoomTarget - state.cameraZoom) * 0.05f,
            homePossessionTicks = state.homePossessionTicks + if (ball.lastTouchTeam == 0) 1 else 0,
            awayPossessionTicks = state.awayPossessionTicks + if (ball.lastTouchTeam == 1) 1 else 0,
            shootCharge = shootChargeInternal,
            isAttacking = isUserAttacking,
        )
        // Unused variable suppression helper
        @Suppress("UNUSED_EXPRESSION") oppGoalXHome
    }

    private fun computeOutfieldAi(
        p: PlayerAgent,
        ball: BallState,
        players: List<PlayerAgent>,
        attackDir: Float,
        diff: Difficulty,
        reactionMult: Float,
    ): Pair<PlayerAgent, BallState?> {
        val distBall = hypot(ball.x - p.x, ball.y - p.y)
        val hasBall = ball.ownerId == p.id
        var nextBall: BallState? = null
        val speed = (5.0f + (p.speedRating / 100f) * 2.8f) * (0.76f + 0.24f * diff.aiReaction) * reactionMult

        if (hasBall) {
            val goalX = attackDir * PitchDim.HALF_L
            val distGoal = hypot(goalX - p.x, -p.y)
            if (distGoal < 24f && Random.nextFloat() < 0.032f * diff.aiAccuracy) {
                nextBall = performShot(p, attackDir, 0.58f + Random.nextFloat() * 0.36f)
                if (p.team == 0) state = state.copy(homeShots = state.homeShots + 1) else state = state.copy(awayShots = state.awayShots + 1)
                audio?.playKick(0.8f)
                return p to nextBall
            }
            val nearestEnemy = players.filter { it.team != p.team && !it.sentOff }
                .minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            val enemyDist = nearestEnemy?.let { hypot(it.x - p.x, it.y - p.y) } ?: 99f
            if (enemyDist < 6.0f && Random.nextFloat() < 0.055f) {
                nextBall = performPass(p, players, attackDir, lob = Random.nextFloat() < 0.2f)
                audio?.playKick(0.55f)
                return p to nextBall
            }
            val tx = goalX - p.x
            val ty = (sin(p.id * 1.1f + state.clockSeconds * 0.6f) * 9f) - p.y
            val d = hypot(tx, ty).coerceAtLeast(0.1f)
            return p.copy(
                vx = (tx / d) * speed * 0.94f,
                vy = (ty / d) * speed * 0.94f,
                facing = atan2(ty, tx),
                stridePhase = p.stridePhase + 0.14f * speed,
            ) to null
        }

        // Check if this player should chase the ball
        val teammates = players.filter { it.team == p.team && !it.isGk && !it.sentOff }
        val closestMate = teammates.minByOrNull { hypot(it.x - ball.x, it.y - ball.y) }
        val teamHasBall = players.any { it.team == p.team && it.id == ball.ownerId }

        val targetX: Float
        val targetY: Float
        if (closestMate?.id == p.id && !teamHasBall && distBall < 32f) {
            targetX = ball.x
            targetY = ball.y
        } else {
            // Smart off-the-ball runs & defensive line shifting
            val ballShiftX = ball.x * 0.42f + (if (teamHasBall) attackDir * 10f else -attackDir * 5f)
            val ballShiftY = ball.y * 0.30f
            targetX = (p.anchorX * 0.6f + ballShiftX * 0.6f).coerceIn(-PitchDim.HALF_L + 8f, PitchDim.HALF_L - 8f)
            targetY = (p.anchorY * 0.72f + ballShiftY * 0.45f).coerceIn(-PitchDim.HALF_W + 4f, PitchDim.HALF_W - 4f)
        }

        val dx = targetX - p.x
        val dy = targetY - p.y
        val d = hypot(dx, dy)
        return if (d > 0.6f) {
            val s = if (closestMate?.id == p.id && !teamHasBall) speed else speed * 0.85f
            p.copy(
                vx = (dx / d) * s,
                vy = (dy / d) * s,
                facing = atan2(dy, dx),
                stridePhase = p.stridePhase + 0.10f * s,
            ) to null
        } else {
            p.copy(vx = p.vx * 0.7f, vy = p.vy * 0.7f) to null
        }
    }

    private fun performPass(passer: PlayerAgent, players: List<PlayerAgent>, attackDir: Float, lob: Boolean): BallState {
        val candidates = players.filter { it.team == passer.team && it.id != passer.id && !it.sentOff }
        val aimX = if (abs(pendingInput.moveX) > 0.1f && passer.team == 0) pendingInput.moveX else cos(passer.facing)
        val aimY = if (abs(pendingInput.moveY) > 0.1f && passer.team == 0) pendingInput.moveY else sin(passer.facing)

        val target = candidates.maxByOrNull { mate ->
            val dx = mate.x - passer.x
            val dy = mate.y - passer.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val dot = (dx * aimX + dy * aimY) / dist
            val forwardBonus = if (lob && dx * attackDir > 8f) 0.45f else 0f
            dot + forwardBonus - (dist * 0.008f)
        } ?: return state.ball.copy(ownerId = null)

        val dx = target.x + target.vx * 0.4f - passer.x
        val dy = target.y + target.vy * 0.4f - passer.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val spd = if (lob) 17.5f + dist * 0.2f else 19.0f + dist * 0.24f
        val err = (1f - passer.passRating / 100f) * 1.4f
        return BallState(
            x = passer.x + (dx / dist) * 1.0f,
            y = passer.y + (dy / dist) * 1.0f,
            z = PitchDim.BALL_RADIUS,
            vx = (dx / dist) * spd + Random.nextFloat() * err - err / 2f,
            vy = (dy / dist) * spd + Random.nextFloat() * err - err / 2f,
            vz = if (lob) 7.8f else 0.7f,
            spin = if (lob) (if (passer.y > 0) -1.2f else 1.2f) else 0f,
            ownerId = null,
            lastTouchTeam = passer.team,
        )
    }

    private fun performShot(shooter: PlayerAgent, attackDir: Float, power: Float): BallState {
        val goalX = attackDir * PitchDim.HALF_L
        val aimOffset = if (shooter.team == 0 && abs(pendingInput.moveY) > 0.12f) {
            pendingInput.moveY.coerceIn(-1f, 1f) * (PitchDim.GOAL_HALF_W * 0.92f)
        } else {
            (Random.nextFloat() * 2f - 1f) * (PitchDim.GOAL_HALF_W * 0.85f)
        }
        val dx = goalX - shooter.x
        val dy = aimOffset - shooter.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val spd = 22f + power * 18f
        val spread = (1f - shooter.shootRating / 100f) * 2.4f
        return BallState(
            x = shooter.x + (dx / dist) * 1.0f,
            y = shooter.y + (dy / dist) * 1.0f,
            z = PitchDim.BALL_RADIUS + 0.1f,
            vx = (dx / dist) * spd,
            vy = (dy / dist) * spd + (Random.nextFloat() * spread - spread / 2f),
            vz = 1.8f + power * 5.6f,
            spin = if (shooter.y > 0f) -2.4f * power else 2.4f * power,
            ownerId = null,
            lastTouchTeam = shooter.team,
        )
    }

    private fun handleGoalScored(scoringTeam: Int, players: List<PlayerAgent>, isRightGoal: Boolean) {
        val scorer = players.firstOrNull { it.team == scoringTeam && !it.isGk }
            ?: players.firstOrNull { it.team == scoringTeam }
        val minute = ((state.clockSeconds / state.totalMatchSeconds) * 90f).toInt().coerceIn(1, 90)
        val label = "${scorer?.name ?: "Goal"} ($minute')"

        val newHome = state.homeScore + if (scoringTeam == 0) 1 else 0
        val newAway = state.awayScore + if (scoringTeam == 1) 1 else 0

        state = state.copy(
            homeScore = newHome,
            awayScore = newAway,
            scorers = state.scorers + label,
            phase = MatchPhase.GOAL_CELEBRATION,
            netRippleLeft = if (!isRightGoal) 1.0f else state.netRippleLeft,
            netRippleRight = if (isRightGoal) 1.0f else state.netRippleRight,
            ball = state.ball.copy(ownerId = null, vx = state.ball.vx * 0.25f, vy = state.ball.vy * 0.25f),
            players = players,
        )
        phaseTimer = 1.8f
        val teamTitle = if (scoringTeam == 0) state.homeName else state.awayName
        emitBanner("GOAL!", "${scorer?.name ?: teamTitle} • $minute'", if (scoringTeam == 0) "EMERALD" else "RED")
        audio?.playGoalRoar()
        audio?.speak("Goal for $teamTitle! ${scorer?.name ?: ""} finds the back of the net!", force = true)
        _snapshot.value = state
    }

    private fun resetPositionsForKickoff(kickoffTeam: Int) {
        val resetPlayers = state.players.map { p ->
            val halfSwap = if (state.half == 2) -1f else 1f
            val rx = p.anchorX * halfSwap
            val ry = p.anchorY * halfSwap
            p.copy(
                x = if (p.team == kickoffTeam && p.id == (if (p.team == 0) 10 else 21)) (if (p.team == 0) -0.8f else 0.8f) else rx,
                y = if (p.team == kickoffTeam && p.id == (if (p.team == 0) 10 else 21)) 0f else ry,
                vx = 0f,
                vy = 0f,
                diveDir = 0f,
                diveTimer = 0f,
                slideTimer = 0f,
            )
        }
        val kickoffOwner = resetPlayers.firstOrNull { it.team == kickoffTeam && !it.isGk && it.id == (if (kickoffTeam == 0) 10 else 21) }?.id
        replayBuffer.clear()
        state = state.copy(
            players = resetPlayers,
            ball = BallState(x = 0f, y = 0f, z = PitchDim.BALL_RADIUS, ownerId = kickoffOwner, lastTouchTeam = kickoffTeam),
        )
        phaseTimer = 1.0f
    }

    private fun recordReplayFrame() {
        if (replayBuffer.size >= 180) replayBuffer.removeFirst()
        replayBuffer.addLast(
            ReplayFrame(
                ballX = state.ball.x,
                ballY = state.ball.y,
                ballZ = state.ball.z,
                players = state.players.map { Triple(it.id, it.x, it.y) },
            ),
        )
    }

    private fun setupTrainingDrill(drill: TrainingDrill) {
        val striker = state.players.lastOrNull { it.team == 0 }?.copy(x = 30f, y = 0f, vx = 0f, vy = 0f, facing = 0f) ?: return
        val gk = state.players.firstOrNull { it.team == 1 && it.isGk }?.copy(x = PitchDim.HALF_L - 1.5f, y = 0f, vx = 0f, vy = 0f) ?: return
        val targets = mutableListOf<TargetRing>()
        val cones = mutableListOf<ConeObstacle>()
        val drillPlayers = mutableListOf(gk)

        when (drill) {
            TrainingDrill.FREE_KICKS -> {
                drillPlayers.add(striker.copy(x = 28f, y = 4f))
                // Defensive wall mannequins
                for (w in 0 until 4) {
                    drillPlayers.add(gk.copy(id = 90 + w, isGk = false, x = 37f, y = 1.2f + w * 0.9f, name = "Wall"))
                }
                targets.add(TargetRing(PitchDim.HALF_L - 0.5f, -2.5f, 1.7f, 1.2f))
                targets.add(TargetRing(PitchDim.HALF_L - 0.5f, 2.5f, 1.7f, 1.2f))
                state = state.copy(
                    players = drillPlayers,
                    controlledPlayerId = striker.id,
                    ball = BallState(x = 29f, y = 3.8f, z = PitchDim.BALL_RADIUS, ownerId = striker.id),
                    trainingTargets = targets,
                    trainingCones = emptyList(),
                    trainingTimer = 0f,
                    cameraX = 36f,
                    cameraY = 0f,
                )
            }
            TrainingDrill.PENALTIES -> {
                drillPlayers.add(striker.copy(x = PitchDim.HALF_L - 12.2f, y = 0f))
                targets.add(TargetRing(PitchDim.HALF_L - 0.5f, -2.6f, 0.8f, 1.1f))
                targets.add(TargetRing(PitchDim.HALF_L - 0.5f, 2.6f, 1.6f, 1.1f))
                state = state.copy(
                    players = drillPlayers,
                    controlledPlayerId = striker.id,
                    ball = BallState(x = PitchDim.HALF_L - 11f, y = 0f, z = PitchDim.BALL_RADIUS, ownerId = striker.id),
                    trainingTargets = targets,
                    trainingCones = emptyList(),
                    trainingTimer = 0f,
                    cameraX = PitchDim.HALF_L - 10f,
                    cameraY = 0f,
                )
            }
            TrainingDrill.CORNERS -> {
                val cornerTaker = striker.copy(x = PitchDim.HALF_L - 1.2f, y = PitchDim.HALF_W - 1.2f, facing = -2.3f)
                val targetStriker = gk.copy(id = 88, team = 0, isGk = false, x = PitchDim.HALF_L - 9f, y = 0f, name = "Target Man")
                drillPlayers.add(cornerTaker)
                drillPlayers.add(targetStriker)
                state = state.copy(
                    players = drillPlayers,
                    controlledPlayerId = cornerTaker.id,
                    ball = BallState(x = PitchDim.HALF_L - 0.6f, y = PitchDim.HALF_W - 0.6f, ownerId = cornerTaker.id),
                    trainingTargets = listOf(TargetRing(PitchDim.HALF_L - 8f, 0f, 0.6f, 3.2f)),
                    trainingCones = emptyList(),
                    cameraX = PitchDim.HALF_L - 16f,
                    cameraY = 8f,
                )
            }
            TrainingDrill.DRIBBLING -> {
                drillPlayers.add(striker.copy(x = 6f, y = 0f))
                for (c in 0 until 6) {
                    cones.add(ConeObstacle(14f + c * 5.2f, if (c % 2 == 0) -3.5f else 3.5f))
                }
                state = state.copy(
                    players = drillPlayers,
                    controlledPlayerId = striker.id,
                    ball = BallState(x = 6.8f, y = 0f, ownerId = striker.id),
                    trainingTargets = emptyList(),
                    trainingCones = cones,
                    trainingTimer = 0f,
                    cameraX = 24f,
                    cameraY = 0f,
                )
            }
        }
        emitBanner(drill.title.uppercase(), drill.subtitle, "CYAN")
    }

    private fun stepTraining(dt: Float) {
        val players = state.players.toMutableList()
        var ball = state.ball
        val drill = state.trainingDrill ?: return
        val controlledIdx = players.indexOfFirst { it.id == state.controlledPlayerId }
        val gkIdx = players.indexOfFirst { it.isGk }

        if (controlledIdx >= 0) {
            var p = players[controlledIdx]
            val mx = pendingInput.moveX
            val my = pendingInput.moveY
            val mag = hypot(mx, my)
            val spd = if (pendingInput.sprinting) 9.0f else 6.8f
            if (mag > 0.08f && drill != TrainingDrill.PENALTIES && drill != TrainingDrill.FREE_KICKS) {
                p = p.copy(
                    x = (p.x + (mx / mag) * spd * dt).coerceIn(-10f, PitchDim.HALF_L - 1.5f),
                    y = (p.y + (my / mag) * spd * dt).coerceIn(-PitchDim.HALF_W + 1f, PitchDim.HALF_W - 1f),
                    facing = atan2(my, mx),
                    stridePhase = p.stridePhase + dt * spd * 1.8f,
                )
                players[controlledIdx] = p
            }

            if (ball.ownerId == p.id && (shootReleasedPower > 0f || lobQueued || passQueued)) {
                val pwr = if (shootReleasedPower > 0f) shootReleasedPower else 0.72f
                shootReleasedPower = 0f; lobQueued = false; passQueued = false
                ball = if (drill == TrainingDrill.CORNERS) {
                    BallState(
                        x = p.x,
                        y = p.y,
                        z = 0.5f,
                        vx = -9.5f,
                        vy = -23f,
                        vz = 7.6f,
                        spin = -3.8f,
                        ownerId = null,
                    )
                } else {
                    performShot(p, 1f, pwr)
                }
                state = state.copy(trainingAttempts = state.trainingAttempts + 1)
                audio?.playKick(pwr)

                // Keeper dives on penalties/free kicks
                if (gkIdx >= 0) {
                    val diveSide = if (Random.nextBoolean()) 1f else -1f
                    players[gkIdx] = players[gkIdx].copy(diveDir = diveSide, diveTimer = 0.65f, vy = diveSide * 5.8f)
                }
            }
        }

        // Update cones clearance in Dribbling drill
        var updatedCones = state.trainingCones
        if (drill == TrainingDrill.DRIBBLING && controlledIdx >= 0) {
            val runner = players[controlledIdx]
            updatedCones = state.trainingCones.map { cone ->
                if (!cone.cleared && hypot(runner.x - cone.x, runner.y - cone.y) < 2.2f) {
                    state = state.copy(trainingScore = state.trainingScore + 100)
                    cone.copy(cleared = true)
                } else cone
            }
        }

        // Ball motion in training
        if (ball.ownerId != null) {
            val o = players.firstOrNull { it.id == ball.ownerId }
            if (o != null) {
                ball = ball.copy(x = o.x + cos(o.facing) * 0.75f, y = o.y + sin(o.facing) * 0.75f, z = PitchDim.BALL_RADIUS)
            }
        } else {
            val vx = (ball.vx - ball.vy * ball.spin * 0.045f * dt) * 0.99f
            val vy = (ball.vy + ball.vx * ball.spin * 0.045f * dt) * 0.99f
            val vz = ball.vz - 9.81f * dt * 1.35f
            val nx = ball.x + vx * dt
            val ny = ball.y + vy * dt
            val nz = (ball.z + vz * dt).coerceAtLeast(PitchDim.BALL_RADIUS)

            // Check goal hit!
            if (nx >= PitchDim.HALF_L - 0.3f) {
                val isGoal = abs(ny) < PitchDim.GOAL_HALF_W && nz < PitchDim.GOAL_HEIGHT
                if (isGoal) {
                    val bonus = if (state.trainingTargets.any { hypot(ny - it.y, nz - it.z) < 2.2f }) 250 else 100
                    state = state.copy(
                        trainingHits = state.trainingHits + 1,
                        trainingScore = state.trainingScore + bonus,
                        netRippleRight = 1.0f,
                    )
                    emitBanner(if (bonus > 100) "TOP BINS!" else "GOAL!", "+$bonus PTS", "EMERALD")
                    audio?.playGoalRoar()
                } else {
                    emitBanner("WIDE", "Try again", "GOLD")
                }
                setupTrainingDrill(drill)
                return
            }
            ball = ball.copy(x = nx, y = ny, z = nz, vx = vx, vy = vy, vz = vz, trail = (ball.trail + Vec3(nx, ny, nz)).takeLast(12))
            if (hypot(vx, vy) < 1.2f && nz < 0.4f) {
                setupTrainingDrill(drill)
                return
            }
        }

        // Move keeper slowly back
        if (gkIdx >= 0) {
            val gk = players[gkIdx]
            players[gkIdx] = gk.copy(
                y = (gk.y + gk.vy * dt).coerceIn(-PitchDim.GOAL_HALF_W, PitchDim.GOAL_HALF_W),
                vy = gk.vy * 0.92f,
                diveTimer = (gk.diveTimer - dt).coerceAtLeast(0f),
            )
        }

        state = state.copy(
            players = players,
            ball = ball,
            trainingCones = updatedCones,
            trainingTimer = state.trainingTimer + dt,
            shootCharge = shootChargeInternal,
        )
    }

    private fun emitBanner(title: String, subtitle: String, accent: String) {
        eventSeq++
        lastEventClear = 2.0f
        state = state.copy(bannerEvent = MatchHudEvent(eventSeq, title, subtitle, accent))
    }

    fun buildSummary(): MatchSummary {
        val totalPos = (state.homePossessionTicks + state.awayPossessionTicks).coerceAtLeast(1)
        val homePos = (state.homePossessionTicks * 100) / totalPos
        val motm = state.scorers.firstOrNull()?.substringBefore(" (")
            ?: state.players.firstOrNull { !it.isGk }?.name
            ?: homeTeam.name
        return MatchSummary(
            homeTeamId = homeTeam.id,
            awayTeamId = awayTeam.id,
            homeTeamName = homeTeam.name,
            awayTeamName = awayTeam.name,
            homeScore = state.homeScore,
            awayScore = state.awayScore,
            homePossession = homePos,
            awayPossession = 100 - homePos,
            homeShots = state.homeShots,
            awayShots = state.awayShots,
            homeShotsOnTarget = state.homeShotsOnTarget,
            awayShotsOnTarget = state.awayShotsOnTarget,
            homeFouls = state.homeFouls,
            awayFouls = state.awayFouls,
            homeYellowCards = state.homeYellows,
            awayYellowCards = state.awayYellows,
            homeRedCards = state.homeReds,
            awayRedCards = state.awayReds,
            mode = state.mode,
            fixtureId = config.fixtureId,
            cupFixtureId = config.cupFixtureId,
            manOfTheMatch = motm,
            scorers = state.scorers,
        )
    }
}
