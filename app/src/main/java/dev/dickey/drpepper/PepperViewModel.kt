package dev.dickey.drpepper

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.dickey.drpepper.data.AppSettings
import dev.dickey.drpepper.data.EntryDraft
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.SampleData
import dev.dickey.drpepper.data.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PepperViewModel(private val app: PepperApp) : ViewModel() {
    private val repo = app.container.repository
    private val settings = app.container.settings

    val entries: StateFlow<List<PepperEntry>> = repo.entries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val appSettings: StateFlow<AppSettings> = settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    init {
        viewModelScope.launch {
            if (!settings.seeded() && repo.count() == 0) {
                repo.addAll(SampleData.drafts())
                settings.setSeeded(true)
            }
        }
    }

    fun add(draft: EntryDraft) = viewModelScope.launch { repo.add(draft) }
    fun addAll(drafts: List<EntryDraft>) = viewModelScope.launch { repo.addAll(drafts) }
    fun update(entry: PepperEntry) = viewModelScope.launch { repo.update(entry) }
    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }
    fun clearAll() = viewModelScope.launch { repo.clearAll() }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settings.setThemeMode(mode) }
    fun setAccent(name: String) = viewModelScope.launch { settings.setAccent(name) }
}