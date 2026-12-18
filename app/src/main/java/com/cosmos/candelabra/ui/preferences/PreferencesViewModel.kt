package com.cosmos.candelabra.ui.preferences

import android.net.Uri
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.cosmos.candelabra.R
import com.cosmos.candelabra.data.model.backup.Backup
import com.cosmos.candelabra.data.repository.BackupRepository
import com.cosmos.candelabra.data.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PreferencesViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val backupRepository: BackupRepository
) : ViewModel() {

    val nightMode: LiveData<Int> = preferencesRepository.getNightMode().asLiveData()

    /** Backup waiting for the user to confirm its import */
    private val _pendingBackup: MutableStateFlow<Backup?> = MutableStateFlow(null)
    val pendingBackup: StateFlow<Backup?> get() = _pendingBackup.asStateFlow()

    private val _messages: Channel<Int> = Channel(Channel.BUFFERED)
    val messages: Flow<Int> = _messages.receiveAsFlow()

    fun setNightMode(nightMode: Int) {
        viewModelScope.launch {
            preferencesRepository.setNightMode(nightMode)
        }
    }

    fun exportData(uri: Uri) {
        launchWithMessage(R.string.export_error) {
            backupRepository.exportTo(uri)
            _messages.send(R.string.export_success)
        }
    }

    fun readBackup(uri: Uri) {
        launchWithMessage(R.string.import_error_file) {
            _pendingBackup.value = backupRepository.read(uri)
        }
    }

    fun confirmImport() {
        val backup = _pendingBackup.value ?: return
        _pendingBackup.value = null

        launchWithMessage(R.string.import_error) {
            val nightMode = backupRepository.restore(backup)
            _messages.send(R.string.import_success)
            nightMode?.let { AppCompatDelegate.setDefaultNightMode(it) }
        }
    }

    fun cancelImport() {
        _pendingBackup.value = null
    }

    @Suppress("TooGenericExceptionCaught") // Document providers can throw any exception
    private fun launchWithMessage(@StringRes errorMessage: Int, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e)
                _messages.send(errorMessage)
            }
        }
    }
}
