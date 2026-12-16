package com.example.vpn

import com.example.model.DnsAction
import com.example.model.DnsLogEntry
import com.example.model.VpnConnectionState
import com.example.model.VpnTelemetry
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object VpnRuntimeController {

  private val logIdCounter = AtomicLong(1L)

  private val _connectionState = MutableStateFlow(VpnConnectionState.DISCONNECTED)
  val connectionState: StateFlow<VpnConnectionState> = _connectionState.asStateFlow()

  private val _telemetry = MutableStateFlow(VpnTelemetry())
  val telemetry: StateFlow<VpnTelemetry> = _telemetry.asStateFlow()

  private val _dnsLogs = MutableStateFlow<List<DnsLogEntry>>(emptyList())
  val dnsLogs: StateFlow<List<DnsLogEntry>> = _dnsLogs.asStateFlow()

  private val _lastError = MutableStateFlow<String?>(null)
  val lastError: StateFlow<String?> = _lastError.asStateFlow()

  fun updateConnectionState(state: VpnConnectionState, errorMessage: String? = null) {
    _connectionState.value = state
    _lastError.value = errorMessage
    if (state == VpnConnectionState.DISCONNECTED) {
      _telemetry.update {
        it.copy(
          downloadSpeedKbps = 0f,
          uploadSpeedKbps = 0f,
          connectedSinceMs = 0L,
          speedHistoryRx = List(20) { 0f },
          speedHistoryTx = List(20) { 0f }
        )
      }
    }
  }

  fun resetSessionTelemetry(activeDnsIp: String) {
    _telemetry.value = VpnTelemetry(
      connectedSinceMs = System.currentTimeMillis(),
      tunnelIp = "10.8.0.2",
      activeDnsIp = activeDnsIp
    )
  }

  fun updateTrafficTelemetry(
    downloadKbps: Float,
    uploadKbps: Float,
    sessionRxBytes: Long,
    sessionTxBytes: Long
  ) {
    _telemetry.update { current ->
      val nextRxHistory = (current.speedHistoryRx.drop(1) + downloadKbps).takeLast(20)
      val nextTxHistory = (current.speedHistoryTx.drop(1) + uploadKbps).takeLast(20)
      current.copy(
        downloadSpeedKbps = downloadKbps,
        uploadSpeedKbps = uploadKbps,
        totalRxBytes = sessionRxBytes,
        totalTxBytes = sessionTxBytes,
        speedHistoryRx = nextRxHistory,
        speedHistoryTx = nextTxHistory
      )
    }
  }

  fun recordDnsEvent(domain: String, action: DnsAction, resolverIp: String) {
    val isBlocked = action != DnsAction.ALLOWED
    _telemetry.update { current ->
      current.copy(
        dnsQueriesCount = current.dnsQueriesCount + 1,
        threatsBlockedCount = current.threatsBlockedCount + if (isBlocked) 1 else 0
      )
    }
    val entry = DnsLogEntry(
      id = logIdCounter.getAndIncrement(),
      timestampMs = System.currentTimeMillis(),
      domain = domain,
      action = action,
      resolverIp = resolverIp
    )
    _dnsLogs.update { current ->
      (listOf(entry) + current).take(120)
    }
  }

  fun clearLogs() {
    _dnsLogs.value = emptyList()
  }
}
