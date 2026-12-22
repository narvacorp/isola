package com.example.launcher

import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

/** Widget di un'altra app; [page] e il nome della pagina che lo ospita. */
@Immutable
data class SystemWidget(val id: Int, val heightDp: Int, val page: String = HOME_PAGE)

const val HOME_PAGE = "HOME"
const val WIDGETS_PAGE = "WIDGETS"

internal fun encodeSystemWidgets(widgets: List<SystemWidget>): String = widgets.joinToString("|") { "${it.id}:${it.heightDp}:${it.page}" }

internal fun decodeSystemWidgets(raw: String?): List<SystemWidget> = raw.orEmpty().split("|").mapNotNull {
    val fields = it.split(':')
    val id = fields[0].toIntOrNull() ?: return@mapNotNull null
    // I widget salvati prima delle pagine stavano tutti in home.
    SystemWidget(id, (fields.getOrNull(1)?.toIntOrNull() ?: 180).coerceIn(60, 600), fields.getOrNull(2)?.ifBlank { null } ?: HOME_PAGE)
}.distinctBy { it.id }

/** I widget di una pagina che non c'e piu passano nella pagina dei widget: nessuno resta nascosto. */
internal fun rehomeWidgets(widgets: List<SystemWidget>, pages: List<CustomPage>): List<SystemWidget> {
    val alive = pages.mapTo(mutableSetOf()) { it.id }
    return widgets.map { if (it.page.startsWith("p_") && it.page !in alive) it.copy(page = WIDGETS_PAGE) else it }
}

/** Sposta un widget fra quelli della sua pagina, senza toccare le altre. */
internal fun moveSystemWidget(widgets: List<SystemWidget>, id: Int, delta: Int): List<SystemWidget> {
    val moved = widgets.firstOrNull { it.id == id } ?: return widgets
    val places = widgets.indices.filter { widgets[it].page == moved.page }
    val at = places.indexOfFirst { widgets[it].id == id }
    val target = places.getOrNull(at + delta) ?: return widgets
    return widgets.toMutableList().also { it[places[at]] = widgets[target]; it[target] = moved }
}

private const val HOST_ID = 0x15A
private const val REQUEST_CONFIGURE = 0x15B
private const val STATE_PENDING = "isola_pending_widget"
private const val STATE_PAGE = "isola_pending_page"

/** I widget Android veri: scelta, consenso, configurazione e disegno. Aggiornamenti solo a home visibile. */
class SystemWidgets(private val activity: ComponentActivity, private val onAdded: (SystemWidget, AppWidgetProviderInfo) -> Unit) {
    // Rimandati: nel costruttore della Activity il contesto non esiste ancora.
    private val manager by lazy { AppWidgetManager.getInstance(activity.applicationContext) }
    private val host by lazy { IsolaWidgetHost(activity.applicationContext) }
    private val views = mutableMapOf<Int, IsolaWidgetView>()
    /** Letto da [view]: quando cambia, la home ridisegna i widget. */
    private var generation by mutableIntStateOf(0)
    // In attesa di consenso o configurazione: sopravvive alla ricreazione della schermata.
    private var pending = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingPage = HOME_PAGE

