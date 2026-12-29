package com.example.data.seed

import com.example.data.db.PlayerEntity
import com.example.data.model.Position
import com.example.data.model.PreferredFoot
import kotlin.math.roundToInt
import kotlin.random.Random

object PlayerGenerator {

    private val firstNamesPool = listOf(
        "Lucas", "Mateo", "Daniel", "Leo", "Samuel", "Omar", "David", "Noah",
        "Gabriel", "Julian", "Victor", "Tariq", "Kofi", "Ibrahim", "Rafael", "Enzo",
        "Adrian", "Marco", "Stefan", "Luka", "Youssef", "Kareem", "Diego", "Hugo",
        "Liam", "Owen", "Mason", "Callum", "Theo", "Andre", "Chidi", "Emeka",
        "Sadiq", "Musa", "Kwame", "Kenji", "Haruto", "Min-Jun", "Wei", "Rami",
        "Tomas", "Piotr", "Emil", "Jonas", "Niko", "Santiago", "Joaquin", "Thiago",
    )

    private val lastNamesPool = listOf(
        "Silva", "Mensah", "Okafor", "Diallo", "Martinez", "Moreau", "Rossi", "Muller",
        "Kovacs", "Novak", "Santos", "Almeida", "Costa", "Pereira", "Vargas", "Rojas",
        "Bennani", "Hassan", "Farouk", "Adeyemi", "Bello", "Eze", "Nwosu", "Traore",
        "Kone", "Kamara", "Sato", "Tanaka", "Park", "Kim", "Zhang", "Al-Harbi",
        "Al-Qahtani", "Ferreira", "Fernandez", "Gomez", "Navarro", "Bianchi", "Conti", "Keller",
        "Weber", "Andersson", "Berg", "Lind", "Petrov", "Ivanov", "Clarke", "Wright",
        "Hughes", "Reid", "Campbell", "Olsen", "Bakker", "Visser", "Koster", "Yilmaz",
    )

    private val squadTemplate = listOf(
        Position.GK to 1,
        Position.RB to 2,
        Position.CB to 4,
        Position.CB to 5,
        Position.LB to 3,
        Position.CDM to 6,
        Position.CM to 8,
        Position.CAM to 10,
        Position.RW to 7,
        Position.LW to 11,
        Position.ST to 9,
        // Bench / Depth
        Position.GK to 13,
        Position.CB to 15,
        Position.LB to 17,
        Position.CM to 14,
        Position.RW to 19,
        Position.ST to 20,
        Position.ST to 23,
    )

    fun generateSquad(
        teamId: String,
        country: String,
        teamOverall: Int,
        count: Int = 18,
    ): List<PlayerEntity> {
        val rng = Random(teamId.hashCode() * 31L + 17L)
        val positions = squadTemplate.take(count.coerceAtLeast(11))
        return positions.mapIndexed { idx, (pos, shirt) ->
            val starterBonus = if (idx < 11) 2 else -5
            val targetOvr = (teamOverall + starterBonus + rng.nextInt(-4, 5)).coerceIn(48, 94)
            generatePlayer(
                id = "${teamId}_p_${idx + 1}",
                teamId = teamId,
                nationality = country,
                position = pos,
                shirtNumber = shirt,
                targetOvr = targetOvr,
                isStarting = idx < 11,
                rng = rng,
            )
        }
    }

