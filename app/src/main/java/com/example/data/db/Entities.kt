package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "leagues")
data class LeagueEntity(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val confederation: String,
    val tier: Int, // 1 = Top flight, 2 = Second tier, 3 = Lower tier
    val promotionSpots: Int,
    val relegationSpots: Int,
    val accentHex: String,
    val prizePool: Long,
)

@Entity(
    tableName = "teams",
    indices = [Index("leagueId"), Index("kind"), Index("confederation")],
)
data class TeamEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortCode: String,
    val kind: String, // CLUB, NATIONAL, CAREER_CUSTOM
    val leagueId: String?, // Null for national teams
    val confederation: String,
    val country: String,
    val attackRating: Int,
    val midfieldRating: Int,
    val defenseRating: Int,
    val overallRating: Int,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val kitPattern: String,
    val awayPrimaryHex: String,
    val awaySecondaryHex: String,
    val stadiumName: String,
    val budget: Long,
    val customCrestPath: String? = null,
    val customKitPath: String? = null,
    val formation: String = "F_4_3_3",
    val isUserControlled: Boolean = false,
)

@Entity(
    tableName = "players",
    indices = [Index("teamId"), Index("position"), Index("overall")],
)
data class PlayerEntity(
    @PrimaryKey val id: String,
    val teamId: String,
    val name: String,
    val nationality: String,
    val position: String, // Position enum name
    val shirtNumber: Int,
    val age: Int,
    val preferredFoot: String, // RIGHT, LEFT, BOTH
    val weakFoot: Int, // 1..5
    val speed: Int,
    val acceleration: Int,
    val stamina: Int,
    val control: Int,
    val strength: Int,
    val tackling: Int,
    val passing: Int,
    val shooting: Int,
    val goalkeeping: Int,
    val overall: Int,
    val potential: Int,
    val marketValue: Long,
    val weeklyWage: Long,
    val contractYears: Int,
    val fitness: Int = 100, // 0..100 match stamina readiness
    val injuryWeeks: Int = 0,
    val morale: Int = 80,
    val goals: Int = 0,
    val assists: Int = 0,
    val isStarting: Boolean = false,
    val isListedForTransfer: Boolean = false,
)

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey(autoGenerate = true) val slotId: Int = 0,
    val slotName: String,
    val clubId: String,
    val clubName: String,
    val clubShortCode: String,
    val primaryHex: String,
    val secondaryHex: String,
    val season: Int,
    val week: Int,
    val divisionTier: Int, // 3 -> 2 -> 1 -> 0 (Champions/Elite)
    val budget: Long,
    val stadiumName: String,
    val stadiumLevel: Int, // 1..5
    val trainingLevel: Int, // 1..5
    val medicalLevel: Int, // 1..5
    val commercialLevel: Int, // 1..5
    val internationalTeamId: String? = null,
    val internationalOfferTeamId: String? = null,
    val trophiesWon: Int = 0,
    val formation: String = "F_4_3_3",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "standings",
    indices = [Index("slotId"), Index("teamId")],
)
data class StandingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val teamId: String,
    val teamName: String,
    val shortCode: String,
    val primaryHex: String,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
)

@Entity(
    tableName = "fixtures",
    indices = [Index("slotId"), Index("week")],
)
data class FixtureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val week: Int,
    val homeTeamId: String,
    val awayTeamId: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    val played: Boolean = false,
)

@Entity(
    tableName = "cup_fixtures",
    indices = [Index("slotId"), Index("roundName")],
)
data class CupFixtureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val competitionName: String, // Domestic Cup, Continental Cup, World Cup
    val roundName: String, // R16, QF, SF, FINAL
    val roundOrder: Int,
    val homeTeamId: String,
    val awayTeamId: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    val winnerTeamId: String? = null,
    val played: Boolean = false,
)

@Entity(
    tableName = "youth_prospects",
    indices = [Index("slotId")],
)
data class YouthProspectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val name: String,
    val nationality: String,
    val position: String,
    val age: Int,
    val currentOverall: Int,
    val potential: Int,
    val scoutCost: Long,
    val speed: Int,
    val passing: Int,
    val shooting: Int,
    val tackling: Int,
    val goalkeeping: Int,
)

@Entity(
    tableName = "ledger_entries",
    indices = [Index("slotId")],
)
data class LedgerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val season: Int,
    val week: Int,
    val category: String, // Matchday, Sponsor, Wages, Transfer, Facility, Prize
    val description: String,
    val amount: Long, // positive income, negative expense
    val timestamp: Long = System.currentTimeMillis(),
)
