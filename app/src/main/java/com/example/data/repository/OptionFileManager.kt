package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.db.PlayerEntity
import com.example.data.db.TeamDao
import com.example.data.db.PlayerDao
import com.example.data.db.TeamEntity
import com.example.data.model.Position
import com.example.data.model.PreferredFoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class OptionFileResult(
    val success: Boolean,
    val teamsAffected: Int = 0,
    val playersAffected: Int = 0,
    val message: String,
)

/**
 * Editable local JSON / CSV Option File manager.
 * Allows users to export/import custom club names, kit colors, crests, and rosters offline
 * using Android's zero-permission Storage Access Framework (OpenDocument / CreateDocument).
 */
class OptionFileManager(
    private val context: Context,
    private val teamDao: TeamDao,
    private val playerDao: PlayerDao,
) {

    suspend fun exportJsonToUri(uri: Uri): OptionFileResult = withContext(Dispatchers.IO) {
        runCatching {
            val teams = teamDao.getAllForExport().take(60)
            val root = JSONObject()
            root.put("format", "apex_pitch_option_file_v1")
            root.put("exportedAt", System.currentTimeMillis())

            val teamsArray = JSONArray()
            var playerCount = 0
            for (t in teams) {
                val obj = JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("shortCode", t.shortCode)
                    put("kind", t.kind)
                    put("leagueId", t.leagueId ?: "")
                    put("confederation", t.confederation)
                    put("country", t.country)
                    put("overallRating", t.overallRating)
                    put("primaryHex", t.primaryHex)
                    put("secondaryHex", t.secondaryHex)
                    put("accentHex", t.accentHex)
                    put("kitPattern", t.kitPattern)
                    put("stadiumName", t.stadiumName)
                }
                val players = playerDao.getByTeam(t.id)
                val pArr = JSONArray()
                for (p in players) {
                    pArr.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("position", p.position)
                            put("shirtNumber", p.shirtNumber)
                            put("age", p.age)
                            put("nationality", p.nationality)
                            put("preferredFoot", p.preferredFoot)
                            put("weakFoot", p.weakFoot)
                            put("speed", p.speed)
                            put("acceleration", p.acceleration)
                            put("stamina", p.stamina)
                            put("control", p.control)
                            put("strength", p.strength)
                            put("tackling", p.tackling)
                            put("passing", p.passing)
                            put("shooting", p.shooting)
                            put("goalkeeping", p.goalkeeping)
                            put("overall", p.overall)
                        },
                    )
                    playerCount++
                }
                obj.put("players", pArr)
                teamsArray.put(obj)
            }
            root.put("teams", teamsArray)

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream")

            OptionFileResult(
                success = true,
                teamsAffected = teams.size,
                playersAffected = playerCount,
                message = "Exported ${teams.size} teams & $playerCount players to JSON Option File.",
            )
        }.getOrElse { e ->
            OptionFileResult(false, message = "Export failed: ${e.message ?: "unknown error"}")
        }
    }

    suspend fun importFromUri(uri: Uri): OptionFileResult = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            }?.trim() ?: error("Empty or unreadable file")

            if (raw.startsWith("{")) {
                importJson(raw)
            } else {
                importCsv(raw)
            }
        }.getOrElse { e ->
            OptionFileResult(false, message = "Import failed: ${e.message ?: "invalid Option File"}")
        }
    }

    private suspend fun importJson(raw: String): OptionFileResult {
        val root = JSONObject(raw)
        val teamsArr = root.optJSONArray("teams") ?: error("Missing 'teams' array in JSON")
        var teamUpdates = 0
        var playerUpdates = 0

        for (i in 0 until teamsArr.length()) {
            val o = teamsArr.getJSONObject(i)
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
            val existing = teamDao.getById(id)
            val safeName = o.optString("name", existing?.name ?: "Custom Club").take(40)
            val safeCode = o.optString("shortCode", existing?.shortCode ?: "CST").uppercase().take(3)
            val ovr = o.optInt("overallRating", existing?.overallRating ?: 75).coerceIn(45, 96)

            val updatedTeam = (existing ?: TeamEntity(
                id = id,
                name = safeName,
                shortCode = safeCode,
                kind = o.optString("kind", "CLUB").takeIf { it in setOf("CLUB", "NATIONAL", "CAREER_CUSTOM") } ?: "CLUB",
                leagueId = o.optString("leagueId").takeIf { it.isNotBlank() },
                confederation = o.optString("confederation", "UEFA"),
                country = o.optString("country", "Custom"),
                attackRating = ovr,
                midfieldRating = ovr,
                defenseRating = ovr,
                overallRating = ovr,
                primaryHex = safeHex(o.optString("primaryHex"), "#10B981"),
                secondaryHex = safeHex(o.optString("secondaryHex"), "#FFFFFF"),
                accentHex = safeHex(o.optString("accentHex"), "#F5B700"),
                kitPattern = o.optString("kitPattern", "SOLID"),
                awayPrimaryHex = "#F8FAFC",
                awaySecondaryHex = safeHex(o.optString("primaryHex"), "#10B981"),
                stadiumName = o.optString("stadiumName", "Custom Arena").take(48),
                budget = 10_000_000L,
            )).copy(
                name = safeName,
                shortCode = safeCode,
                overallRating = ovr,
                primaryHex = safeHex(o.optString("primaryHex", existing?.primaryHex), "#10B981"),
                secondaryHex = safeHex(o.optString("secondaryHex", existing?.secondaryHex), "#FFFFFF"),
                accentHex = safeHex(o.optString("accentHex", existing?.accentHex), "#F5B700"),
                kitPattern = o.optString("kitPattern", existing?.kitPattern ?: "SOLID"),
                stadiumName = o.optString("stadiumName", existing?.stadiumName ?: "Custom Arena").take(48),
            )
            teamDao.insert(updatedTeam)
            teamUpdates++

            val pArr = o.optJSONArray("players")
            if (pArr != null) {
                val playersToSave = mutableListOf<PlayerEntity>()
                for (j in 0 until pArr.length()) {
                    val po = pArr.getJSONObject(j)
                    val pid = po.optString("id").takeIf { it.isNotBlank() } ?: "${id}_imp_$j"
                    val posStr = po.optString("position", "CM").let { candidate ->
                        runCatching { Position.valueOf(candidate).name }.getOrDefault("CM")
                    }
                    val pOvr = po.optInt("overall", ovr).coerceIn(40, 99)
                    val existingP = playerDao.getById(pid)
                    playersToSave.add(
                        (existingP ?: PlayerEntity(
                            id = pid,
                            teamId = id,
                            name = po.optString("name", "Player $j").take(36),
                            nationality = po.optString("nationality", updatedTeam.country).take(32),
                            position = posStr,
                            shirtNumber = po.optInt("shirtNumber", j + 1).coerceIn(1, 99),
                            age = po.optInt("age", 24).coerceIn(16, 44),
                            preferredFoot = po.optString("preferredFoot", PreferredFoot.RIGHT.name),
                            weakFoot = po.optInt("weakFoot", 3).coerceIn(1, 5),
                            speed = po.optInt("speed", pOvr).coerceIn(30, 99),
                            acceleration = po.optInt("acceleration", pOvr).coerceIn(30, 99),
                            stamina = po.optInt("stamina", pOvr).coerceIn(30, 99),
                            control = po.optInt("control", pOvr).coerceIn(30, 99),
                            strength = po.optInt("strength", pOvr).coerceIn(30, 99),
                            tackling = po.optInt("tackling", pOvr).coerceIn(30, 99),
                            passing = po.optInt("passing", pOvr).coerceIn(30, 99),
                            shooting = po.optInt("shooting", pOvr).coerceIn(30, 99),
                            goalkeeping = po.optInt("goalkeeping", if (posStr == "GK") pOvr else 35).coerceIn(30, 99),
                            overall = pOvr,
                            potential = (pOvr + 4).coerceAtMost(99),
                            marketValue = 2_000_000L,
                            weeklyWage = 12_000L,
                            contractYears = 3,
                            isStarting = j < 11,
                        )).copy(
                            name = po.optString("name", existingP?.name ?: "Player $j").take(36),
                            position = posStr,
                            overall = pOvr,
                            speed = po.optInt("speed", existingP?.speed ?: pOvr).coerceIn(30, 99),
                            shooting = po.optInt("shooting", existingP?.shooting ?: pOvr).coerceIn(30, 99),
                            passing = po.optInt("passing", existingP?.passing ?: pOvr).coerceIn(30, 99),
                            tackling = po.optInt("tackling", existingP?.tackling ?: pOvr).coerceIn(30, 99),
                            goalkeeping = po.optInt("goalkeeping", existingP?.goalkeeping ?: 35).coerceIn(30, 99),
                        ),
                    )
                    playerUpdates++
                }
                if (playersToSave.isNotEmpty()) playerDao.insertAll(playersToSave)
            }
        }
        return OptionFileResult(
            success = true,
            teamsAffected = teamUpdates,
            playersAffected = playerUpdates,
            message = "Imported $teamUpdates teams & $playerUpdates players from JSON Option File.",
        )
    }

    /**
     * CSV Format:
     * team_id,player_name,position,overall,age,speed,passing,shooting,tackling,goalkeeping
     */
    private suspend fun importCsv(raw: String): OptionFileResult {
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 2) error("CSV must include header and at least one player row")
        val updated = mutableListOf<PlayerEntity>()
        val teamsSeen = mutableSetOf<String>()
        for ((idx, line) in lines.drop(1).withIndex()) {
            val cols = line.split(",").map { it.trim() }
            if (cols.size < 4) continue
            val teamId = cols[0]
            if (teamDao.getById(teamId) == null) continue
            val name = cols[1].take(36)
            val pos = runCatching { Position.valueOf(cols[2].uppercase()).name }.getOrDefault("CM")
            val ovr = cols[3].toIntOrNull()?.coerceIn(40, 99) ?: 70
            val age = cols.getOrNull(4)?.toIntOrNull()?.coerceIn(16, 44) ?: 23
            val spd = cols.getOrNull(5)?.toIntOrNull()?.coerceIn(30, 99) ?: ovr
            val pas = cols.getOrNull(6)?.toIntOrNull()?.coerceIn(30, 99) ?: ovr
            val sho = cols.getOrNull(7)?.toIntOrNull()?.coerceIn(30, 99) ?: ovr
            val tac = cols.getOrNull(8)?.toIntOrNull()?.coerceIn(30, 99) ?: ovr
            val gk = cols.getOrNull(9)?.toIntOrNull()?.coerceIn(30, 99) ?: if (pos == "GK") ovr else 35
            updated.add(
                PlayerEntity(
                    id = "${teamId}_csv_$idx",
                    teamId = teamId,
                    name = name,
                    nationality = "Custom",
                    position = pos,
                    shirtNumber = (idx % 23) + 1,
                    age = age,
                    preferredFoot = PreferredFoot.RIGHT.name,
                    weakFoot = 3,
                    speed = spd,
                    acceleration = spd,
                    stamina = ovr,
                    control = ovr,
                    strength = ovr,
                    tackling = tac,
                    passing = pas,
                    shooting = sho,
                    goalkeeping = gk,
                    overall = ovr,
                    potential = (ovr + 5).coerceAtMost(99),
                    marketValue = 1_500_000L,
                    weeklyWage = 9_000L,
                    contractYears = 3,
                ),
            )
            teamsSeen.add(teamId)
        }
        if (updated.isNotEmpty()) playerDao.insertAll(updated)
        return OptionFileResult(
            success = true,
            teamsAffected = teamsSeen.size,
            playersAffected = updated.size,
            message = "Imported ${updated.size} players across ${teamsSeen.size} teams from CSV.",
        )
    }

    private fun safeHex(candidate: String?, fallback: String): String {
        val c = candidate?.trim().orEmpty()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(c)) c.uppercase() else fallback
    }
}
