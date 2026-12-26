package hu.partygames.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.snapshotFlow
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.partygames.core.model.Language
import hu.partygames.core.model.SavedSetup
import hu.partygames.ui.app.AppController
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.setupStore by preferencesDataStore(
    name = "setup",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
private val SETUP = stringPreferencesKey("setup")

class PartyViewModel(application: Application) : AndroidViewModel(application) {
    private val decks = deckUpdates(application)

    val controller = AppController(
        deviceLanguage = if (Locale.getDefault().language == "hu") Language.HU else Language.EN,
        deck = decks::deck,
    )

    init {
        viewModelScope.launch(Dispatchers.IO) { decks.refresh() }
        val store = application.setupStore
        viewModelScope.launch {
            val saved = store.data.first()[SETUP]
            if (saved == null) controller.firstRun() else SavedSetup.decode(saved)?.let(controller::restore)
            // From now on every change is written back.
            snapshotFlow { controller.snapshot() }
                .distinctUntilChanged()
                .collect { setup -> store.edit { it[SETUP] = setup.encode() } }
        }
    }
}
