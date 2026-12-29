package com.example.data.repository

import com.example.data.db.ApexPitchDatabase
import com.example.data.db.CupFixtureEntity
import com.example.data.db.FixtureEntity
import com.example.data.db.LeagueEntity
import com.example.data.db.LedgerEntryEntity
import com.example.data.db.PlayerEntity
import com.example.data.db.SaveSlotEntity
import com.example.data.db.StandingEntity
import com.example.data.db.TeamEntity
import com.example.data.db.YouthProspectEntity
import com.example.data.model.KitPattern
import com.example.data.model.MatchSummary
import com.example.data.model.Position
import com.example.data.seed.LeaguesSeed
import com.example.data.seed.NationalTeamsSeed
import com.example.data.seed.PlayerGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.random.Random

class GameRepository(private val db: ApexPitchDatabase) {

    private val leagueDao = db.leagueDao()
    private val teamDao = db.teamDao()
    private val playerDao = db.playerDao()
    private val careerDao = db.careerDao()

    val leaguesFlow: Flow<List<LeagueEntity>> = leagueDao.observeAll()
    val clubsFlow: Flow<List<TeamEntity>> = teamDao.observeClubs()
    val nationalTeamsFlow: Flow<List<TeamEntity>> = teamDao.observeNationalTeams()
    val customTeamsFlow: Flow<List<TeamEntity>> = teamDao.observeCustomTeams()
    val saveSlotsFlow: Flow<List<SaveSlotEntity>> = careerDao.observeSlots()

    fun observeTeam(teamId: String): Flow<TeamEntity?> = teamDao.observeById(teamId)
    fun observeSquad(teamId: String): Flow<List<PlayerEntity>> = playerDao.observeByTeam(teamId)
    fun observeSlot(slotId: Int): Flow<SaveSlotEntity?> = careerDao.observeSlot(slotId)
    fun observeStandings(slotId: Int): Flow<List<StandingEntity>> = careerDao.observeStandings(slotId)
    fun observeFixtures(slotId: Int): Flow<List<FixtureEntity>> = careerDao.observeFixtures(slotId)
    fun observeCupFixtures(slotId: Int): Flow<List<CupFixtureEntity>> = careerDao.observeCupFixtures(slotId)
    fun observeProspects(slotId: Int): Flow<List<YouthProspectEntity>> = careerDao.observeProspects(slotId)
    fun observeLedger(slotId: Int): Flow<List<LedgerEntryEntity>> = careerDao.observeLedger(slotId)

    suspend fun getTeam(teamId: String): TeamEntity? = teamDao.getById(teamId)
    suspend fun getSquad(teamId: String): List<PlayerEntity> = playerDao.getByTeam(teamId)
    suspend fun getNationalTeams(): List<TeamEntity> = teamDao.getNationalTeams()

    /**
     * Seeds all 16 leagues, global clubs, and ALL 211 FIFA national teams into local SQLite
     * on first launch. Safe & idempotent.
     */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (leagueDao.count() > 0 && teamDao.countNationalTeams() >= 211 && playerDao.count() > 1000) {
            return@withContext
        }
        val leagues = LeaguesSeed.leagues
        leagueDao.insertAll(leagues)

        val clubs = LeaguesSeed.buildClubs()
        val nations = NationalTeamsSeed.buildNationalTeams()
        val allTeams = clubs + nations
        teamDao.insertAll(allTeams)