    private val bind = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) configure() else discard()
    }

    init {
        activity.savedStateRegistry.registerSavedStateProvider(STATE_PENDING) {
            android.os.Bundle().apply { putInt(STATE_PENDING, pending); putString(STATE_PAGE, pendingPage) }
        }
    }

    fun restore() {
        activity.savedStateRegistry.consumeRestoredStateForKey(STATE_PENDING)
            ?.let {
                pending = it.getInt(STATE_PENDING, AppWidgetManager.INVALID_APPWIDGET_ID)
                pendingPage = it.getString(STATE_PAGE) ?: HOME_PAGE
            }
    }

    private val handler = Handler(Looper.getMainLooper())

    fun start() {
        // App aggiornate o disinstallate mentre la home era coperta: la vista vecchia non vale piu.
        val gone = views.keys.filter { runCatching { manager.getAppWidgetInfo(it) }.getOrNull() == null }
        gone.forEach(views::remove)
        if (gone.isNotEmpty()) generation++
        listen(attempt = 0)
    }

    private fun listen(attempt: Int) {
        runCatching { host.startListening() }.onFailure {
            Log.w("Isola", "Ascolto dei widget non riuscito", it)
            if (attempt < 3) handler.postDelayed({ listen(attempt + 1) }, 2_000L shl attempt)
        }
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        runCatching { host.stopListening() }
    }

    /** Senza widget salvati non tocca nulla: preferenze azzerate non devono cancellare widget ancora validi. */
    fun reconcile(saved: List<SystemWidget>) {
        if (saved.isEmpty()) return
        val known = saved.mapTo(mutableSetOf(pending)) { it.id }
        runCatching { host.appWidgetIds.filterNot(known::contains).forEach(host::deleteAppWidgetId) }
    }

    fun providers(): List<AppWidgetProviderInfo> = manager.installedProviders
        .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }

    fun label(info: AppWidgetProviderInfo): String = info.loadLabel(activity.packageManager)

    fun add(info: AppWidgetProviderInfo, page: String) {
        discard()
        pendingPage = page
        pending = host.allocateAppWidgetId()
        if (manager.bindAppWidgetIdIfAllowed(pending, info.profile, info.provider, null)) return configure()
        bind.launch(
            Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
        )
    }

    private fun configure() {
        val info = manager.getAppWidgetInfo(pending) ?: return discard()
        val optional = Build.VERSION.SDK_INT >= 28 &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        if (info.configure == null || optional) return finish()
        runCatching { host.startAppWidgetConfigureActivityForResult(activity, pending, 0, REQUEST_CONFIGURE, null) }
            .onFailure { discard() }
    }

    fun onActivityResult(requestCode: Int, resultCode: Int) {
        if (requestCode == REQUEST_CONFIGURE) if (resultCode == Activity.RESULT_OK) finish() else discard()
    }

    private fun finish() {
        val id = pending
        pending = AppWidgetManager.INVALID_APPWIDGET_ID
        val info = manager.getAppWidgetInfo(id) ?: return
        val density = activity.resources.displayMetrics.density
        onAdded(SystemWidget(id, (info.minHeight / density).toInt().coerceIn(90, 420), pendingPage), info)
    }

    private fun discard() {
        if (pending != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pending)
        pending = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    fun delete(id: Int) {
        views.remove(id)
        host.deleteAppWidgetId(id)
    }

    /** null se l'app del widget e stata disinstallata o il widget non si lascia creare. */
    fun view(id: Int): AppWidgetHostView? = views[id].takeIf { generation >= 0 } ?: runCatching {
        manager.getAppWidgetInfo(id)?.let { info ->
            (host.createView(activity.applicationContext, id, info) as IsolaWidgetView).also {
                it.setPadding(0, 0, 0, 0)
                views[id] = it
            }
        }
    }.onFailure { Log.w("Isola", "Widget $id non creato", it) }.getOrNull()

    fun resize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) = runCatching {
        if (Build.VERSION.SDK_INT >= 31) {
            view.updateAppWidgetSize(android.os.Bundle(), listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
        } else {
            @Suppress("DEPRECATION")
            view.updateAppWidgetSize(null, widthDp, heightDp, widthDp, heightDp)
        }
    }.onFailure { Log.w("Isola", "Misura del widget rifiutata", it) }

    fun onLongPress(view: AppWidgetHostView, action: () -> Unit) { (view as? IsolaWidgetView)?.longPress = action }
}

private class IsolaWidgetHost(context: Context) : AppWidgetHost(context, HOST_ID) {
    override fun onCreateView(context: Context, id: Int, info: AppWidgetProviderInfo?): AppWidgetHostView = IsolaWidgetView(context)
}

/** Lascia i tocchi al widget, ma la pressione lunga resta alla home. */
@SuppressLint("ViewConstructor")
private class IsolaWidgetView(context: Context) : AppWidgetHostView(context) {
    var longPress: (() -> Unit)? = null
    private var fired = false
    private var downX = 0f
    private var downY = 0f
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val check = Runnable { fired = true; longPress?.invoke() }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                fired = false
                downX = event.x
                downY = event.y
                postDelayed(check, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> if (abs(event.x - downX) > slop || abs(event.y - downY) > slop) removeCallbacks(check)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(check)
        }
        return super.dispatchTouchEvent(event) || event.actionMasked == MotionEvent.ACTION_DOWN
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = fired || super.onInterceptTouchEvent(event)

    override fun onDetachedFromWindow() {
        removeCallbacks(check)
        super.onDetachedFromWindow()
    }
}
