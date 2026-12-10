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
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.SavedSetup
import hu.partygames.ui.app.AppController
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.setupStore by preferencesDataStore(
    name = "setup",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
private val SETUP = stringPreferencesKey("setup")

class PartyViewModel(application: Application) : AndroidViewModel(application) {
    val controller = AppController(
        deviceLanguage = if (Locale.getDefault().language == "hu") Language.HU else Language.EN,
        neverHaveIEverDeck = Decks.parse(
            application.assets.open("decks/never-have-i-ever.json").bufferedReader().use { it.readText() },
        ),
    )

    init {
        val store = application.setupStore
        viewModelScope.launch {
            store.data.first()[SETUP]?.let(SavedSetup::decode)?.let(controller::restore)
            // From now on every change is written back.
            snapshotFlow { controller.snapshot() }
                .distinctUntilChanged()
                .collect { setup -> store.edit { it[SETUP] = setup.encode() } }
        }
    }
}
