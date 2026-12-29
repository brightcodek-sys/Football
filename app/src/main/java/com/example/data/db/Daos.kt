package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LeagueDao {
    @Query("SELECT * FROM leagues ORDER BY confederation, tier, name")
    fun observeAll(): Flow<List<LeagueEntity>>

    @Query("SELECT * FROM leagues ORDER BY confederation, tier, name")
    suspend fun getAll(): List<LeagueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(leagues: List<LeagueEntity>)

    @Query("SELECT COUNT(*) FROM leagues")
    suspend fun count(): Int
}

@Dao
interface TeamDao {
    @Query("SELECT * FROM teams WHERE kind = 'CLUB' ORDER BY leagueId, overallRating DESC, name")
    fun observeClubs(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM teams WHERE kind = 'NATIONAL' ORDER BY overallRating DESC, name")
    fun observeNationalTeams(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM teams WHERE leagueId = :leagueId ORDER BY overallRating DESC, name")
    suspend fun getTeamsByLeague(leagueId: String): List<TeamEntity>

    @Query("SELECT * FROM teams WHERE kind = 'NATIONAL' ORDER BY name")
    suspend fun getNationalTeams(): List<TeamEntity>

    @Query("SELECT * FROM teams WHERE id = :teamId LIMIT 1")
    suspend fun getById(teamId: String): TeamEntity?

    @Query("SELECT * FROM teams WHERE id = :teamId LIMIT 1")
    fun observeById(teamId: String): Flow<TeamEntity?>

    @Query("SELECT * FROM teams WHERE kind = 'CAREER_CUSTOM' ORDER BY name")
    fun observeCustomTeams(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM teams ORDER BY overallRating DESC LIMIT 500")
    suspend fun getAllForExport(): List<TeamEntity>

    @Query("SELECT COUNT(*) FROM teams WHERE kind = 'NATIONAL'")
    suspend fun countNationalTeams(): Int

    @Query("SELECT COUNT(*) FROM teams WHERE kind = 'CLUB'")
    suspend fun countClubs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(team: TeamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(teams: List<TeamEntity>)

    @Update
    suspend fun update(team: TeamEntity)

    @Query("DELETE FROM teams WHERE id = :teamId")
    suspend fun deleteById(teamId: String)
}

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players WHERE teamId = :teamId ORDER BY isStarting DESC, overall DESC, shirtNumber")
    fun observeByTeam(teamId: String): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE teamId = :teamId ORDER BY isStarting DESC, overall DESC, shirtNumber")
    suspend fun getByTeam(teamId: String): List<PlayerEntity>

    @Query("SELECT * FROM players WHERE teamId != :excludeTeamId AND overall BETWEEN :minOvr AND :maxOvr ORDER BY overall DESC LIMIT :limit")
    suspend fun searchTransferTargets(excludeTeamId: String, minOvr: Int, maxOvr: Int, limit: Int = 80): List<PlayerEntity>

    @Query("SELECT * FROM players WHERE id = :playerId LIMIT 1")
    suspend fun getById(playerId: String): PlayerEntity?

    @Query("SELECT COUNT(*) FROM players")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(player: PlayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(players: List<PlayerEntity>)

    @Update
    suspend fun update(player: PlayerEntity)

    @Update
    suspend fun updateAll(players: List<PlayerEntity>)

    @Query("DELETE FROM players WHERE teamId = :teamId")
    suspend fun deleteByTeam(teamId: String)

    @Query("DELETE FROM players WHERE id = :playerId")
    suspend fun deleteById(playerId: String)
}

@Dao
interface CareerDao {
    @Query("SELECT * FROM save_slots ORDER BY updatedAt DESC")
    fun observeSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    fun observeSlot(slotId: Int): Flow<SaveSlotEntity?>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlot(slotId: Int): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: SaveSlotEntity): Long

    @Update
    suspend fun updateSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteSlot(slotId: Int)

    @Query("SELECT * FROM standings WHERE slotId = :slotId ORDER BY points DESC, (goalsFor - goalsAgainst) DESC, goalsFor DESC, teamName")
    fun observeStandings(slotId: Int): Flow<List<StandingEntity>>

    @Query("SELECT * FROM standings WHERE slotId = :slotId ORDER BY points DESC, (goalsFor - goalsAgainst) DESC, goalsFor DESC")
    suspend fun getStandings(slotId: Int): List<StandingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStandings(items: List<StandingEntity>)

    @Update
    suspend fun updateStanding(item: StandingEntity)

    @Query("DELETE FROM standings WHERE slotId = :slotId")
    suspend fun clearStandings(slotId: Int)

    @Query("SELECT * FROM fixtures WHERE slotId = :slotId ORDER BY week, id")
    fun observeFixtures(slotId: Int): Flow<List<FixtureEntity>>

    @Query("SELECT * FROM fixtures WHERE slotId = :slotId AND week = :week")
    suspend fun getFixturesForWeek(slotId: Int, week: Int): List<FixtureEntity>

    @Query("SELECT * FROM fixtures WHERE id = :fixtureId LIMIT 1")
    suspend fun getFixtureById(fixtureId: Long): FixtureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFixtures(items: List<FixtureEntity>)

    @Update
    suspend fun updateFixture(item: FixtureEntity)

    @Query("DELETE FROM fixtures WHERE slotId = :slotId")
    suspend fun clearFixtures(slotId: Int)

    @Query("SELECT * FROM cup_fixtures WHERE slotId = :slotId ORDER BY competitionName, roundOrder, id")
    fun observeCupFixtures(slotId: Int): Flow<List<CupFixtureEntity>>

    @Query("SELECT * FROM cup_fixtures WHERE id = :id LIMIT 1")
    suspend fun getCupFixtureById(id: Long): CupFixtureEntity?

    @Query("SELECT * FROM cup_fixtures WHERE slotId = :slotId AND competitionName = :competition AND roundOrder = :roundOrder")
    suspend fun getCupRound(slotId: Int, competition: String, roundOrder: Int): List<CupFixtureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCupFixtures(items: List<CupFixtureEntity>)

    @Update
    suspend fun updateCupFixture(item: CupFixtureEntity)

    @Query("DELETE FROM cup_fixtures WHERE slotId = :slotId")
    suspend fun clearCupFixtures(slotId: Int)

    @Query("SELECT * FROM youth_prospects WHERE slotId = :slotId ORDER BY potential DESC")
    fun observeProspects(slotId: Int): Flow<List<YouthProspectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProspects(items: List<YouthProspectEntity>)

    @Query("DELETE FROM youth_prospects WHERE id = :id")
    suspend fun deleteProspect(id: Long)

    @Query("DELETE FROM youth_prospects WHERE slotId = :slotId")
    suspend fun clearProspects(slotId: Int)

    @Query("SELECT * FROM ledger_entries WHERE slotId = :slotId ORDER BY timestamp DESC LIMIT 40")
    fun observeLedger(slotId: Int): Flow<List<LedgerEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedger(entry: LedgerEntryEntity)

    @Query("DELETE FROM ledger_entries WHERE slotId = :slotId")
    suspend fun clearLedger(slotId: Int)
}