    fun generatePlayer(
        id: String,
        teamId: String,
        nationality: String,
        position: Position,
        shirtNumber: Int,
        targetOvr: Int,
        isStarting: Boolean,
        rng: Random = Random(id.hashCode()),
        forcedAge: Int? = null,
        forcedName: String? = null,
    ): PlayerEntity {
        val first = firstNamesPool[rng.nextInt(firstNamesPool.size)]
        val last = lastNamesPool[rng.nextInt(lastNamesPool.size)]
        val age = forcedAge ?: rng.nextInt(18, 34)

        val prefFoot = when (rng.nextInt(100)) {
            in 0..22 -> PreferredFoot.LEFT
            in 23..29 -> PreferredFoot.BOTH
            else -> PreferredFoot.RIGHT
        }
        val weakFoot = if (prefFoot == PreferredFoot.BOTH) 5 else rng.nextInt(2, 5)

        fun stat(bias: Int): Int = (targetOvr + bias + rng.nextInt(-5, 6)).coerceIn(30, 99)

        val speed: Int
        val acceleration: Int
        val stamina: Int
        val control: Int
        val strength: Int
        val tackling: Int
        val passing: Int
        val shooting: Int
        val goalkeeping: Int

        when (position) {
            Position.GK -> {
                speed = stat(-24); acceleration = stat(-20); stamina = stat(-12)
                control = stat(-16); strength = stat(-2); tackling = stat(-32)
                passing = stat(-14); shooting = stat(-38); goalkeeping = stat(4)
            }
            Position.CB -> {
                speed = stat(-8); acceleration = stat(-9); stamina = stat(-1)
                control = stat(-8); strength = stat(7); tackling = stat(6)
                passing = stat(-6); shooting = stat(-24); goalkeeping = stat(-42)
            }
            Position.LB, Position.RB -> {
                speed = stat(5); acceleration = stat(5); stamina = stat(6)
                control = stat(-2); strength = stat(-4); tackling = stat(3)
                passing = stat(1); shooting = stat(-14); goalkeeping = stat(-44)
            }
            Position.CDM -> {
                speed = stat(-4); acceleration = stat(-4); stamina = stat(5)
                control = stat(0); strength = stat(4); tackling = stat(5)
                passing = stat(4); shooting = stat(-10); goalkeeping = stat(-44)
            }
            Position.CM, Position.CAM -> {
                speed = stat(-1); acceleration = stat(0); stamina = stat(3)
                control = stat(5); strength = stat(-5); tackling = stat(-6)
                passing = stat(6); shooting = stat(1); goalkeeping = stat(-45)
            }
            Position.LM, Position.RM, Position.LW, Position.RW -> {
                speed = stat(7); acceleration = stat(7); stamina = stat(1)
                control = stat(5); strength = stat(-10); tackling = stat(-18)
                passing = stat(2); shooting = stat(2); goalkeeping = stat(-46)
            }
            Position.ST -> {
                speed = stat(4); acceleration = stat(5); stamina = stat(-2)
                control = stat(3); strength = stat(3); tackling = stat(-26)
                passing = stat(-5); shooting = stat(8); goalkeeping = stat(-46)
            }
        }

        val growthHeadroom = when {
            age <= 20 -> rng.nextInt(8, 17)
            age <= 23 -> rng.nextInt(4, 11)
            age <= 26 -> rng.nextInt(1, 5)
            else -> 0
        }
        val potential = (targetOvr + growthHeadroom).coerceIn(targetOvr, 96)

        val valueBase = when {
            targetOvr >= 88 -> 65_000_000L
            targetOvr >= 84 -> 32_000_000L
            targetOvr >= 80 -> 14_000_000L
            targetOvr >= 75 -> 5_500_000L
            targetOvr >= 70 -> 1_900_000L
            targetOvr >= 65 -> 750_000L
            else -> 280_000L
        }
        val ageMultiplier = when {
            age <= 21 -> 1.35
            age <= 25 -> 1.2
            age <= 29 -> 1.0
            else -> 0.65
        }
        val marketValue = ((valueBase * ageMultiplier).roundToInt() / 10_000) * 10_000L
        val weeklyWage = (marketValue / 280L).coerceIn(1_500L, 280_000L)

        return PlayerEntity(
            id = id,
            teamId = teamId,
            name = forcedName ?: "$first $last",
            nationality = nationality,
            position = position.name,
            shirtNumber = shirtNumber,
            age = age,
            preferredFoot = prefFoot.name,
            weakFoot = weakFoot,
            speed = speed,
            acceleration = acceleration,
            stamina = stamina,
            control = control,
            strength = strength,
            tackling = tackling,
            passing = passing,
            shooting = shooting,
            goalkeeping = goalkeeping,
            overall = targetOvr,
            potential = potential,
            marketValue = marketValue.coerceAtLeast(100_000L),
            weeklyWage = weeklyWage,
            contractYears = rng.nextInt(1, 5),
            fitness = rng.nextInt(92, 101),
            morale = rng.nextInt(72, 95),
            isStarting = isStarting,
        )
    }

    fun computeOverallForAgeCurve(player: PlayerEntity): PlayerEntity {
        val rng = Random(player.id.hashCode() + player.age * 7)
        val delta = when {
            player.age <= 21 && player.overall < player.potential -> rng.nextInt(1, 4)
            player.age in 22..25 && player.overall < player.potential -> rng.nextInt(0, 3)
            player.age in 26..29 -> if (rng.nextInt(10) > 6) 1 else 0
            player.age in 30..32 -> -rng.nextInt(0, 2)
            else -> -rng.nextInt(1, 4)
        }
        val newOvr = (player.overall + delta).coerceIn(45, 96)
        val newAge = player.age + 1
        val newContract = (player.contractYears - 1).coerceAtLeast(0)
        return player.copy(
            age = newAge,
            overall = newOvr,
            speed = (player.speed + delta).coerceIn(30, 99),
            acceleration = (player.acceleration + delta).coerceIn(30, 99),
            stamina = (player.stamina + if (newAge > 30) delta else delta.coerceAtLeast(0)).coerceIn(30, 99),
            control = (player.control + delta).coerceIn(30, 99),
            passing = (player.passing + delta).coerceIn(30, 99),
            shooting = (player.shooting + delta).coerceIn(30, 99),
            tackling = (player.tackling + delta).coerceIn(30, 99),
            goalkeeping = if (player.position == Position.GK.name) (player.goalkeeping + delta).coerceIn(30, 99) else player.goalkeeping,
            contractYears = if (newContract == 0) 1 else newContract,
            fitness = 100,
            injuryWeeks = 0,
        )
    }
}
