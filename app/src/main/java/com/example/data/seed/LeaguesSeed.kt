package com.example.data.seed

import com.example.data.db.LeagueEntity
import com.example.data.db.TeamEntity
import com.example.data.model.Confederation
import com.example.data.model.KitPattern

/**
 * 16 global leagues spanning Europe, South America, North America, Africa (incl. NPFL & CAF giants),
 * and Asia/Middle East (incl. Saudi Pro League). All clubs use clean, editable fictionalized city
 * identities so licensing stays safe out-of-the-box and users can customize via JSON/CSV Option Files.
 */
object LeaguesSeed {

    private data class ClubRow(
        val id: String,
        val name: String,
        val code: String,
        val ovr: Int,
        val primary: String,
        val secondary: String,
        val pattern: KitPattern = KitPattern.SOLID,
        val stadium: String,
    )

    val leagues: List<LeagueEntity> = listOf(
        LeagueEntity("eng_1", "Premier League", "England", Confederation.UEFA.name, 1, 0, 3, "#38BDF8", 120_000_000L),
        LeagueEntity("eng_2", "EFL Championship", "England", Confederation.UEFA.name, 2, 3, 3, "#60A5FA", 28_000_000L),
        LeagueEntity("esp_1", "La Liga", "Spain", Confederation.UEFA.name, 1, 0, 3, "#F97316", 98_000_000L),
        LeagueEntity("esp_2", "La Liga 2", "Spain", Confederation.UEFA.name, 2, 3, 3, "#FB923C", 18_000_000L),
        LeagueEntity("ita_1", "Serie A", "Italy", Confederation.UEFA.name, 1, 0, 3, "#3B82F6", 86_000_000L),
        LeagueEntity("ger_1", "Bundesliga", "Germany", Confederation.UEFA.name, 1, 0, 2, "#EF4444", 82_000_000L),
        LeagueEntity("fra_1", "Ligue 1", "France", Confederation.UEFA.name, 1, 0, 2, "#22D3EE", 72_000_000L),
        LeagueEntity("por_1", "Liga Portugal", "Portugal", Confederation.UEFA.name, 1, 0, 2, "#10B981", 40_000_000L),
        LeagueEntity("ned_1", "Eredivisie", "Netherlands", Confederation.UEFA.name, 1, 0, 2, "#FB923C", 36_000_000L),
        LeagueEntity("bra_1", "Brasileirao", "Brazil", Confederation.CONMEBOL.name, 1, 0, 4, "#FACC15", 45_000_000L),
        LeagueEntity("arg_1", "Argentine Primera", "Argentina", Confederation.CONMEBOL.name, 1, 0, 2, "#38BDF8", 30_000_000L),
        LeagueEntity("usa_1", "MLS", "United States", Confederation.CONCACAF.name, 1, 0, 0, "#A78BFA", 32_000_000L),
        LeagueEntity("ksa_1", "Saudi Pro League", "Saudi Arabia", Confederation.AFC.name, 1, 0, 3, "#22C55E", 65_000_000L),
        LeagueEntity("nga_1", "NPFL Nigeria", "Nigeria", Confederation.CAF.name, 1, 0, 4, "#16A34A", 14_000_000L),
        LeagueEntity("caf_1", "CAF Super Giants", "Africa", Confederation.CAF.name, 1, 0, 0, "#F5B700", 22_000_000L),
        LeagueEntity("afc_1", "Asian Champions", "Asia", Confederation.AFC.name, 1, 0, 0, "#0EA5E9", 26_000_000L),
    )

