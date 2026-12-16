package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firebase.CloudSecurityAudit
import com.example.firebase.CloudSpeedBenchmark
import com.example.firebase.CloudUserProfile
import com.example.firebase.CloudVpnConfig
import com.example.firebase.FirebaseSyncRepository
import com.example.firebase.UiState
import com.example.model.NetworkSecurityAudit
import com.example.model.SpeedBenchmarkResult
import com.example.model.VpnProtocol
import com.example.model.VpnSettingsState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CloudSyncViewModel(
  private val repository: FirebaseSyncRepository,
  private val currentUserId: String,
  private val initialDisplayName: String,
  private val initialEmail: String?
) : ViewModel() {

  private val _syncNotice = MutableStateFlow<String?>(null)
  val syncNotice: StateFlow<String?> = _syncNotice.asStateFlow()

  private val _workspaceReady = MutableStateFlow(false)
  val workspaceReady: StateFlow<Boolean> = _workspaceReady.asStateFlow()

  val profileState: StateFlow<UiState<CloudUserProfile?>> = repository.observeUserProfile(currentUserId)
    .map<CloudUserProfile?, UiState<CloudUserProfile?>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = unwrapFirestoreError(error)
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing cloud profile", rootError)
      emit(UiState.Error(rootError.message ?: "Failed to sync user profile"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading
    )

  val configState: StateFlow<UiState<CloudVpnConfig?>> = repository.observeVpnConfig(currentUserId)
    .map<CloudVpnConfig?, UiState<CloudVpnConfig?>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = unwrapFirestoreError(error)
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing cloud VPN config", rootError)
      emit(UiState.Error(rootError.message ?: "Failed to sync VPN config"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading
    )

  val auditsState: StateFlow<UiState<List<CloudSecurityAudit>>> =
    repository.observeSecurityAudits(currentUserId)
      .map<List<CloudSecurityAudit>, UiState<List<CloudSecurityAudit>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing security audits", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load security audits"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
      )

  val speedBenchmarksState: StateFlow<UiState<List<CloudSpeedBenchmark>>> =
    repository.observeSpeedBenchmarks(currentUserId)
      .map<List<CloudSpeedBenchmark>, UiState<List<CloudSpeedBenchmark>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreError(error)
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing speed benchmarks", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load speed tests"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
      )

  fun initializeWorkspaceIfNeeded(localSettings: VpnSettingsState) {
    if (_workspaceReady.value) return
    viewModelScope.launch {
      repository.ensureUserWorkspace(
        userId = currentUserId,
        displayName = initialDisplayName,
        email = initialEmail,
        localSettings = localSettings
      ).onSuccess {
        _workspaceReady.value = true
      }.onFailure { err ->
        _syncNotice.value = "Cloud sync pending: ${err.localizedMessage ?: "Offline mode"}"
      }
    }
  }

  fun syncAllSettings(settings: VpnSettingsState) {
    if (!_workspaceReady.value) return
    viewModelScope.launch {
      repository.updateProfilePreferences(
        userId = currentUserId,
        designTheme = settings.designTheme,
        subscriptionTier = settings.subscriptionTier,
        billingCycle = settings.billingCycle
      )
      repository.syncVpnConfig(currentUserId, settings)
        .onFailure { err ->
          _syncNotice.value = "Failed to sync VPN config: ${err.localizedMessage ?: "Retry later"}"
        }
    }
  }

  fun recordSecurityAudit(audit: NetworkSecurityAudit) {
    viewModelScope.launch {
      repository.saveSecurityAudit(currentUserId, audit)
        .onSuccess {
          _syncNotice.value = "Security audit saved to Cloud Firestore"
        }
        .onFailure { err ->
          _syncNotice.value = "Could not save audit: ${err.localizedMessage ?: "Offline"}"
        }
    }
  }

  fun deleteSecurityAudit(auditId: String) {
    viewModelScope.launch {
      repository.deleteSecurityAudit(currentUserId, auditId)
        .onFailure { err ->
          _syncNotice.value = "Delete failed: ${err.localizedMessage ?: "Error"}"
        }
    }
  }

  fun recordSpeedBenchmark(
    result: SpeedBenchmarkResult,
    serverLabel: String,
    protocol: VpnProtocol
  ) {
    viewModelScope.launch {
      repository.saveSpeedBenchmark(currentUserId, result, serverLabel, protocol)
        .onSuccess {
          _syncNotice.value = "Speed benchmark synced to Cloud Firestore"
        }
        .onFailure { err ->
          _syncNotice.value = "Could not sync speed test: ${err.localizedMessage ?: "Offline"}"
        }
    }
  }

  fun deleteSpeedBenchmark(testId: String) {
    viewModelScope.launch {
      repository.deleteSpeedBenchmark(currentUserId, testId)
        .onFailure { err ->
          _syncNotice.value = "Delete failed: ${err.localizedMessage ?: "Error"}"
        }
    }
  }

  fun clearSyncNotice() {
    _syncNotice.value = null
  }

  private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
    generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()

  private companion object {
    const val TAG = "CloudSyncVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
