package com.example.lan

import com.example.data.model.WeatherCondition
import com.example.engine.ControlInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Local 1v1 Wi-Fi / Mobile Hotspot Multiplayer manager.
 * - UDP Broadcast Discovery (port 47777)
 * - TCP Lobby & Handshake Control Channel (port 47778)
 * - UDP Low-Latency Input/State Sync (port 47779)
 */
class LanManager {
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var beaconJob: Job? = null
    private var tcpJob: Job? = null
    private var discoveryJob: Job? = null
    private var udpSyncJob: Job? = null

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var tcpWriter: PrintWriter? = null

    private val _state = MutableStateFlow(LanSyncState(localIp = LanHelpers.getLocalIpv4()))
    val state: StateFlow<LanSyncState> = _state.asStateFlow()

    var onRemoteInputReceived: ((ControlInput) -> Unit)? = null

    fun refreshLocalIp() {
        _state.value = _state.value.copy(localIp = LanHelpers.getLocalIpv4())
    }

    fun startHosting(
        lobbyName: String,
        hostTeamId: String,
        hostTeamName: String,
        hostPrimaryHex: String,
        stadiumName: String,
        weather: WeatherCondition,
        durationMinutes: Int,
    ) {
        stopAll()
        val ip = LanHelpers.getLocalIpv4()
        val lobby = LanLobbyInfo(
            hostIp = ip,
            port = LanPorts.LOBBY_TCP,
            lobbyName = lobbyName.ifBlank { "Apex Hotspot Arena" },
            hostTeamId = hostTeamId,
            hostTeamName = hostTeamName,
            hostPrimaryHex = hostPrimaryHex,
            stadiumName = stadiumName,
            weather = weather,
            durationMinutes = durationMinutes,
        )
        _state.value = LanSyncState(
            mode = LanRole.HOSTING,
            localIp = ip,
            statusText = "Hosting on $ip:${LanPorts.LOBBY_TCP} • Broadcasting UDP beacon",
            discoveredLobbies = listOf(lobby),
        )

        beaconJob = scope.launch {
            runCatching {
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    val data = lobby.toBeaconJson().toByteArray(Charsets.UTF_8)
                    val broadcastAddr = InetAddress.getByName("255.255.255.255")
                    while (isActive) {
                        val packet = DatagramPacket(data, data.size, broadcastAddr, LanPorts.DISCOVERY_UDP)
                        runCatching { socket.send(packet) }
                        delay(1100L)
                    }
                }
            }
        }

