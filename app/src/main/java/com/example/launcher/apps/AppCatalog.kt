package com.example.launcher.apps

import android.content.pm.ApplicationInfo
import android.os.Build
import com.example.launcher.AppCategory

/**
 * Categoria di un'app. Prima il catalogo curato (per nome o prefisso di pacchetto, vince il piu lungo), poi la
 * categoria dichiarata dall'app, infine poche parole chiave prudenti: meglio "Altre app" di una pagina sbagliata.
 */
object AppCatalog {
    private val entries: Map<String, AppCategory> = buildMap {
        fun add(category: AppCategory, packages: String) =
            packages.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { put(it, category) }

        add(AppCategory.COMMUNICATION, """
            com.whatsapp org.telegram.messenger org.thoughtcrime.securesms ch.protonmail.android it.aruba.pec.mobile
            com.google.android.apps.messaging com.google.android.apps.dynamite com.google.android.apps.tachyon
            com.google.android.gm com.google.android.contacts com.google.android.dialer com.discord com.viber.voip
            com.microsoft.office.outlook com.skype.raider""")
        add(AppCategory.SOCIAL, """
            com.linkedin.android com.facebook com.instagram com.twitter.android com.reddit.frontpage com.pinterest
            com.zhiliaoapp.musically com.snapchat.android com.tencent.mm""")
        add(AppCategory.AI, """
            ai. com.anthropic. com.openai. com.deepseek. com.moonshot.kimichat com.google.android.apps.bard
            com.google.ai.edge.gallery com.google.android.apps.labs com.google.android.apps.googleassistant
            com.lenovo.qira com.microsoft.copilot com.deepl.mobiletranslator""")
        add(AppCategory.NEWS, """
            com.google.android.apps.magazines com.Meteosolutions.Meteo3b com.inmobi.weather cz.ackee.ventusky
            it.ansa it.rcs.corriere it.repubblica com.ilsole24ore it.sky.tg24 tunein.player""")
        add(AppCategory.MEDIA, """
            com.spotify.music com.shazam.android com.amazon.mp3 com.google.android.apps.youtube.music
            com.google.android.music com.ventismedia.android.mediamonkey org.videolan.vlc com.netflix.mediaclient
            com.amazon.avod.thirdpartyclient com.amazon.storm.lightning.client.aosp com.disney.disneyplus com.wbd.stream com.nowtv.it
            com.crunchyroll.crunchyroid com.justwatch.justwatch it.fabbricadigitale.android.videomediaset it.la7.it
            it.rainet tv.pluto.android com.google.android.youtube com.google.android.videos
            com.google.android.apps.photos com.amazon.clouddrive.photos com.motorola.camera com.niksoftware.snapseed
            np.com.njs.autophotos com.google.android.apps.books com.ultimateguitar.tabs com.songsterr
            org.cohortor.gstrings org.narvacorp.narvaltuner com.motorola.audiorecorder""")
        add(AppCategory.PRODUCTIVITY, """
            com.microsoft.office com.microsoft.teams com.google.android.apps.docs com.google.android.apps.tasks
            com.google.android.keep com.google.android.calendar com.adobe. com.dropbox.android
            com.pdfeditor.pdfeditorandriod org.coursera.android com.github.android com.motorola.stylus
            it.aruba.pec.firmadigitale com.google.android.apps.translate com.google.android.apps.photos.scanner
            com.netlorU notion.id com.yourvoice.ccApp""")
        add(AppCategory.FINANCE, """
            com.americanexpress. com.bbva.italy com.paypal.android com.revolut.revolut com.unicredit it.ing.banking
            com.google.android.apps.walletnfcrel posteitaliane.posteapp.apppostepay it.nexi com.satispay
            it.PellegriniCard.GruppoPellegrini""")
        add(AppCategory.PUBLIC_SERVICES, """
            it.pagopa.io.app it.ipzs. it.inps. it.gov. posteitaliane.posteapp.appposteid com.posteitaliane.spim
            eu.europa. it.laziocrea. it.roma.comune it.aruba.pec.mobile.otp it.acea.energia it.enel""")
        add(AppCategory.TRAVEL, """
            com.google.android.apps.maps com.waze com.google.earth com.google.android.street com.booking
            com.expedia.bookings com.trivago com.kayak.android net.skyscanner com.lynxspa.prontotreno it.italotreno
            it.roma.atac.mobile net.pluservice.myCicero uk.co.novaware.telepass.android net.easypark.android
            it.aci.informatica.ACISpace com.car2go com.limebike com.ridedott.rider taxi.android.client com.ubercab
            com.leasys.leasysgo com.saicmotor.iov.europe it.metasystem.metatrakplus com.airbnb.android com.chartcross.gpstest""")
        add(AppCategory.SHOPPING, """
            com.amazon.mShop com.alibaba.aliexpresshd com.ebay.mobile com.einnovation.temu com.action.consumerapp
            com.adeo.android.app com.ingka.ikea.app com.lidl. it.esselunga. it.dm.dmgo it.mediamarket.mediaworld
            com.uniqlo de.thomann it.payback.client.android com.app.tgtg com.deliveroo.orderapp com.justeat.app.it
            com.mcdonalds.mobileapp com.lafourchette it.dedem.impressme yqtrack.app com.brightstripe.parcels
            com.idealista.android it.immobiliare.android com.vinted""")
        add(AppCategory.HEALTH, """
            it.docplanner com.drfeel com.gympass com.huami.watch com.xiaomi.wearable com.ucbm.myhospital
            it.previmedical. com.google.android.apps.wellbeing com.google.android.apps.fitness
            com.aistudio.nightguardsleep com.aistudio.mytrackerpro""")
        add(AppCategory.HOME_DEVICES, """
            com.amazon.dee.app com.google.android.apps.chromecast.app com.afar.osaio com.amazon.tails
            com.ants360.yicamera com.dlink.mydlinkunified com.immediasemi.android.blink com.nothing.smartcenter
            com.tplink. com.tuya.smartlife com.verisure. com.vson.smarthome com.xiaomi.smarthome
            techlife.qh.com.techlifepro com.fimi.app.gh2 com.threedrop.three_drop
            com.motorola.motobuds com.facebook.stella com.facebook.aura io.homeassistant.companion""")
        add(AppCategory.TOOLS, """
            org.narvacorp.
            com.android.settings com.android.vending com.android.chrome com.brave. com.microsoft.emmx
            org.torproject.torbrowser abdelrahman.wifianalyzerpro com.epson. epson.print jp.co.canon
            com.frogtosea.tinyPrint ru.a402d.rawbtprinter com.google.android.apps.adm
            com.google.android.apps.authenticator2 com.google.android.apps.credentialmanager
            com.google.android.apps.nbu.files com.google.android.apps.subscriptions.red com.google.android.calculator
            com.google.android.deskclock com.google.android.googlequicksearchbox com.google.ar.lens
            com.google.android.stardroid com.google.audio.hearing com.google.android.webview com.iliad.network
            it.iliad it.very.mobile com.microsoft.appmanager com.microsoft.rdc com.motorola. com.overlook.android.fing
            com.realvnc.viewer.android com.sonelli.juicessh com.tailscale.ipn com.teamviewer. com.windscribe.vpn
            com.wireguard.android org.zwanoo.android.speedtest com.google.android.apps.m4b""")
        add(AppCategory.GAMES, "com.n3twork.tetris burraco. com.supercell. com.king.")
    }

