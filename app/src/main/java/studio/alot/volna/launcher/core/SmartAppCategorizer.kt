package studio.alot.volna.launcher.core

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import studio.alot.volna.launcher.R
import java.util.Locale

enum class SmartCategory(
    val id: String,
    @StringRes val titleRes: Int,
    val accentArgb: Long,
) {
    SOCIAL("social", R.string.smart_cat_social, 0xFF4FC3F7L),
    FINANCE("finance", R.string.smart_cat_finance, 0xFF66BB6AL),
    MAPS_TRAVEL("maps_travel", R.string.smart_cat_maps, 0xFFFF7043L),
    MEDIA("media", R.string.smart_cat_media, 0xFFBA68C8L),
    SHOPPING_SERVICES("shopping", R.string.smart_cat_shopping, 0xFFFFB74DL),
    AI_WORK("ai_work", R.string.smart_cat_work, 0xFF7986CBL),
    PHOTO_CREATIVE("photo", R.string.smart_cat_photo, 0xFFF06292L),
    GAMES("games", R.string.smart_cat_games, 0xFF4DD0E1L),
    TOOLS_SYSTEM("tools", R.string.smart_cat_tools, 0xFF90A4AEL),
}

@Immutable
data class SystemAppCapabilitySets(
    val browsers: Set<String> = emptySet(),
    val mapsGeo: Set<String> = emptySet(),
    val messagingAndDialer: Set<String> = emptySet(),
    val cameraAndGallery: Set<String> = emptySet(),
) {
    companion object {
        val EMPTY = SystemAppCapabilitySets()
    }
}

/**
 * Offline 4-Layer Smart App Categorizer (zero network calls, zero extra permissions):
 * 1. Curated RU/CIS & Global Ecosystem Dictionary (banks, messengers, marketplaces, maps, AI, streaming).
 * 2. Android OS `PackageManager` Intent-Filter Capability Probes (`https://`, `geo:`, `smsto:`, `mailto:`, `tel:`, camera).
 * 3. Android `ApplicationInfo.category` metadata (set by APK manifest or Google Play / RuStore installer).
 * 4. Localized RU/EN Title & Package-Token Semantic Stemmer.
 */
object SmartAppCategorizer {

    private val KNOWN_BROWSER_PACKAGES = setOf(
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "org.mozilla.firefox_beta",
        "org.mozilla.focus",
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.yandex.browser",
        "com.yandex.browser.lite",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.vivaldi.browser",
        "com.microsoft.emmx",
        "com.duckduckgo.mobile.android",
        "com.sec.android.app.sbrowser",
        "com.mi.globalbrowser",
        "org.cromite.cromite",
        "us.spotco.fennec_dos",
        "org.torproject.torbrowser",
    )

    private val EXACT_PACKAGE_CATEGORIES: Map<String, SmartCategory> = buildMap {
        // 1. SOCIAL, MESSENGERS & MAIL
        listOf(
            "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
            "tw.nekomimi.nekogram", "org.forkgram.messenger", "com.radolyn.ayugram",
            "ru.oneme.app", "com.whatsapp", "com.whatsapp.w4b", "com.vkontakte.android",
            "com.vk.im", "ru.ok.android", "com.viber.voip", "com.discord",
            "org.thoughtcrime.securesms", "com.instagram.android", "com.instagram.barcelona",
            "com.twitter.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
            "com.snapchat.android", "com.linkedin.android", "com.reddit.frontpage",
            "com.facebook.katana", "com.facebook.orca", "com.skype.raider",
            "us.zoom.videomeetings", "com.google.android.apps.tachyon", "com.google.android.gm",
            "ru.yandex.mail", "ru.mail.mailapp", "com.microsoft.office.outlook",
            "ch.protonmail.android", "com.Slack", "com.microsoft.teams",
            "com.google.android.dialer", "com.google.android.apps.messaging", "com.google.android.contacts",
            "com.samsung.android.dialer", "com.samsung.android.messaging",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.SOCIAL) }