        tcpJob = scope.launch {
            runCatching {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress(LanPorts.LOBBY_TCP))
                serverSocket = ss
                val sock = ss.accept()
                clientSocket = sock
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                val writer = PrintWriter(sock.getOutputStream(), true)
                tcpWriter = writer
                writer.println(
                    JSONObject().apply {
                        put("type", "HOST_INFO")
                        put("teamId", hostTeamId)
                        put("teamName", hostTeamName)
                        put("hex", hostPrimaryHex)
                        put("stadium", stadiumName)
                        put("weather", weather.name)
                        put("duration", durationMinutes)
                    }.toString(),
                )
                while (isActive && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    handleTcpMessage(line)
                }
            }.onFailure { e ->
                if (scope.isActive) {
                    _state.value = _state.value.copy(statusText = "Host standby: ${e.message ?: "waiting for Wi-Fi"}")
                }
            }
        }
        startUdpInputReceiver()
    }

    fun startDiscovering() {
        stopAll()
        val ip = LanHelpers.getLocalIpv4()
        _state.value = LanSyncState(
            mode = LanRole.DISCOVERING,
            localIp = ip,
            statusText = "Scanning local Wi-Fi / hotspot (UDP ${LanPorts.DISCOVERY_UDP})...",
        )
        discoveryJob = scope.launch {
            runCatching {
                DatagramSocket(null).use { socket ->
                    socket.reuseAddress = true
                    socket.soTimeout = 1200
                    socket.bind(InetSocketAddress(LanPorts.DISCOVERY_UDP))
                    val buf = ByteArray(1024)
                    val found = linkedMapOf<String, LanLobbyInfo>()
                    while (isActive) {
                        val packet = DatagramPacket(buf, buf.size)
                        val received = runCatching { socket.receive(packet) }.isSuccess
                        if (received) {
                            val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                            val info = LanLobbyInfo.fromJson(raw, packet.address.hostAddress ?: "")
                            if (info != null) {
                                found[info.hostIp] = info
                                _state.value = _state.value.copy(
                                    discoveredLobbies = found.values.toList(),
                                    statusText = "Found ${found.size} local match${if (found.size == 1) "" else "es"}",
                                )
                            }
                        }
                        // Prune stale lobbies older than 7s
                        val now = System.currentTimeMillis()
                        if (found.entries.removeAll { now - it.value.lastSeenMs > 7000L }) {
                            _state.value = _state.value.copy(discoveredLobbies = found.values.toList())
                        }
                    }
                }
            }.onFailure {
                _state.value = _state.value.copy(statusText = "Enter host IP or scan QR to join directly")
            }
        }
    }

    fun connectToHost(
        hostIp: String,
        port: Int = LanPorts.LOBBY_TCP,
        localTeamId: String,
        localTeamName: String,
        localPrimaryHex: String,
    ) {
        stopAll()
        val myIp = LanHelpers.getLocalIpv4()
        _state.value = LanSyncState(
            mode = LanRole.CONNECTED_CLIENT,
            localIp = myIp,
            statusText = "Connecting to $hostIp:$port...",
        )
        tcpJob = scope.launch {
            runCatching {
                val sock = Socket()
                val startPing = System.currentTimeMillis()
                sock.connect(InetSocketAddress(hostIp, port), 3500)
                val rtt = (System.currentTimeMillis() - startPing).toInt().coerceAtLeast(1)
                clientSocket = sock
                val writer = PrintWriter(sock.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                tcpWriter = writer

                writer.println(
                    JSONObject().apply {
                        put("type", "JOIN")
                        put("peerName", myIp)
                        put("teamId", localTeamId)
                        put("teamName", localTeamName)
                        put("hex", localPrimaryHex)
                    }.toString(),
                )
                _state.value = _state.value.copy(
                    isConnected = true,
                    pingMs = rtt,
                    statusText = "Connected to $hostIp • ${rtt}ms LAN ping",
                )
                while (isActive && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    handleTcpMessage(line)
                }
            }.onFailure { e ->
                _state.value = _state.value.copy(
                    isConnected = false,
                    statusText = "Could not reach $hostIp: ${e.message ?: "check hotspot"}",
                )
            }
        }
    }

    private fun handleTcpMessage(line: String) {
        val o = runCatching { JSONObject(line) }.getOrNull() ?: return
        when (o.optString("type")) {
            "JOIN" -> {
                _state.value = _state.value.copy(
                    isConnected = true,
                    connectedPeerName = o.optString("peerName", "Challenger"),
                    connectedPeerTeamId = o.optString("teamId"),
                    connectedPeerTeamName = o.optString("teamName"),
                    connectedPeerHex = o.optString("hex"),
                    statusText = "Player 2 joined with ${o.optString("teamName")}!",
                )
            }
            "HOST_INFO" -> {
                _state.value = _state.value.copy(
                    isConnected = true,
                    connectedPeerName = "Host",
                    connectedPeerTeamId = o.optString("teamId"),
                    connectedPeerTeamName = o.optString("teamName"),
                    connectedPeerHex = o.optString("hex"),
                    statusText = "Synced with Host • Ready to kick off!",
                )
            }
            "START_MATCH" -> {
                _state.value = _state.value.copy(matchStartTrigger = true)
            }
        }
    }

    fun sendStartMatch() {
        scope.launch {
            runCatching {
                tcpWriter?.println(JSONObject().put("type", "START_MATCH").toString())
            }
            _state.value = _state.value.copy(matchStartTrigger = true)
        }
    }

    fun sendUdpInput(hostIp: String, input: ControlInput) {
        scope.launch {
            runCatching {
                DatagramSocket().use { sock ->
                    val payload = JSONObject().apply {
                        put("mx", input.moveX.toDouble())
                        put("my", input.moveY.toDouble())
                        put("sp", input.sprinting)
                    }.toString().toByteArray(Charsets.UTF_8)
                    val pkt = DatagramPacket(payload, payload.size, InetAddress.getByName(hostIp), LanPorts.GAMEPLAY_UDP)
                    sock.send(pkt)
                }
            }
        }
    }

    private fun startUdpInputReceiver() {
        udpSyncJob = scope.launch {
            runCatching {
                DatagramSocket(null).use { sock ->
                    sock.reuseAddress = true
                    sock.bind(InetSocketAddress(LanPorts.GAMEPLAY_UDP))
                    val buf = ByteArray(256)
                    while (isActive) {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        val o = JSONObject(String(pkt.data, 0, pkt.length, Charsets.UTF_8))
                        onRemoteInputReceived?.invoke(
                            ControlInput(
                                moveX = o.optDouble("mx", 0.0).toFloat(),
                                moveY = o.optDouble("my", 0.0).toFloat(),
                                sprinting = o.optBoolean("sp", false),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun clearStartTrigger() {
        _state.value = _state.value.copy(matchStartTrigger = false)
    }

    fun stopAll() {
        beaconJob?.cancel(); tcpJob?.cancel(); discoveryJob?.cancel(); udpSyncJob?.cancel()
        runCatching { clientSocket?.close() }
        runCatching { serverSocket?.close() }
        clientSocket = null; serverSocket = null; tcpWriter = null
        _state.value = LanSyncState(localIp = LanHelpers.getLocalIpv4())
    }

    fun release() {
        stopAll()
        scope.cancel()
    }
}
