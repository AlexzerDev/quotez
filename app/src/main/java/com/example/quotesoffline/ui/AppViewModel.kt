package com.example.quotesoffline.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quotesoffline.data.Interval
import com.example.quotesoffline.data.QuoteEntity
import com.example.quotesoffline.data.QuotesDatabase
import com.example.quotesoffline.data.ReminderSettings
import com.example.quotesoffline.data.SettingsStore
import com.example.quotesoffline.notify.QuoteScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = QuotesDatabase.get(app).quoteDao()
    private val settingsStore = SettingsStore(app)

    val search = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val quotes: StateFlow<List<QuoteEntity>> = search
        .flatMapLatest { dao.observe(it.trim()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders: StateFlow<ReminderSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReminderSettings())

    fun onSearch(query: String) {
        search.value = query
    }

    fun save(existing: QuoteEntity?, text: String, author: String, source: String) =
        viewModelScope.launch {
            if (existing == null) {
                dao.insert(QuoteEntity(text = text, author = author, source = source))
            } else {
                dao.update(existing.copy(text = text, author = author, source = source))
            }
        }

    fun delete(quote: QuoteEntity) = viewModelScope.launch { dao.delete(quote) }

    fun setEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setEnabled(enabled)
        applySchedule()
    }

    fun setInterval(interval: Interval) = viewModelScope.launch {
        settingsStore.setInterval(interval)
        applySchedule()
    }

    fun sendTestQuote() = QuoteScheduler.sendNow(getApplication())

    private suspend fun applySchedule() {
        QuoteScheduler.reschedule(getApplication(), settingsStore.settings.first())
    }
}