        // 2. FINANCE, BANKS & PAYMENTS (RU/CIS & Global)
        listOf(
            "ru.sberbankmobile", "ru.sberbank.spasibo", "ru.sberbank.sberbankir",
            "com.idamob.tinkoff.android", "ru.tinkoff.investing", "ru.tinkoff.sme",
            "ru.tbank.android", "ru.alfabank.mobile.android", "ru.alfadirect.app",
            "ru.vtb24.mobilebanking.android", "ru.vtb.invest",
            "ru.raiffeisennews", "ru.gazprombank.android.mobilebank.app",
            "com.openbank", "ru.sovcombank.halva.v1", "ru.rosbank.android",
            "ru.rshb.dbo", "ru.psbank.mobile", "ru.mts.money", "com.ozon.fintech.finance",
            "ru.yoomoney.andriod", "ru.yandex.money", "ru.nspk.mirpay", "ru.nspk.sbpay",
            "com.qiwi.wallet", "kz.kaspi.mobile", "kz.halyk.homebank", "by.belarusbank.mbanking",
            "com.paypal.android.p2pmobile", "com.revolut.revolut", "com.wise.android",
            "com.binance.dev", "com.bybit.app", "com.coinbase.android",
            "com.tonhub.wallet", "com.ton_keeper", "io.metamask", "com.wallet.crypto.trustapp",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.FINANCE) }

        // 3. MAPS, TAXI & TRAVEL
        listOf(
            "ru.yandex.yandexmaps", "ru.yandex.yandexnavi", "ru.yandex.taxi", "com.yandex.go",
            "ru.yandex.rasp", "ru.yandex.metro", "ru.yandex.drive",
            "ru.dublgis.dgismobile", "ru.dublgis.dgismobile4",
            "com.google.android.apps.maps", "com.google.android.apps.mapslite",
            "app.organicmaps", "app.organicmaps.beta", "com.mapswithme.maps.pro", "com.mapswithme.maps",
            "net.osmand.plus", "net.osmand", "com.waze", "cz.seznam.mapy",
            "com.generalmagic.magicearth", "com.here.app.maps", "com.huawei.maps.app",
            "menion.android.locus.pro", "menion.android.locus", "com.sygic.aura",
            "ru.maxim.client", "com.citymobil", "com.ubercab", "ee.mtakso.client",
            "com.aviasales", "ru.rzd.pass", "ru.s7.android", "ru.aeroflot.app",
            "ru.mosmetro.metro", "com.whoosh", "ru.urentbike.app", "com.booking", "com.airbnb.android",
            "ru.ostrovok.android", "ru.tutu.tutu_emp",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.MAPS_TRAVEL) }

        // 4. MUSIC, VIDEO, STREAMING & BOOKS
        listOf(
            "ru.yandex.music", "com.vk.music", "com.vk.clips", "com.vk.vkvideo",
            "ru.mts.music", "com.uma.musicvk", "com.zvuk.app",
            "com.spotify.music", "com.apple.android.music", "deezer.android.app", "com.soundcloud.android",
            "com.shazam.android", "com.google.android.youtube", "com.google.android.apps.youtube.music",
            "app.revanced.android.youtube", "app.revanced.android.apps.youtube.music",
            "org.schabi.newpipe", "com.teamsmart.videomanager.tv",
            "ru.kinopoisk", "ru.ivi.client", "ru.more.play", "ru.okko.android", "ru.start.androidmobile",
            "ru.rutube.app", "com.netflix.mediaclient", "tv.twitch.android.app",
            "org.videolan.vlc", "com.mxtech.videoplayer.ad", "com.mxtech.videoplayer.pro",
            "ru.litres.android", "ru.litres.android.readfree", "ru.mybook", "org.readera", "org.coolreader",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.MEDIA) }

        // 5. SHOPPING, DELIVERY & PUBLIC SERVICES (Gosuslugi, Marketplaces)
        listOf(
            "com.wildberries.ru", "ru.ozon.app.android", "ru.beru.android",
            "com.avito.android", "ru.youla", "com.alibaba.aliexpresshd", "ru.aliexpress.buyer",
            "ru.megamarket.marketplace", "ru.lamoda.lite", "com.DNS.shop", "ru.mvideo.app",
            "ru.citilink.app", "ru.goldapple.customers", "ru.letu.preprod",
            "ru.samokat.client", "ru.vkusvill", "com.deliveryclub", "ru.yandex.eda", "ru.lavka.yandex",
            "ru.pyaterochka.app", "ru.perekrestok.app", "com.magnit.client", "com.lenta.app",
            "ru.dodo.pizza", "com.burgerkingrus.mobileapp", "com.rostics.app",
            "ru.rostel", "ru.mos.app", "ru.nalog.fl", "ru.nalog.lknpd",
            "ru.pochta.russianpost", "com.cdek.cdekapp", "ru.boxberry.lk",
            "ru.mts.mymts", "ru.megafon.mlk", "ru.beeline.services", "ru.tele2.mytele2", "ru.yota.android",
            "ru.hh.android",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.SHOPPING_SERVICES) }

        // 6. AI, NOTES, OFFICE & PRODUCTIVITY
        listOf(
            "com.google.android.apps.bard", "com.deepseek.chat", "com.openai.chatgpt",
            "com.anthropic.claude", "ai.perplexity.app", "com.microsoft.copilot",
            "com.yandex.alice", "ru.yandex.searchplugin",
            "com.google.android.keep", "com.google.android.calendar",
            "com.google.android.apps.docs", "com.google.android.apps.docs.editors.docs",
            "com.google.android.apps.docs.editors.sheets", "com.google.android.apps.docs.editors.slides",
            "md.obsidian", "notion.id", "com.todoist", "com.ticktick.task", "com.anydo",
            "com.evernote", "com.microsoft.todos", "com.microsoft.office.word",
            "com.microsoft.office.excel", "com.microsoft.office.officehubrow",
            "com.github.android", "com.termux", "ru.yandex.disk", "com.google.android.apps.nbu.files",
            "com.dropbox.android", "ru.mail.cloud",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.AI_WORK) }

        // 7. PHOTO, CAMERA & DESIGN
        listOf(
            "com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery",
            "com.simplemobiletools.gallery.pro", "org.fossify.gallery",
            "com.adobe.lrmobile", "com.niksoftware.snapseed", "com.canva.editor",
            "com.lemon.lvoverseas", "com.picsart.studio", "com.vsco.cam", "com.pinterest",
        ).forEach { put(it.lowercase(Locale.ROOT), SmartCategory.PHOTO_CREATIVE) }
    }

    fun isBrowserApp(packageName: String, capabilities: SystemAppCapabilitySets = SystemAppCapabilitySets.EMPTY): Boolean {
        val low = packageName.lowercase(Locale.ROOT)
        if (low in KNOWN_BROWSER_PACKAGES) return true
        if (packageName in capabilities.browsers) return true
        return low.contains(".browser") || low.endsWith("browser") || low.contains("firefox") || low.contains("chrome")
    }

    fun querySystemIntentCapabilities(context: Context): SystemAppCapabilitySets = runCatching {
        val pm = context.packageManager
        fun packagesFor(intent: Intent): Set<String> =
            runCatching {
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                    .mapNotNull { it.activityInfo?.packageName }
                    .toSet()
            }.getOrDefault(emptySet())

        val browsers = packagesFor(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE))
        val mapsGeo = packagesFor(Intent(Intent.ACTION_VIEW, Uri.parse("geo:55.7558,37.6173")))
        val sms = packagesFor(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
        val mail = packagesFor(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")))
        val dial = packagesFor(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
        val camera = packagesFor(Intent(MediaStore.ACTION_IMAGE_CAPTURE))

        SystemAppCapabilitySets(
            browsers = browsers,
            mapsGeo = mapsGeo - browsers,
            messagingAndDialer = (sms + mail + dial) - browsers,
            cameraAndGallery = camera - browsers,
        )
    }.getOrDefault(SystemAppCapabilitySets.EMPTY)


    fun isSocialOrMessagingPackage(packageName: String): Boolean {
        val pkgLow = packageName.trim().lowercase(Locale.ROOT)
        if (EXACT_PACKAGE_CATEGORIES[pkgLow] == SmartCategory.SOCIAL) return true
        return containsAny(
            pkgLow,
            "messenger", "chat", "telegram", "challegram", "nekogram", "ayugram",
            "whatsapp", "viber", "dialer", "telecom", "contacts", "messaging", "mms",
            "sms", "mail", "gmail", "outlook", "protonmail", "slack", "teams", "discord", "vk.im",
        )
    }

    fun isFinancePackage(packageName: String, label: String): Boolean {
        val pkgLow = packageName.lowercase(Locale.ROOT)
        if (EXACT_PACKAGE_CATEGORIES[pkgLow] == SmartCategory.FINANCE) return true
        val hay = "$pkgLow ${label.lowercase(Locale.ROOT)}"
        return containsAny(
            hay,
            "bank", "банк", "tbank", "tinkoff", "sber", "сбер", "vtb", "втб",
            "alfa", "альфа", "pay", "wallet", "кошел", "финанс", "kaspi", "yoomoney", "halva",
        )
    }

    fun categorize(
        app: AppEntry,
        customName: String? = null,
        capabilities: SystemAppCapabilitySets = SystemAppCapabilitySets.EMPTY,
    ): SmartCategory {
        val pkgLow = app.packageName.lowercase(Locale.ROOT)
        val labelLow = (customName?.takeIf { it.isNotBlank() } ?: app.label).lowercase(Locale.ROOT)

        // Layer 1: Exact Curated Ecosystem Dictionary + Studio/Zapomin rules
        EXACT_PACKAGE_CATEGORIES[pkgLow]?.let { return it }
        if ("zapomin" in pkgLow || "alot" in pkgLow) return SmartCategory.AI_WORK
        if (pkgLow in KNOWN_BROWSER_PACKAGES) return SmartCategory.TOOLS_SYSTEM

        // Layer 2: OS PackageManager Intent Capabilities
        if (app.packageName in capabilities.mapsGeo) return SmartCategory.MAPS_TRAVEL
        if (app.packageName in capabilities.cameraAndGallery) return SmartCategory.PHOTO_CREATIVE
        if (app.packageName in capabilities.messagingAndDialer) return SmartCategory.SOCIAL

        // Layer 3: Android ApplicationInfo.category metadata
        when (app.category) {
            ApplicationInfo.CATEGORY_GAME -> return SmartCategory.GAMES
            ApplicationInfo.CATEGORY_SOCIAL -> return SmartCategory.SOCIAL
            ApplicationInfo.CATEGORY_MAPS -> return SmartCategory.MAPS_TRAVEL
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> return SmartCategory.MEDIA
            ApplicationInfo.CATEGORY_IMAGE -> return SmartCategory.PHOTO_CREATIVE
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return SmartCategory.AI_WORK
        }

        // Layer 4: Semantic RU + EN Package & Display-Label Stemmer
        val hay = "$pkgLow $labelLow"
        return when {
            containsAny(hay, "bank", "банк", "tbank", "tinkoff", "sber", "сбер", "vtb", "втб", "alfa", "альфа", "pay", "wallet", "кошел", "финанс", "инвест", "invest", "crypto", "trading", "налог", "kaspi") ->
                SmartCategory.FINANCE

            containsAny(hay, "messenger", "мессендж", "chat", "чат", "telegram", "телеграм", "whatsapp", "viber", "mail", "почт", "звонк", "телефон", "контакт", "dialer", "sms", "сообщен", "vkontakte") ->
                SmartCategory.SOCIAL

            containsAny(hay, "maps", "карт", "navi", "навигат", "2gis", "2гис", "dgis", "taxi", "такси", "metro", "метро", "avia", "авиа", "жд", "поезд", "travel", "отел", "маршрут", "транспорт") ->
                SmartCategory.MAPS_TRAVEL

            containsAny(hay, "music", "музык", "video", "видео", "кино", "фильм", "player", "плеер", "radio", "радио", "podcast", "подкаст", "book", "книг", "читалк", "audio", "аудио", "tv", "тв") ->
                SmartCategory.MEDIA

            containsAny(hay, "shop", "market", "маркет", "магазин", "доставк", "delivery", "еда", "food", "госуслуг", "gosuslugi", "почта россии", "аптек", "wildberries", "ozon", "озон", "авито", "avito", "заказ") ->
                SmartCategory.SHOPPING_SERVICES

            containsAny(hay, "camera", "камер", "photo", "фото", "gallery", "галере", "editor", "редактор фото", "коллаж", "canva", "design") ->
                SmartCategory.PHOTO_CREATIVE

            containsAny(hay, "ai ", "gpt", "gemini", "claude", "deepseek", "заметк", "note", "календар", "calendar", "задач", "todo", "task", "doc", "документ", "таблиц", "pdf", "перевод", "translat", "облако", "cloud", "диск") ->
                SmartCategory.AI_WORK

            containsAny(hay, ".game", "games", "игра", "puzzle", "arcade", "chess", "шахмат", "brawl", "roblox", "minecraft", "genshin") ->
                SmartCategory.GAMES

            else -> SmartCategory.TOOLS_SYSTEM
        }
    }

    fun groupIntoSmartFolders(
        apps: List<AppEntry>,
        customNames: Map<String, String>,
        capabilities: SystemAppCapabilitySets = SystemAppCapabilitySets.EMPTY,
        excludedPackages: Set<String> = emptySet(),
    ): List<Pair<SmartCategory, List<AppEntry>>> {
        val eligible = apps.filter { it.packageName !in excludedPackages }
        val grouped = LinkedHashMap<SmartCategory, MutableList<AppEntry>>()
        for (cat in SmartCategory.entries) grouped[cat] = ArrayList()
        for (app in eligible) {
            val cat = categorize(app, customNames[app.packageName], capabilities)
            grouped.getValue(cat).add(app)
        }
        return SmartCategory.entries.mapNotNull { cat ->
            val list = grouped[cat].orEmpty()
            if (list.isNotEmpty()) cat to list else null
        }
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean {
        for (n in needles) {
            if (haystack.contains(n)) return true
        }
        return false
    }
}
