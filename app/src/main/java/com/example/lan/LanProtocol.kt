package com.example.lan

import com.example.data.model.KitClashCheck
import com.example.data.model.WeatherCondition
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.math.sqrt

object LanPorts {
    const val DISCOVERY_UDP = 47777
    const val LOBBY_TCP = 47778
    const val GAMEPLAY_UDP = 47779
}

data class LanLobbyInfo(
    val hostIp: String,
    val port: Int = LanPorts.LOBBY_TCP,
    val lobbyName: String,
    val hostTeamId: String,
    val hostTeamName: String,
    val hostPrimaryHex: String,
    val stadiumName: String,
    val weather: WeatherCondition,
    val durationMinutes: Int,
    val lastSeenMs: Long = System.currentTimeMillis(),
) {
    fun toBeaconJson(): String = JSONObject().apply {
        put("type", "BEACON")
        put("ip", hostIp)
        put("port", port)
        put("name", lobbyName)
        put("teamId", hostTeamId)
        put("teamName", hostTeamName)
        put("hex", hostPrimaryHex)
        put("stadium", stadiumName)
        put("weather", weather.name)
        put("duration", durationMinutes)
    }.toString()

    fun toQrPayload(): String = "APEXPITCH://$hostIp:$port?name=${lobbyName.replace(" ", "_")}&team=$hostTeamId"

    companion object {
        fun fromJson(raw: String, senderIp: String): LanLobbyInfo? = runCatching {
            val o = JSONObject(raw)
            if (o.optString("type") != "BEACON") return null
            val ip = o.optString("ip").ifBlank { senderIp }
            LanLobbyInfo(
                hostIp = ip,
                port = o.optInt("port", LanPorts.LOBBY_TCP),
                lobbyName = o.optString("name", "Apex LAN Match"),
                hostTeamId = o.optString("teamId", "club_mci"),
                hostTeamName = o.optString("teamName", "Host XI"),
                hostPrimaryHex = o.optString("hex", "#10B981"),
                stadiumName = o.optString("stadium", "Apex Sovereign Arena"),
                weather = runCatching { WeatherCondition.valueOf(o.optString("weather")) }.getOrDefault(WeatherCondition.NIGHT),
                durationMinutes = o.optInt("duration", 3).coerceIn(1, 10),
            )
        }.getOrNull()

        fun parseQrOrIp(input: String): Pair<String, Int>? {
            val clean = input.trim()
            if (clean.startsWith("APEXPITCH://")) {
                val hostPart = clean.removePrefix("APEXPITCH://").substringBefore("?")
                val ip = hostPart.substringBefore(":")
                val port = hostPart.substringAfter(":", LanPorts.LOBBY_TCP.toString()).toIntOrNull() ?: LanPorts.LOBBY_TCP
                return if (ip.count { it == '.' } == 3) ip to port else null
            }
            val ip = clean.substringBefore(":")
            val port = clean.substringAfter(":", LanPorts.LOBBY_TCP.toString()).toIntOrNull() ?: LanPorts.LOBBY_TCP
            return if (ip.count { it == '.' } == 3) ip to port else null
        }
    }
}

data class LanSyncState(
    val mode: LanRole = LanRole.IDLE,
    val localIp: String = "0.0.0.0",
    val statusText: String = "Offline LAN Ready — No internet data needed",
    val discoveredLobbies: List<LanLobbyInfo> = emptyList(),
    val connectedPeerName: String? = null,
    val connectedPeerTeamId: String? = null,
    val connectedPeerTeamName: String? = null,
    val connectedPeerHex: String? = null,
    val pingMs: Int = 0,
    val isConnected: Boolean = false,
    val matchStartTrigger: Boolean = false,
)

enum class LanRole { IDLE, HOSTING, DISCOVERING, CONNECTED_CLIENT }

object LanHelpers {
    /**
     * Resolves the local Wi-Fi or mobile hotspot IPv4 address without contacting any internet server.
     */
    fun getLocalIpv4(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                for (addr in addrs) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
            "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    /**
     * Checks perceptual color distance between two kit hexes to prevent kit clashes in LAN/Friendly lobbies.
     */
    fun checkKitClash(homeHex: String, awayHex: String): KitClashCheck {
        val (r1, g1, b1) = parseRgb(homeHex)
        val (r2, g2, b2) = parseRgb(awayHex)
        val dist = sqrt(((r1 - r2) * (r1 - r2) + (g1 - g2) * (g1 - g2) + (b1 - b2) * (b1 - b2)).toFloat())
        val clash = dist < 115f
        return KitClashCheck(
            hasClash = clash,
            distance = dist,
            recommendation = if (clash) {
                "Kit clash detected! Switch away team to Away Kit for crisp visibility."
            } else {
                "Kit contrast looks sharp (${dist.toInt()}Δ)."
            },
        )
    }

    private fun parseRgb(hex: String): Triple<Int, Int, Int> {
        val clean = hex.removePrefix("#")
        return if (clean.length == 6) {
            Triple(
                clean.substring(0, 2).toIntOrNull(16) ?: 16,
                clean.substring(2, 4).toIntOrNull(16) ?: 185,
                clean.substring(4, 6).toIntOrNull(16) ?: 129,
            )
        } else Triple(16, 185, 129)
    }
}
