package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.RuleBundle
import hu.partygames.core.model.Scanned
import hu.partygames.core.model.ShareCode
import hu.partygames.core.model.ShareCollector
import hu.partygames.core.model.Shared
import hu.partygames.core.model.forSending
import kotlin.random.Random

/** The group's own cards and saved rule sets, and taking them over from others. */
@Stable
class Library {
    val packs = mutableStateListOf<OwnPack>()
    val ruleSets = mutableStateListOf<RuleBundle>()

    /** The pack being edited. */
    var editing by mutableStateOf<String?>(null)

    private val collector = ShareCollector()

    /** The last scanned or pasted code was not one of ours. */
    var rejected by mutableStateOf(false)
        private set

    /** What came in a link; it is taken only if the player says so. */
    var offered by mutableStateOf<Shared?>(null)
        private set

    /** False if the link holds nothing of ours. */
    fun offer(link: String): Boolean {
        val shared = ShareCode.read(ShareCode.fromLink(link)) ?: return false
        offered = shared
        return true
    }

    fun answer(take: Boolean, t: (String, String) -> String) {
        offered?.takeIf { take }?.let { add(it, t) }
        offered = null
    }

    val playing: List<OwnPack> get() = packs.filter { it.on && it.cards.isNotEmpty() }.forSending()

    fun pack(id: String?): OwnPack? = packs.firstOrNull { it.id == id }

    /** False if no pack was being edited. */
    fun closeEditor(): Boolean = (editing != null).also { editing = null }

    fun newPack(deck: String) {
        val pack = OwnPack(newId(), "", deck)
        packs.add(pack)
        editing = pack.id
    }

    fun update(pack: OwnPack) {
        val index = packs.indexOfFirst { it.id == pack.id }
        if (index >= 0) packs[index] = pack
    }

    fun delete(id: String) {
        packs.removeAll { it.id == id }
        if (editing == id) editing = null
    }

    /** A set with the same name of the same game is replaced. */
    fun save(bundle: RuleBundle) {
        ruleSets.removeAll { it.game == bundle.game && it.name == bundle.name }
        ruleSets.add(bundle)
    }

    fun load(savedPacks: List<OwnPack>, savedRules: List<RuleBundle>) {
        packs.clear()
        packs.addAll(savedPacks)
        ruleSets.clear()
        ruleSets.addAll(savedRules)
    }

    /** Takes a scanned or pasted code and says what became of it. */
    fun take(code: String, t: (String, String) -> String): String {
        val scanned = collector.add(code)
        rejected = scanned == Scanned.Unknown
        return when (scanned) {
            is Scanned.Done -> add(scanned.shared, t)

            is Scanned.More -> t(
                "${scanned.have}/${scanned.of} darab megvan, olvasd be a következőt.",
                "Got ${scanned.have} of ${scanned.of} pieces, scan the next one.",
            )

            Scanned.Unknown -> t("Ezt a kódot nem ismerem fel.", "That code is not one of ours.")
        }
    }

    private fun add(shared: Shared, t: (String, String) -> String): String {
        val pack = shared.pack?.trimmed()?.copy(id = newId(), on = true)
        pack?.let { packs.add(it) }
        val rules = shared.rules?.let { it.copy(name = it.name.take(OwnPack.MAX_NAME)) }
        rules?.let { save(it) }
        val name = pack?.name?.ifBlank { null } ?: rules?.name.orEmpty()
        return t("Megérkezett: $name", "Added: $name")
    }
}

private fun newId() = Random.nextLong().toULong().toString(radix = 36)
