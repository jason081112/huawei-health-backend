package io.github.jason081112.wristdecode.ingest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ImportUiState(
    val running: Boolean = false,
    val status: ImportStatus? = null,
    val message: String? = null,
    val summary: ImportSummary? = null,
)

/** 导入 ViewModel（M4 UI 使用；StateFlow 暴露状态）。 */
class ImportViewModel(private val orchestrator: ImportOrchestrator) : ViewModel() {

    private val _state = MutableStateFlow(ImportUiState())
    val state: StateFlow<ImportUiState> = _state

    fun startImport(uri: android.net.Uri, password: CharArray, mode: ImportMode) {
        _state.value = ImportUiState(running = true)
        viewModelScope.launch {
            val summary = orchestrator.import(uri, password, mode) { status, msg ->
                _state.value = ImportUiState(running = true, status = status, message = msg)
            }
            _state.value = ImportUiState(
                running = summary.status != ImportStatus.FAILED,
                status = summary.status, summary = summary, message = summary.errorMessage,
            )
        }
    }
}
