package com.greenleaf.paygo.ui.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.greenleaf.paygo.data.prefs.PaygoSettings
import com.greenleaf.paygo.di.ServiceLocator
import com.greenleaf.paygo.export.DataExporter
import com.greenleaf.paygo.net.PaygoPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsStore = ServiceLocator.settingsStore
    private val exporter = DataExporter(app, ServiceLocator.repository)

    val settings = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaygoSettings())

    fun update(transform: (PaygoSettings) -> PaygoSettings) = viewModelScope.launch {
        settingsStore.update(transform)
    }

    /** Export type: TRANSACTIONS_CSV, MESSAGES_CSV, BACKUP_JSON. */
    fun export(type: ExportType, onReady: (File) -> Unit) = viewModelScope.launch {
        val file = withContext(Dispatchers.IO) {
            when (type) {
                ExportType.TRANSACTIONS_CSV -> exporter.exportTransactionsCsv()
                ExportType.MESSAGES_CSV -> exporter.exportMessagesCsv()
                ExportType.CUSTOMERS_CSV -> exporter.exportCustomersCsv()
                ExportType.BACKUP_JSON -> exporter.exportBackupJson()
            }
        }
        onReady(file)
    }

    /**
     * Sends a sample payload to the configured Paygo backend so the user can
     * confirm connectivity from the phone, and reports a human-readable result.
     */
    fun testBackend(onResult: (String) -> Unit) = viewModelScope.launch {
        val current = settingsStore.settings.first()
        val result = withContext(Dispatchers.IO) {
            ServiceLocator.backendClient.post(current, PaygoPayload.sample())
        }
        val response = result.getOrNull()
        onResult(
            when {
                response?.success == true -> "OK (HTTP ${response.code}). Backend reachable."
                response != null -> "Backend responded HTTP ${response.code}: ${response.body.take(200)}"
                else -> "Failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
            }
        )
    }

}

enum class ExportType { TRANSACTIONS_CSV, MESSAGES_CSV, CUSTOMERS_CSV, BACKUP_JSON }