    private val leagueClubs: Map<String, List<ClubRow>> = mapOf(
        "eng_1" to listOf(
            ClubRow("mci", "Manchester Sky", "MSK", 88, "#38BDF8", "#FFFFFF", KitPattern.SOLID, "Eastlands Dome"),
            ClubRow("ars", "North London FC", "NLD", 86, "#DC2626", "#FFFFFF", KitPattern.HALF_HALF, "Highbury Sovereign"),
            ClubRow("liv", "Merseyside Reds", "MRD", 86, "#B91C1C", "#FACC15", KitPattern.SOLID, "Kopfield Park"),
            ClubRow("che", "West London Blues", "WLB", 83, "#1D4ED8", "#FFFFFF", KitPattern.SOLID, "Bridgeway Arena"),
            ClubRow("mun", "Manchester Athletic", "MNA", 82, "#DC2626", "#111827", KitPattern.SOLID, "Trafford Bowl"),
            ClubRow("tot", "Tottenham Hotspur XI", "THX", 82, "#F8FAFC", "#1E3A8A", KitPattern.SOLID, "Whitehart Stadium"),
            ClubRow("new", "Tyne Magpies", "TYN", 81, "#111827", "#FFFFFF", KitPattern.STRIPES, "St. James Crown"),
            ClubRow("avl", "Birmingham Lions", "BML", 81, "#7F1D1D", "#38BDF8", KitPattern.SOLID, "Villa Grounds"),
        ),
        "eng_2" to listOf(
            ClubRow("lee", "Yorkshire Whites", "YKW", 76, "#F8FAFC", "#FACC15", KitPattern.SOLID, "Elland Terrace"),
            ClubRow("lei", "Midlands Foxes", "MFX", 76, "#1D4ED8", "#FACC15", KitPattern.SOLID, "King Powerhouse"),
            ClubRow("sou", "South Coast Saints", "SCS", 74, "#DC2626", "#FFFFFF", KitPattern.STRIPES, "St. Mary Harbour"),
            ClubRow("nor", "East Anglia Canaries", "EAC", 73, "#FACC15", "#15803D", KitPattern.SOLID, "Carrow Pitch"),
            ClubRow("sun", "Wearside Black Cats", "WBC", 73, "#DC2626", "#FFFFFF", KitPattern.STRIPES, "Light Arena"),
            ClubRow("wba", "West Bromwich Albion XI", "WBA", 72, "#1E3A8A", "#FFFFFF", KitPattern.STRIPES, "Hawthorns Park"),
        ),
        "esp_1" to listOf(
            ClubRow("rma", "Madrid Royal", "MDR", 89, "#F8FAFC", "#F5B700", KitPattern.SOLID, "Chamartin Coliseum"),
            ClubRow("fcb", "Catalonia Blaugrana", "CTB", 87, "#1D4ED8", "#B91C1C", KitPattern.STRIPES, "Les Corts Bowl"),
            ClubRow("atm", "Madrid Rojiblancos", "MRJ", 84, "#DC2626", "#FFFFFF", KitPattern.STRIPES, "Metropolitano Park"),
            ClubRow("ath", "Bilbao Lions", "BLB", 80, "#DC2626", "#FFFFFF", KitPattern.STRIPES, "San Mames Dome"),
            ClubRow("rso", "San Sebastian Blue", "SSB", 80, "#2563EB", "#FFFFFF", KitPattern.STRIPES, "Anoeta Bay"),
            ClubRow("sev", "Seville Nervion", "SNV", 78, "#FFFFFF", "#DC2626", KitPattern.SASH, "Sanchez Arena"),
        ),
        "esp_2" to listOf(
            ClubRow("zar", "Aragon Blanquillos", "ARB", 72, "#FFFFFF", "#1D4ED8", KitPattern.SOLID, "Romareda Field"),
            ClubRow("elv", "Valencia Coast", "VLC", 72, "#1E3A8A", "#DC2626", KitPattern.STRIPES, "Ciutat Park"),
            ClubRow("dep", "Galicia Blue", "GLB", 71, "#1D4ED8", "#FFFFFF", KitPattern.STRIPES, "Riazor Coast"),
            ClubRow("mal", "Malaga Anchors", "MLA", 71, "#38BDF8", "#FFFFFF", KitPattern.STRIPES, "Rosaleda Ground"),
        ),
        "ita_1" to listOf(
            ClubRow("int", "Milano Nerazzurri", "MNZ", 86, "#1D4ED8", "#111827", KitPattern.STRIPES, "Meazza North"),
            ClubRow("acm", "Milano Rossoneri", "MRN", 84, "#DC2626", "#111827", KitPattern.STRIPES, "San Siro South"),
            ClubRow("juv", "Turin Bianconeri", "TBN", 84, "#F8FAFC", "#111827", KitPattern.STRIPES, "Piedmont Arena"),
            ClubRow("nap", "Napoli Azzurri", "NAP", 83, "#0EA5E9", "#FFFFFF", KitPattern.SOLID, "Vesuvio Bowl"),
            ClubRow("rom", "Roma Lupetti", "RML", 81, "#7F1D1D", "#F5B700", KitPattern.SOLID, "Tiber Olimpico"),
            ClubRow("ata", "Bergamo Goddess", "BRG", 82, "#1E3A8A", "#111827", KitPattern.STRIPES, "Alpine Gewiss"),
        ),
        "ger_1" to listOf(
            ClubRow("bay", "Munich Bavaria", "MBV", 87, "#DC2626", "#FFFFFF", KitPattern.SOLID, "Isar Allianz"),
            ClubRow("lev", "Rhineland Werkself", "RHW", 85, "#DC2626", "#111827", KitPattern.CHEVRON, "Bay Stadium"),
            ClubRow("bvb", "Dortmund Signal", "DTS", 84, "#FACC15", "#111827", KitPattern.SOLID, "Westfalen Wall"),
            ClubRow("rbl", "Leipzig Bulls", "LPB", 82, "#F8FAFC", "#DC2626", KitPattern.SASH, "Saxony Arena"),
            ClubRow("stu", "Stuttgart Red Band", "SRB", 80, "#FFFFFF", "#DC2626", KitPattern.HOOPS, "Neckar Park"),
        ),
        "fra_1" to listOf(
            ClubRow("psg", "Paris Etoile", "PET", 86, "#1E3A8A", "#DC2626", KitPattern.STRIPES, "Parc des Princes XI"),
            ClubRow("mon", "Monaco Principality", "MCP", 81, "#DC2626", "#FFFFFF", KitPattern.SASH, "Louis Harbour"),
            ClubRow("om", "Marseille Phoceen", "MRP", 80, "#FFFFFF", "#38BDF8", KitPattern.SOLID, "Velodrome Med"),
            ClubRow("lil", "Lille Dogues", "LIL", 79, "#DC2626", "#1E3A8A", KitPattern.SOLID, "Mauroy Dome"),
            ClubRow("ol", "Lyon Rhone", "LYR", 78, "#FFFFFF", "#1D4ED8", KitPattern.CHEVRON, "Groupama Lights"),
        ),
        "por_1" to listOf(
            ClubRow("scp", "Lisbon Verde", "LBV", 82, "#15803D", "#FFFFFF", KitPattern.HOOPS, "Alvalade Park"),
            ClubRow("slb", "Lisbon Eagles", "LBE", 82, "#DC2626", "#FFFFFF", KitPattern.SOLID, "Luz Sovereign"),
            ClubRow("fcp", "Porto Dragons", "PTD", 81, "#1D4ED8", "#FFFFFF", KitPattern.STRIPES, "Dragao Bowl"),
            ClubRow("brg", "Braga Warriors", "BWR", 77, "#DC2626", "#FFFFFF", KitPattern.SOLID, "Quarry Arena"),
        ),
        "ned_1" to listOf(
            ClubRow("psv", "Eindhoven Lampen", "EHL", 81, "#DC2626", "#FFFFFF", KitPattern.STRIPES, "Philips Field"),
            ClubRow("ajx", "Amsterdam Lancers", "AML", 80, "#FFFFFF", "#DC2626", KitPattern.HALF_HALF, "Cruijff Plaza"),
            ClubRow("fey", "Rotterdam Maas", "RTM", 80, "#DC2626", "#FFFFFF", KitPattern.HALF_HALF, "De Kuip Bay"),
            ClubRow("az", "Alkmaar Cheese", "AKZ", 76, "#DC2626", "#FFFFFF", KitPattern.SOLID, "AFAS Ground"),
        ),
        "bra_1" to listOf(
            ClubRow("fla", "Rio Rubro-Negro", "RRN", 82, "#DC2626", "#111827", KitPattern.HOOPS, "Maracana South"),
            ClubRow("pal", "Sao Paulo Verdao", "SPV", 81, "#15803D", "#FFFFFF", KitPattern.SOLID, "Allianz Paulista"),
            ClubRow("bot", "Rio Fogao", "RFG", 79, "#111827", "#FFFFFF", KitPattern.STRIPES, "Nilton Santos Park"),
            ClubRow("spfc", "Sao Paulo Tricolor", "SPT", 78, "#FFFFFF", "#DC2626", KitPattern.HOOPS, "Morumbi Bowl"),
            ClubRow("gre", "Porto Alegre Immortal", "PAI", 77, "#0EA5E9", "#111827", KitPattern.STRIPES, "Gremio Arena"),
        ),
        "arg_1" to listOf(
            ClubRow("riv", "Buenos Aires Millo", "BAM", 80, "#FFFFFF", "#DC2626", KitPattern.SASH, "Monumental Park"),
            ClubRow("boc", "La Boca Xeneize", "LBX", 79, "#1E3A8A", "#FACC15", KitPattern.HOOPS, "Bombonera Stadium"),
            ClubRow("rac", "Avellaneda Academia", "AVA", 77, "#38BDF8", "#FFFFFF", KitPattern.STRIPES, "Cilindro Ground"),
            ClubRow("slp", "Boedo Cyclones", "BDC", 75, "#1E3A8A", "#DC2626", KitPattern.STRIPES, "Nuevo Gasometro"),
        ),
        "usa_1" to listOf(
            ClubRow("mia", "Miami Vice City", "MVC", 80, "#EC4899", "#111827", KitPattern.SOLID, "Biscayne Chase"),
            ClubRow("lafc", "LA Gold Wings", "LGW", 78, "#111827", "#F5B700", KitPattern.SOLID, "Exposition Park"),
            ClubRow("lag", "Carson Galaxy XI", "CGX", 77, "#FFFFFF", "#1E3A8A", KitPattern.SASH, "Dignity Bowl"),
            ClubRow("clb", "Columbus Steel Crew", "CSC", 77, "#FACC15", "#111827", KitPattern.SOLID, "Lower Field"),
            ClubRow("nyc", "Manhattan Pigeons", "MHP", 76, "#38BDF8", "#1E3A8A", KitPattern.SOLID, "Bronx Diamond"),
        ),
        "ksa_1" to listOf(
            ClubRow("hil", "Riyadh Crescent", "RCR", 83, "#1D4ED8", "#FFFFFF", KitPattern.SOLID, "Kingdom Arena"),
            ClubRow("nas", "Riyadh Victory", "RVT", 82, "#FACC15", "#1D4ED8", KitPattern.SOLID, "Al-Awwal Dome"),
            ClubRow("itt", "Jeddah Tigers", "JTG", 80, "#FACC15", "#111827", KitPattern.STRIPES, "King Abdullah Bowl"),
            ClubRow("ahli", "Jeddah Royal Green", "JRG", 79, "#15803D", "#FFFFFF", KitPattern.SOLID, "Jewel Stadium"),
        ),
        "nga_1" to listOf(
            ClubRow("eny", "Enyimba Aba", "ENY", 73, "#1D4ED8", "#FFFFFF", KitPattern.SOLID, "Aba International"),
            ClubRow("ran", "Rangers Enugu", "REN", 72, "#DC2626", "#FFFFFF", KitPattern.SOLID, "Cathedral Enugu"),
            ClubRow("kan", "Kano Pillars", "KPL", 71, "#FACC15", "#15803D", KitPattern.SOLID, "Sani Abacha Park"),
            ClubRow("riv_u", "Rivers United", "RVU", 71, "#1D4ED8", "#38BDF8", KitPattern.SOLID, "Adokiye Bowl"),
            ClubRow("sho", "Shooting Stars Ibadan", "3SC", 70, "#1D4ED8", "#FFFFFF", KitPattern.HOOPS, "Lekan Salami"),
            ClubRow("rem", "Remo Stars", "REM", 71, "#1E3A8A", "#FACC15", KitPattern.STRIPES, "Ikenne Stadium"),
        ),
        "caf_1" to listOf(
            ClubRow("alah", "Cairo Red Devils", "CRD", 79, "#DC2626", "#FFFFFF", KitPattern.SOLID, "Cairo International"),
            ClubRow("msu", "Pretoria Brazilians", "PRB", 78, "#FACC15", "#15803D", KitPattern.SOLID, "Loftus Field"),
            ClubRow("wyd", "Casablanca Red", "CBR", 76, "#DC2626", "#FFFFFF", KitPattern.SOLID, "Mohamed V Bowl"),
            ClubRow("est", "Tunis Blood & Gold", "TBG", 76, "#FACC15", "#DC2626", KitPattern.STRIPES, "Rades Arena"),
            ClubRow("zam", "Giza White Knights", "GWK", 75, "#FFFFFF", "#DC2626", KitPattern.HOOPS, "Zamalek Park"),
            ClubRow("tpm", "Lubumbashi Ravens", "LBR", 74, "#111827", "#FFFFFF", KitPattern.STRIPES, "Kamalondo Arena"),
        ),
        "afc_1" to listOf(
            ClubRow("vsk", "Kobe Crimson", "KBC", 76, "#7F1D1D", "#111827", KitPattern.SOLID, "Noevir Dome"),
            ClubRow("yfm", "Yokohama Sailors", "YMS", 76, "#1D4ED8", "#DC2626", KitPattern.SOLID, "Nissan Harbor"),
            ClubRow("uls", "Ulsan Tigers", "UST", 76, "#1D4ED8", "#FACC15", KitPattern.STRIPES, "Munsu Stadium"),
            ClubRow("jbg", "Jeonbuk Green", "JBG", 75, "#15803D", "#FFFFFF", KitPattern.SOLID, "Jeonju Castle"),
            ClubRow("syd", "Sydney Harbour Sky", "SHS", 73, "#38BDF8", "#1E3A8A", KitPattern.SOLID, "Allianz Sydney"),
            ClubRow("als", "Doha Wolves", "DHW", 75, "#F8FAFC", "#111827", KitPattern.SOLID, "Jassim bin Hamad"),
        ),
    )