        // Generate 18-man squads for clubs and 15-man squads for nations to keep seed instant & compact
        val batchPlayers = ArrayList<PlayerEntity>(allTeams.size * 16)
        for (team in clubs) {
            batchPlayers.addAll(PlayerGenerator.generateSquad(team.id, team.country, team.overallRating, count = 18))
        }
        for (nation in nations) {
            batchPlayers.addAll(PlayerGenerator.generateSquad(nation.id, nation.country, nation.overallRating, count = 15))
        }
        // Insert in chunks to stay well under SQLite variable limits
        batchPlayers.chunked(400).forEach { chunk ->
            playerDao.insertAll(chunk)
        }
    }

    suspend fun createCareerSlot(
        clubName: String,
        shortCode: String,
        primaryHex: String,
        secondaryHex: String,
        stadiumName: String,
        pattern: KitPattern,
        customCrestPath: String?,
        startingTier: Int = 3,
    ): SaveSlotEntity = withContext(Dispatchers.IO) {
        val cleanName = clubName.trim().ifBlank { "Apex Sovereign FC" }
        val cleanCode = shortCode.trim().uppercase().take(3).ifBlank { "APX" }
        val clubId = "career_club_${System.currentTimeMillis()}"
        val baseOvr = when (startingTier) {
            1 -> 79
            2 -> 71
            else -> 63
        }
        val startBudget = when (startingTier) {
            1 -> 35_000_000L
            2 -> 14_000_000L
            else -> 6_500_000L
        }

        val clubTeam = TeamEntity(
            id = clubId,
            name = cleanName,
            shortCode = cleanCode,
            kind = "CAREER_CUSTOM",
            leagueId = "career_div_$startingTier",
            confederation = "UEFA",
            country = "Custom",
            attackRating = baseOvr + 1,
            midfieldRating = baseOvr,
            defenseRating = baseOvr - 1,
            overallRating = baseOvr,
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            accentHex = "#F5B700",
            kitPattern = pattern.name,
            awayPrimaryHex = if (primaryHex.equals("#F8FAFC", true)) "#111827" else "#F8FAFC",
            awaySecondaryHex = primaryHex,
            stadiumName = stadiumName.trim().ifBlank { "$cleanName Park" },
            budget = startBudget,
            customCrestPath = customCrestPath,
            isUserControlled = true,
        )
        teamDao.insert(clubTeam)

        val starterSquad = PlayerGenerator.generateSquad(clubId, "International", baseOvr, count = 18)
        playerDao.insertAll(starterSquad)

        val slot = SaveSlotEntity(
            slotName = "$cleanName • S1",
            clubId = clubId,
            clubName = cleanName,
            clubShortCode = cleanCode,
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            season = 1,
            week = 1,
            divisionTier = startingTier,
            budget = startBudget,
            stadiumName = clubTeam.stadiumName,
            stadiumLevel = 1,
            trainingLevel = 1,
            medicalLevel = 1,
            commercialLevel = 1,
        )
        val slotId = careerDao.insertSlot(slot).toInt()
        val savedSlot = slot.copy(slotId = slotId)

        setupDivisionSeason(savedSlot, clubTeam)
        refreshYouthProspects(savedSlot)
        careerDao.insertLedger(
            LedgerEntryEntity(
                slotId = slotId,
                season = 1,
                week = 1,
                category = "Sponsor",
                description = "Founding club investment grant",
                amount = startBudget,
            ),
        )
        savedSlot
    }

    private suspend fun setupDivisionSeason(slot: SaveSlotEntity, userClub: TeamEntity) {
        val pool = when (slot.divisionTier) {
            1 -> teamDao.getTeamsByLeague("eng_1").take(5)
            2 -> teamDao.getTeamsByLeague("eng_2").take(5)
            else -> teamDao.getTeamsByLeague("nga_1").take(5)
        }.ifEmpty {
            listOfNotNull(teamDao.getById("club_lee"), teamDao.getById("club_sou"))
        }

        val divisionTeams = (listOf(userClub) + pool).distinctBy { it.id }.take(6)

        careerDao.clearStandings(slot.slotId)
        careerDao.clearFixtures(slot.slotId)
        careerDao.clearCupFixtures(slot.slotId)

        careerDao.insertStandings(
            divisionTeams.map {
                StandingEntity(
                    slotId = slot.slotId,
                    teamId = it.id,
                    teamName = it.name,
                    shortCode = it.shortCode,
                    primaryHex = it.primaryHex,
                )
            },
        )

        // Generate double round-robin fixtures (10 matchweeks for fast exciting seasons)
        val fixtures = mutableListOf<FixtureEntity>()
        val n = divisionTeams.size
        val rotated = divisionTeams.toMutableList()
        var weekCounter = 1
        repeat(2) { leg ->
            for (round in 0 until n - 1) {
                for (i in 0 until n / 2) {
                    val t1 = rotated[i]
                    val t2 = rotated[n - 1 - i]
                    val home = if (leg == 0) t1 else t2
                    val away = if (leg == 0) t2 else t1
                    fixtures.add(
                        FixtureEntity(
                            slotId = slot.slotId,
                            week = weekCounter,
                            homeTeamId = home.id,
                            awayTeamId = away.id,
                            homeTeamName = home.name,
                            awayTeamName = away.name,
                        ),
                    )
                }
                weekCounter++
                val last = rotated.removeAt(rotated.size - 1)
                rotated.add(1, last)
            }
        }
        careerDao.insertFixtures(fixtures)

        // Seed Domestic Cup & Continental Cup Quarter-Finals
        val cupOpponents = listOf("club_rma", "club_bay", "club_int", "club_psg", "club_hil", "club_fla", "club_alah")
            .mapNotNull { teamDao.getById(it) }
        val opp1 = cupOpponents.getOrNull(0) ?: divisionTeams.last()
        val cupItems = mutableListOf(
            CupFixtureEntity(
                slotId = slot.slotId,
                competitionName = "Domestic Sovereign Cup",
                roundName = "QF",
                roundOrder = 1,
                homeTeamId = userClub.id,
                awayTeamId = divisionTeams.last().id,
                homeTeamName = userClub.name,
                awayTeamName = divisionTeams.last().name,
            ),
            CupFixtureEntity(
                slotId = slot.slotId,
                competitionName = "Continental Champions Cup",
                roundName = "QF",
                roundOrder = 1,
                homeTeamId = userClub.id,
                awayTeamId = opp1.id,
                homeTeamName = userClub.name,
                awayTeamName = opp1.name,
            ),
        )
        careerDao.insertCupFixtures(cupItems)
    }

    suspend fun recordMatchResult(slotId: Int, summary: MatchSummary): Long = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext 0L
        val clubTeam = teamDao.getById(slot.clubId) ?: return@withContext 0L
        var earned = 0L

        val fixtureId = summary.fixtureId
        if (fixtureId != null) {
            val fixture = careerDao.getFixtureById(fixtureId)
            if (fixture != null && !fixture.played) {
                careerDao.updateFixture(
                    fixture.copy(
                        homeScore = summary.homeScore,
                        awayScore = summary.awayScore,
                        played = true,
                    ),
                )
                applyResultToStandings(slotId, fixture.homeTeamId, fixture.awayTeamId, summary.homeScore, summary.awayScore)
                // Simulate the other matches in the same matchweek
                val others = careerDao.getFixturesForWeek(slotId, fixture.week).filter { !it.played }
                for (other in others) {
                    val rng = Random(other.id + System.currentTimeMillis())
                    val hs = rng.nextInt(0, 4)
                    val aws = rng.nextInt(0, 3)
                    careerDao.updateFixture(other.copy(homeScore = hs, awayScore = aws, played = true))
                    applyResultToStandings(slotId, other.homeTeamId, other.awayTeamId, hs, aws)
                }

                // Economy: Matchday + Commercial Sponsor - Squad Wages
                val squad = playerDao.getByTeam(slot.clubId)
                val weeklyWages = squad.sumOf { it.weeklyWage }
                val ticketIncome = (slot.stadiumLevel * 280_000L) + if (fixture.homeTeamId == slot.clubId) 220_000L else 60_000L
                val sponsorIncome = slot.commercialLevel * 180_000L
                val userIsHome = fixture.homeTeamId == slot.clubId
                val userWon = (userIsHome && summary.homeScore > summary.awayScore) || (!userIsHome && summary.awayScore > summary.homeScore)
                val winBonus = if (userWon) 320_000L else if (summary.homeScore == summary.awayScore) 120_000L else 0L
                earned = ticketIncome + sponsorIncome + winBonus - (weeklyWages / 4L)

                careerDao.insertLedger(
                    LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Matchday", description = "Matchday tickets vs ${summary.awayTeamName}", amount = ticketIncome),
                )
                if (winBonus > 0) {
                    careerDao.insertLedger(
                        LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Prize", description = if (userWon) "Victory bonus" else "Draw bonus", amount = winBonus),
                    )
                }
                careerDao.insertLedger(
                    LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Wages", description = "Weekly squad payroll", amount = -(weeklyWages / 4L)),
                )

                // Apply stamina/fitness drop + medical center recovery
                val recoveryBonus = slot.medicalLevel * 2
                val updatedSquad = squad.map { p ->
                    val drain = if (p.isStarting) Random.nextInt(5, 11) else 0
                    val nextFit = (p.fitness - drain + recoveryBonus).coerceIn(55, 100)
                    p.copy(fitness = nextFit, goals = p.goals + if (summary.scorers.contains(p.name)) 1 else 0)
                }
                playerDao.updateAll(updatedSquad)

                // International management offer check after week 4
                val offerTeamId = if (slot.internationalTeamId == null && slot.week >= 4) {
                    slot.internationalOfferTeamId ?: listOf("nat_nga", "nat_usa", "nat_jpn", "nat_mar", "nat_col", "nat_bel").random()
                } else {
                    slot.internationalOfferTeamId
                }

                careerDao.updateSlot(
                    slot.copy(
                        week = (slot.week + 1).coerceAtMost(11),
                        budget = (slot.budget + earned).coerceAtLeast(100_000L),
                        internationalOfferTeamId = offerTeamId,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
        }

        val cupId = summary.cupFixtureId
        if (cupId != null) {
            val cup = careerDao.getCupFixtureById(cupId)
            if (cup != null && !cup.played) {
                val userWon = if (cup.homeTeamId == slot.clubId) summary.homeScore >= summary.awayScore else summary.awayScore >= summary.homeScore
                val winnerId = if (userWon) slot.clubId else if (cup.homeTeamId == slot.clubId) cup.awayTeamId else cup.homeTeamId
                careerDao.updateCupFixture(
                    cup.copy(
                        homeScore = summary.homeScore,
                        awayScore = summary.awayScore,
                        winnerTeamId = winnerId,
                        played = true,
                    ),
                )
                if (userWon) {
                    val prize = cup.roundOrder * 1_200_000L
                    earned += prize
                    careerDao.insertLedger(
                        LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Prize", description = "${cup.competitionName} ${cup.roundName} win", amount = prize),
                    )
                    if (cup.roundOrder < 3) {
                        val nextRound = if (cup.roundOrder == 1) "SF" else "FINAL"
                        val nextOpp = teamDao.getById(if (cup.roundOrder == 1) "club_fcb" else "club_rma") ?: clubTeam
                        careerDao.insertCupFixtures(
                            listOf(
                                CupFixtureEntity(
                                    slotId = slotId,
                                    competitionName = cup.competitionName,
                                    roundName = nextRound,
                                    roundOrder = cup.roundOrder + 1,
                                    homeTeamId = slot.clubId,
                                    awayTeamId = nextOpp.id,
                                    homeTeamName = clubTeam.name,
                                    awayTeamName = nextOpp.name,
                                ),
                            ),
                        )
                        careerDao.updateSlot(slot.copy(budget = slot.budget + prize, updatedAt = System.currentTimeMillis()))
                    } else {
                        careerDao.updateSlot(
                            slot.copy(
                                budget = slot.budget + prize + 5_000_000L,
                                trophiesWon = slot.trophiesWon + 1,
                                updatedAt = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
            }
        }
        earned
    }

    private suspend fun applyResultToStandings(slotId: Int, homeId: String, awayId: String, homeScore: Int, awayScore: Int) {
        val list = careerDao.getStandings(slotId)
        val home = list.firstOrNull { it.teamId == homeId } ?: return
        val away = list.firstOrNull { it.teamId == awayId } ?: return
        careerDao.updateStanding(
            home.copy(
                played = home.played + 1,
                won = home.won + if (homeScore > awayScore) 1 else 0,
                drawn = home.drawn + if (homeScore == awayScore) 1 else 0,
                lost = home.lost + if (homeScore < awayScore) 1 else 0,
                goalsFor = home.goalsFor + homeScore,
                goalsAgainst = home.goalsAgainst + awayScore,
                points = home.points + if (homeScore > awayScore) 3 else if (homeScore == awayScore) 1 else 0,
            ),
        )
        careerDao.updateStanding(
            away.copy(
                played = away.played + 1,
                won = away.won + if (awayScore > homeScore) 1 else 0,
                drawn = away.drawn + if (awayScore == homeScore) 1 else 0,
                lost = away.lost + if (awayScore < homeScore) 1 else 0,
                goalsFor = away.goalsFor + awayScore,
                goalsAgainst = away.goalsAgainst + homeScore,
                points = away.points + if (awayScore > homeScore) 3 else if (awayScore == homeScore) 1 else 0,
            ),
        )
    }

    suspend fun simulateNextWeek(slotId: Int): String = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext "No active career"
        val pending = careerDao.getFixturesForWeek(slotId, slot.week).firstOrNull {
            !it.played && (it.homeTeamId == slot.clubId || it.awayTeamId == slot.clubId)
        } ?: return@withContext "Season complete! Start next season."
        val club = teamDao.getById(slot.clubId)
        val oppId = if (pending.homeTeamId == slot.clubId) pending.awayTeamId else pending.homeTeamId
        val opp = teamDao.getById(oppId)
        val diff = ((club?.overallRating ?: 65) - (opp?.overallRating ?: 65)) / 6
        val userGoals = (Random.nextInt(0, 4) + diff).coerceIn(0, 5)
        val oppGoals = Random.nextInt(0, 3).coerceIn(0, 4)
        val homeScore = if (pending.homeTeamId == slot.clubId) userGoals else oppGoals
        val awayScore = if (pending.homeTeamId == slot.clubId) oppGoals else userGoals
        recordMatchResult(
            slotId,
            MatchSummary(
                homeTeamId = pending.homeTeamId,
                awayTeamId = pending.awayTeamId,
                homeTeamName = pending.homeTeamName,
                awayTeamName = pending.awayTeamName,
                homeScore = homeScore,
                awayScore = awayScore,
                homePossession = 54,
                awayPossession = 46,
                homeShots = 8,
                awayShots = 6,
                homeShotsOnTarget = 4,
                awayShotsOnTarget = 2,
                homeFouls = 3,
                awayFouls = 4,
                homeYellowCards = 1,
                awayYellowCards = 1,
                homeRedCards = 0,
                awayRedCards = 0,
                mode = com.example.data.model.MatchMode.CAREER_LEAGUE,
                fixtureId = pending.id,
            ),
        )
        "${pending.homeTeamName} $homeScore - $awayScore ${pending.awayTeamName}"
    }

    suspend fun advanceSeason(slotId: Int): String = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext "No save found"
        val standings = careerDao.getStandings(slotId)
        val rank = standings.indexOfFirst { it.teamId == slot.clubId } + 1
        val promoted = rank in 1..2 && slot.divisionTier > 1
        val relegated = rank >= standings.size && slot.divisionTier < 3
        val newTier = when {
            promoted -> slot.divisionTier - 1
            relegated -> slot.divisionTier + 1
            else -> slot.divisionTier
        }
        val prizeMoney = when (rank) {
            1 -> 12_000_000L
            2 -> 7_500_000L
            3 -> 4_000_000L
            else -> 2_000_000L
        }

        // Apply age-based growth/decline to user squad
        val squad = playerDao.getByTeam(slot.clubId).map { PlayerGenerator.computeOverallForAgeCurve(it) }
        playerDao.updateAll(squad)

        val avgOvr = squad.map { it.overall }.average().toInt().coerceIn(50, 95)
        val club = teamDao.getById(slot.clubId)?.copy(overallRating = avgOvr) ?: return@withContext "Club missing"
        teamDao.update(club)

        val nextSlot = slot.copy(
            slotName = "${slot.clubName} • S${slot.season + 1}",
            season = slot.season + 1,
            week = 1,
            divisionTier = newTier,
            budget = slot.budget + prizeMoney,
            trophiesWon = slot.trophiesWon + if (rank == 1) 1 else 0,
            updatedAt = System.currentTimeMillis(),
        )
        careerDao.updateSlot(nextSlot)
        setupDivisionSeason(nextSlot, club)
        refreshYouthProspects(nextSlot)
        careerDao.insertLedger(
            LedgerEntryEntity(slotId = slotId, season = nextSlot.season, week = 1, category = "Prize", description = "Season ${slot.season} finish (#$rank)", amount = prizeMoney),
        )
        when {
            promoted -> "PROMOTED to Division $newTier! Prize: $${prizeMoney / 1_000_000}M"
            relegated -> "Relegated to Division $newTier. Rebuild strong!"
            else -> "Season ${nextSlot.season} started! Finished #$rank."
        }
    }

    suspend fun searchTransferMarket(slotId: Int, minOvr: Int = 62, maxOvr: Int = 92): List<PlayerEntity> = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext emptyList()
        playerDao.searchTransferTargets(slot.clubId, minOvr, maxOvr, limit = 60)
    }

    suspend fun buyPlayer(slotId: Int, player: PlayerEntity): String = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext "Career slot not found"
        if (slot.budget < player.marketValue) return@withContext "Insufficient transfer budget"
        val transferred = player.copy(
            teamId = slot.clubId,
            isStarting = false,
            contractYears = 4,
            fitness = 100,
        )
        playerDao.update(transferred)
        careerDao.updateSlot(slot.copy(budget = slot.budget - player.marketValue, updatedAt = System.currentTimeMillis()))
        careerDao.insertLedger(
            LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Transfer", description = "Signed ${player.name}", amount = -player.marketValue),
        )
        "Signed ${player.name} (${player.overall} OVR)!"
    }

    suspend fun sellPlayer(slotId: Int, player: PlayerEntity): String = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext "Career slot not found"
        val squad = playerDao.getByTeam(slot.clubId)
        if (squad.size <= 11) return@withContext "Need at least 11 players in squad"
        playerDao.update(player.copy(teamId = "free_agents", isStarting = false))
        val fee = (player.marketValue * 0.85).toLong()
        careerDao.updateSlot(slot.copy(budget = slot.budget + fee, updatedAt = System.currentTimeMillis()))
        careerDao.insertLedger(
            LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Transfer", description = "Sold ${player.name}", amount = fee),
        )
        "Sold ${player.name} for $${fee / 1000}K"
    }

    suspend fun refreshYouthProspects(slot: SaveSlotEntity) = withContext(Dispatchers.IO) {
        careerDao.clearProspects(slot.slotId)
        val positions = listOf(Position.ST, Position.CAM, Position.LW, Position.CM, Position.CB, Position.GK)
        val list = positions.mapIndexed { idx, pos ->
            val p = PlayerGenerator.generatePlayer(
                id = "yp_${slot.slotId}_$idx",
                teamId = "youth",
                nationality = "Academy",
                position = pos,
                shirtNumber = 30 + idx,
                targetOvr = (56 + slot.trainingLevel * 2 + Random.nextInt(0, 6)).coerceAtMost(74),
                isStarting = false,
                forcedAge = Random.nextInt(16, 19),
            )
            YouthProspectEntity(
                slotId = slot.slotId,
                name = p.name,
                nationality = p.nationality,
                position = p.position,
                age = p.age,
                currentOverall = p.overall,
                potential = (p.overall + Random.nextInt(14, 24)).coerceAtMost(95),
                scoutCost = 350_000L + idx * 120_000L,
                speed = p.speed,
                passing = p.passing,
                shooting = p.shooting,
                tackling = p.tackling,
                goalkeeping = p.goalkeeping,
            )
        }
        careerDao.insertProspects(list)
    }

    suspend fun promoteYouthProspect(slotId: Int, prospect: YouthProspectEntity): String = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext "No active save"
        if (slot.budget < prospect.scoutCost) return@withContext "Not enough budget"
        val promoted = PlayerEntity(
            id = "${slot.clubId}_youth_${System.currentTimeMillis()}",
            teamId = slot.clubId,
            name = prospect.name,
            nationality = "Academy",
            position = prospect.position,
            shirtNumber = Random.nextInt(25, 49),
            age = prospect.age,
            preferredFoot = if (Random.nextBoolean()) "RIGHT" else "LEFT",
            weakFoot = Random.nextInt(3, 5),
            speed = prospect.speed,
            acceleration = prospect.speed,
            stamina = 70,
            control = prospect.currentOverall,
            strength = 60,
            tackling = prospect.tackling,
            passing = prospect.passing,
            shooting = prospect.shooting,
            goalkeeping = prospect.goalkeeping,
            overall = prospect.currentOverall,
            potential = prospect.potential,
            marketValue = 800_000L,
            weeklyWage = 3_500L,
            contractYears = 5,
            isStarting = false,
        )
        playerDao.insert(promoted)
        careerDao.deleteProspect(prospect.id)
        careerDao.updateSlot(slot.copy(budget = slot.budget - prospect.scoutCost, updatedAt = System.currentTimeMillis()))
        "Promoted ${prospect.name} (POT ${prospect.potential})!"
    }

    suspend fun upgradeFacility(slotId: Int, type: String): String = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext "No active save"
        val currentLevel = when (type) {
            "STADIUM" -> slot.stadiumLevel
            "TRAINING" -> slot.trainingLevel
            "MEDICAL" -> slot.medicalLevel
            "COMMERCIAL" -> slot.commercialLevel
            else -> return@withContext "Invalid facility"
        }
        if (currentLevel >= 5) return@withContext "Already at max level 5!"
        val cost = currentLevel * 2_200_000L
        if (slot.budget < cost) return@withContext "Need $${cost / 1_000_000}M to upgrade"
        val next = when (type) {
            "STADIUM" -> slot.copy(stadiumLevel = currentLevel + 1, budget = slot.budget - cost)
            "TRAINING" -> slot.copy(trainingLevel = currentLevel + 1, budget = slot.budget - cost)
            "MEDICAL" -> slot.copy(medicalLevel = currentLevel + 1, budget = slot.budget - cost)
            else -> slot.copy(commercialLevel = currentLevel + 1, budget = slot.budget - cost)
        }
        careerDao.updateSlot(next.copy(updatedAt = System.currentTimeMillis()))
        careerDao.insertLedger(
            LedgerEntryEntity(slotId = slotId, season = slot.season, week = slot.week, category = "Facility", description = "$type upgraded to Lv.${currentLevel + 1}", amount = -cost),
        )
        "$type upgraded to Level ${currentLevel + 1}!"
    }

    suspend fun updateClubBranding(
        slotId: Int,
        clubName: String,
        shortCode: String,
        primaryHex: String,
        secondaryHex: String,
        pattern: KitPattern,
        stadiumName: String,
        customCrestPath: String?,
        customKitPath: String?,
    ) = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext
        val team = teamDao.getById(slot.clubId) ?: return@withContext
        val cleanName = clubName.trim().ifBlank { team.name }
        val cleanCode = shortCode.trim().uppercase().take(3).ifBlank { team.shortCode }
        teamDao.update(
            team.copy(
                name = cleanName,
                shortCode = cleanCode,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                kitPattern = pattern.name,
                stadiumName = stadiumName.trim().ifBlank { team.stadiumName },
                customCrestPath = customCrestPath ?: team.customCrestPath,
                customKitPath = customKitPath ?: team.customKitPath,
            ),
        )
        careerDao.updateSlot(
            slot.copy(
                clubName = cleanName,
                clubShortCode = cleanCode,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                stadiumName = stadiumName.trim().ifBlank { slot.stadiumName },
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun acceptInternationalOffer(slotId: Int, nationId: String) = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext
        careerDao.updateSlot(slot.copy(internationalTeamId = nationId, internationalOfferTeamId = null, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteCareerSlot(slotId: Int) = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext
        careerDao.clearStandings(slotId)
        careerDao.clearFixtures(slotId)
        careerDao.clearCupFixtures(slotId)
        careerDao.clearProspects(slotId)
        careerDao.clearLedger(slotId)
        playerDao.deleteByTeam(slot.clubId)
        teamDao.deleteById(slot.clubId)
        careerDao.deleteSlot(slotId)
    }

    suspend fun togglePlayerStarter(player: PlayerEntity) = withContext(Dispatchers.IO) {
        playerDao.update(player.copy(isStarting = !player.isStarting))
    }

    suspend fun updateSlotFormation(slotId: Int, formation: String) = withContext(Dispatchers.IO) {
        val slot = careerDao.getSlot(slotId) ?: return@withContext
        careerDao.updateSlot(slot.copy(formation = formation))
        teamDao.getById(slot.clubId)?.let { teamDao.update(it.copy(formation = formation)) }
    }
}