    /** App di Google per la pagina dedicata: qualunque sia la loro categoria. */
    fun isGoogle(packageName: String): Boolean =
        packageName.startsWith("com.google.") || packageName == "com.android.chrome" || packageName == "com.android.vending"

    fun categoryOf(info: ApplicationInfo?, packageName: String, label: String): AppCategory =
        curated(packageName) ?: declared(info) ?: byKeyword("$packageName $label".lowercase()) ?: AppCategory.OTHER

    internal fun curated(packageName: String): AppCategory? {
        var end = packageName.length
        while (end > 0) {
            // Sia "com.lidl" sia "com.lidl." valgono per com.lidl.eci: mai per com.lidlaltro.
            val prefix = packageName.substring(0, end)
            entries[prefix]?.let { return it }
            entries["$prefix."]?.let { return it }
            end = packageName.lastIndexOf('.', end - 1)
        }
        return null
    }

    private fun declared(info: ApplicationInfo?): AppCategory? {
        if (Build.VERSION.SDK_INT < 26 || info == null) return null
        return when (info.category) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_NEWS -> AppCategory.NEWS
            ApplicationInfo.CATEGORY_MAPS -> AppCategory.TRAVEL
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
            else -> null
        }
    }

    private fun byKeyword(text: String): AppCategory? = when {
        listOf("banca", "banking", "wallet").any { it in text } -> AppCategory.FINANCE
        listOf("dialer", "messag", "mail").any { it in text } -> AppCategory.COMMUNICATION
        listOf("music", "video", "camera", "gallery", "foto").any { it in text } -> AppCategory.MEDIA
        listOf("notizie", "giornale", "meteo", "weather").any { it in text } -> AppCategory.NEWS
        listOf("vpn", "calcol", "clock", "printer", "stampa").any { it in text } -> AppCategory.TOOLS
        else -> null
    }
}
