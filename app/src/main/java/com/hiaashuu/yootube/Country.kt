package com.hiaashuu.yootube

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

interface CountryStorage {
    fun read(): String?
    fun write(code: String?)
}

object CountryPreference {

    const val DEFAULT_GL = "US"

    private const val PREFS = "country"
    private const val KEY_CODE = "code"

    internal val ISO_CODES: List<String> = (
        "AD AE AF AG AI AL AM AO AQ AR AS AT AU AW AX AZ " +
            "BA BB BD BE BF BG BH BI BJ BL BM BN BO BQ BR BS BT BV BW BY BZ " +
            "CA CC CD CF CG CH CI CK CL CM CN CO CR CU CV CW CX CY CZ " +
            "DE DJ DK DM DO DZ EC EE EG EH ER ES ET FI FJ FK FM FO FR " +
            "GA GB GD GE GF GG GH GI GL GM GN GP GQ GR GS GT GU GW GY " +
            "HK HM HN HR HT HU ID IE IL IM IN IO IQ IR IS IT JE JM JO JP " +
            "KE KG KH KI KM KN KP KR KW KY KZ LA LB LC LI LK LR LS LT LU LV LY " +
            "MA MC MD ME MF MG MH MK ML MM MN MO MP MQ MR MS MT MU MV MW MX MY MZ " +
            "NA NC NE NF NG NI NL NO NP NR NU NZ OM PA PE PF PG PH PK PL PM PN PR PS PT PW PY " +
            "QA RE RO RS RU RW SA SB SC SD SE SG SH SI SJ SK SL SM SN SO SR SS ST SV SX SY SZ " +
            "TC TD TF TG TH TJ TK TL TM TN TO TR TT TV TW TZ UA UG UM US UY UZ " +
            "VA VC VE VG VI VN VU WF WS YE YT ZA ZM ZW"
        ).split(' ').filter { it.length == 2 }.toSet().toList().sorted()

    private val ISO_SET = ISO_CODES.toSet()

    private var storage: CountryStorage? = null

    var code by mutableStateOf<String?>(null)
        private set

    var revision by mutableIntStateOf(0)
        private set

    private val listeners = LinkedHashSet<(String?) -> Unit>()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        load(object : CountryStorage {
            override fun read(): String? = prefs.getString(KEY_CODE, null)
            override fun write(code: String?) {
                prefs.edit().apply {
                    if (code == null) remove(KEY_CODE) else putString(KEY_CODE, code)
                }.apply()
            }
        })
    }

    internal fun load(store: CountryStorage?) {
        storage = store
        val raw = store?.read()
        val next = normalizeCode(raw)
        if (raw != null && next == null) runCatching { store?.write(null) }
        code = next
    }

    fun set(raw: String?) {
        val blank = raw.isNullOrBlank()
        val next = if (blank) null else normalizeCode(raw)
        if (!blank && next == null) return
        if (next == code) return
        storage?.let { store -> runCatching { store.write(next) } }
        code = next
        revision++
        listeners.toList().forEach { runCatching { it(next) } }
    }

    fun addListener(listener: (String?) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (String?) -> Unit) {
        listeners.remove(listener)
    }

    val resolvedGl: String get() = resolveGl(code)

    val isAutomatic: Boolean get() = code == null

    val contextKey: String get() = "hl=${InnerTube.CLIENT_HL};gl=$resolvedGl"

    fun normalizeCode(raw: String?): String? {
        val code = raw?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return code.takeIf { it in ISO_SET }
    }

    fun isValidCode(raw: String?): Boolean = normalizeCode(raw) != null

    fun resolveGl(code: String?): String = normalizeCode(code) ?: DEFAULT_GL

    fun displayName(code: String, locale: Locale = Locale.ENGLISH): String {
        val valid = normalizeCode(code) ?: return code
        val name = runCatching { Locale.Builder().setRegion(valid).build().getDisplayCountry(locale) }.getOrDefault("")
        return name.ifBlank { valid }
    }

    fun options(locale: Locale = Locale.ENGLISH): List<CountryOption> =
        ISO_CODES.map { CountryOption(it, displayName(it, locale)) }
            .sortedBy { foldWords(it.name) }

    fun search(query: String, locale: Locale = Locale.ENGLISH): List<CountryOption> {
        val all = options(locale)
        val q = foldWords(query.trim())
        if (q.isEmpty()) return all
        return all.filter { o ->
            foldWords(o.code).contains(q) ||
                foldWords(o.name).contains(q) ||
                foldWords(displayName(o.code, Locale.ENGLISH)).contains(q)
        }
    }

    internal fun resetForTest() {
        storage = null
        code = null
        revision = 0
        listeners.clear()
    }
}

data class CountryOption(val code: String, val name: String)

internal fun tokenMatchesContext(tokenContext: String?, currentContext: String): Boolean = tokenContext == currentContext