    fun buildClubs(): List<TeamEntity> {
        val result = mutableListOf<TeamEntity>()
        for (league in leagues) {
            val clubs = leagueClubs[league.id].orEmpty()
            for (c in clubs) {
                result.add(
                    TeamEntity(
                        id = "club_${c.id}",
                        name = c.name,
                        shortCode = c.code,
                        kind = "CLUB",
                        leagueId = league.id,
                        confederation = league.confederation,
                        country = league.country,
                        attackRating = (c.ovr + 1).coerceIn(55, 95),
                        midfieldRating = c.ovr,
                        defenseRating = (c.ovr - 1).coerceIn(55, 95),
                        overallRating = c.ovr,
                        primaryHex = c.primary,
                        secondaryHex = c.secondary,
                        accentHex = "#F5B700",
                        kitPattern = c.pattern.name,
                        awayPrimaryHex = if (c.primary.equals("#F8FAFC", true) || c.primary.equals("#FFFFFF", true)) "#111827" else "#F8FAFC",
                        awaySecondaryHex = c.primary,
                        stadiumName = c.stadium,
                        budget = when {
                            c.ovr >= 85 -> 110_000_000L
                            c.ovr >= 80 -> 48_000_000L
                            c.ovr >= 75 -> 18_000_000L
                            else -> 6_500_000L
                        },
                    ),
                )
            }
        }
        return result
    }
}
