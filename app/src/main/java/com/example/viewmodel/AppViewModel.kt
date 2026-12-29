package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.model.Formation
import com.example.data.model.GameSettings
import com.example.data.model.KitPattern
import com.example.data.model.MatchConfig
import com.example.data.model.MatchMode
import com.example.data.model.MatchSummary
import com.example.data.model.TrainingDrill
import com.example.data.model.WeatherCondition
import com.example.data.repository.AssetImportManager
import com.example.data.repository.GameRepository
import com.example.data.repository.OptionFileManager
import com.example.data.repository.OptionFileResult
import com.example.data.repository.SettingsStore
import com.example.engine.CommentaryAudio
import com.example.engine.MatchEngine
import com.example.lan.LanManager
import com.example.lan.LanSyncState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = ApexPitchDatabase.getInstance(application)
    val repository = GameRepository(db)
    val optionFileManager = OptionFileManager(application, db.teamDao(), db.playerDao())
    private val settingsStore = SettingsStore(application)
    val audio = CommentaryAudio(application)
    val lanManager = LanManager()

    private val _isBootstrapping = MutableStateFlow(true)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

    private val _activeSlotId = MutableStateFlow<Int?>(null)
    val activeSlotId: StateFlow<Int?> = _activeSlotId.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _activeMatchEngine = MutableStateFlow<MatchEngine?>(null)
    val activeMatchEngine: StateFlow<MatchEngine?> = _activeMatchEngine.asStateFlow()

    private val _activeMatchConfig = MutableStateFlow<MatchConfig?>(null)
    val activeMatchConfig: StateFlow<MatchConfig?> = _activeMatchConfig.asStateFlow()

    private val _transferTargets = MutableStateFlow<List<PlayerEntity>>(emptyList())
    val transferTargets: StateFlow<List<PlayerEntity>> = _transferTargets.asStateFlow()

    private val _inspectedSquad = MutableStateFlow<List<PlayerEntity>>(emptyList())
    val inspectedSquad: StateFlow<List<PlayerEntity>> = _inspectedSquad.asStateFlow()

    private val _optionFileStatus = MutableStateFlow<OptionFileResult?>(null)
    val optionFileStatus: StateFlow<OptionFileResult?> = _optionFileStatus.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    val leagues: StateFlow<List<LeagueEntity>> = repository.leaguesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clubs: StateFlow<List<TeamEntity>> = repository.clubsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nationalTeams: StateFlow<List<TeamEntity>> = repository.nationalTeamsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customTeams: StateFlow<List<TeamEntity>> = repository.customTeamsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saveSlots: StateFlow<List<SaveSlotEntity>> = repository.saveSlotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSlot: StateFlow<SaveSlotEntity?> = _activeSlotId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeSlot(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val careerStandings: StateFlow<List<StandingEntity>> = _activeSlotId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeStandings(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careerFixtures: StateFlow<List<FixtureEntity>> = _activeSlotId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeFixtures(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careerCups: StateFlow<List<CupFixtureEntity>> = _activeSlotId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCupFixtures(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careerProspects: StateFlow<List<YouthProspectEntity>> = _activeSlotId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeProspects(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careerLedger: StateFlow<List<LedgerEntryEntity>> = _activeSlotId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeLedger(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeClubSquad: StateFlow<List<PlayerEntity>> = activeSlot.flatMapLatest { slot ->
        if (slot == null) flowOf(emptyList()) else repository.observeSquad(slot.clubId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lanState: StateFlow<LanSyncState> = lanManager.state

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isBootstrapping.value = false
        }
        viewModelScope.launch {
            saveSlots.collect { slots ->
                if (_activeSlotId.value == null && slots.isNotEmpty()) {
                    _activeSlotId.value = slots.first().slotId
                }
            }
        }
        lanManager.onRemoteInputReceived = { input ->
            _activeMatchEngine.value?.setRemoteInput(input)
        }
    }

    fun selectCareerSlot(slotId: Int) {
        _activeSlotId.value = slotId
        refreshTransferMarket()
    }

    fun createCareer(
        clubName: String,
        shortCode: String,
        primaryHex: String,
        secondaryHex: String,
        stadiumName: String,
        pattern: KitPattern,
        crestUri: Uri?,
        startingTier: Int,
        onCreated: () -> Unit,
    ) {
        viewModelScope.launch {
            val savedPath = crestUri?.let {
                AssetImportManager.copyUriToInternalAsset(getApplication(), it, "crest")
            }
            val slot = repository.createCareerSlot(
                clubName = clubName,
                shortCode = shortCode,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                stadiumName = stadiumName,
                pattern = pattern,
                customCrestPath = savedPath,
                startingTier = startingTier,
            )
            _activeSlotId.value = slot.slotId
            refreshTransferMarket()
            showToast("Created ${slot.clubName}!")
            onCreated()
        }
    }

    fun deleteCareerSlot(slotId: Int) {
        viewModelScope.launch {
            repository.deleteCareerSlot(slotId)
            if (_activeSlotId.value == slotId) _activeSlotId.value = null
            showToast("Save slot deleted")
        }
    }

    fun launchMatch(config: MatchConfig, onReady: () -> Unit) {
        viewModelScope.launch {
            val home = repository.getTeam(config.homeTeamId) ?: clubs.value.firstOrNull() ?: return@launch
            val away = repository.getTeam(config.awayTeamId) ?: clubs.value.getOrNull(1) ?: return@launch
            val homeSquad = repository.getSquad(home.id)
            val awaySquad = repository.getSquad(away.id)
            val engine = MatchEngine(
                config = config.copy(
                    commentaryEnabled = settings.value.commentaryEnabled,
                    sfxEnabled = settings.value.sfxEnabled,
                ),
                homeTeam = home,
                awayTeam = away,
                homeSquad = homeSquad,
                awaySquad = awaySquad,
                audio = audio,
            )
            _activeMatchConfig.value = config
            _activeMatchEngine.value = engine
            onReady()
        }
    }

    fun launchTraining(drill: TrainingDrill, onReady: () -> Unit) {
        val homeId = activeSlot.value?.clubId ?: clubs.value.firstOrNull()?.id ?: "club_mci"
        val awayId = clubs.value.getOrNull(1)?.id ?: "club_rma"
        launchMatch(
            MatchConfig(
                mode = MatchMode.TRAINING,
                homeTeamId = homeId,
                awayTeamId = awayId,
                stadiumName = "Apex Training Complex",
                weather = WeatherCondition.CLEAR,
                cameraAngle = settings.value.defaultCamera,
                trainingDrill = drill,
            ),
            onReady = onReady,
        )
    }

    fun finishMatch(summary: MatchSummary, onDone: () -> Unit) {
        viewModelScope.launch {
            val slotId = _activeSlotId.value
            if (slotId != null && (summary.fixtureId != null || summary.cupFixtureId != null)) {
                val earned = repository.recordMatchResult(slotId, summary)
                showToast("Result saved • Economy ${if (earned >= 0) "+" else ""}$${earned / 1000}K")
            }
            _activeMatchEngine.value = null
            _activeMatchConfig.value = null
            onDone()
        }
    }

    fun closeMatchWithoutSaving() {
        _activeMatchEngine.value = null
        _activeMatchConfig.value = null
    }

    fun simNextWeek() {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            val msg = repository.simulateNextWeek(slotId)
            showToast(msg)
        }
    }

    fun advanceSeason() {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            val msg = repository.advanceSeason(slotId)
            showToast(msg)
        }
    }

    fun refreshTransferMarket(minOvr: Int = 60, maxOvr: Int = 92) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            _transferTargets.value = repository.searchTransferMarket(slotId, minOvr, maxOvr)
        }
    }

    fun buyPlayer(player: PlayerEntity) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            showToast(repository.buyPlayer(slotId, player))
            refreshTransferMarket()
        }
    }

    fun sellPlayer(player: PlayerEntity) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            showToast(repository.sellPlayer(slotId, player))
        }
    }

    fun promoteProspect(prospect: YouthProspectEntity) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            showToast(repository.promoteYouthProspect(slotId, prospect))
        }
    }

    fun upgradeFacility(type: String) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            showToast(repository.upgradeFacility(slotId, type))
        }
    }

    fun toggleStarter(player: PlayerEntity) {
        viewModelScope.launch {
            repository.togglePlayerStarter(player)
        }
    }

    fun setFormation(formation: Formation) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            repository.updateSlotFormation(slotId, formation.name)
            showToast("Formation set to ${formation.label}")
        }
    }

    fun acceptInternationalOffer(nationId: String) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            repository.acceptInternationalOffer(slotId, nationId)
            showToast("Accepted international manager role!")
        }
    }

    fun updateClubBranding(
        clubName: String,
        shortCode: String,
        primaryHex: String,
        secondaryHex: String,
        pattern: KitPattern,
        stadiumName: String,
        crestUri: Uri?,
        kitUri: Uri?,
    ) {
        val slotId = _activeSlotId.value ?: return
        viewModelScope.launch {
            val crestPath = crestUri?.let { AssetImportManager.copyUriToInternalAsset(getApplication(), it, "crest") }
            val kitPath = kitUri?.let { AssetImportManager.copyUriToInternalAsset(getApplication(), it, "kit") }
            repository.updateClubBranding(
                slotId = slotId,
                clubName = clubName,
                shortCode = shortCode,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                pattern = pattern,
                stadiumName = stadiumName,
                customCrestPath = crestPath,
                customKitPath = kitPath,
            )
            showToast("Club branding & kits updated!")
        }
    }

    fun inspectTeamSquad(teamId: String) {
        viewModelScope.launch {
            _inspectedSquad.value = repository.getSquad(teamId)
        }
    }

    fun exportOptionFile(uri: Uri) {
        viewModelScope.launch {
            val res = optionFileManager.exportJsonToUri(uri)
            _optionFileStatus.value = res
            showToast(res.message)
        }
    }

    fun importOptionFile(uri: Uri) {
        viewModelScope.launch {
            val res = optionFileManager.importFromUri(uri)
            _optionFileStatus.value = res
            showToast(res.message)
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch {
            val current = settings.value
            settingsStore.update(transform, current)
            val next = transform(current)
            audio.commentaryEnabled = next.commentaryEnabled
            audio.sfxEnabled = next.sfxEnabled
        }
    }

    fun showToast(msg: String) {
        _statusToast.value = msg
    }

    fun clearToast() {
        _statusToast.value = null
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
        lanManager.release()
    }
}
