package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/** Home di emergenza: solo viste Android di base, nessun pezzo di Isola che possa rifare lo stesso errore. */
internal fun recoveryHome(activity: Activity, onRetry: () -> Unit, onRetryWithoutWidgets: () -> Unit): View {
    val pm = activity.packageManager
    val density = activity.resources.displayMetrics.density
    fun dp(value: Int) = (value * density).toInt()
    fun open(intent: Intent) { runCatching { activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    val apps = runCatching {
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .filter { it.activityInfo.packageName != activity.packageName }
            .map { it.loadLabel(pm).toString() to it.activityInfo }
            .sortedBy { it.first.lowercase() }
    }.getOrDefault(emptyList())

    return LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(Color.rgb(10, 14, 28))
        setPadding(dp(20), dp(56), dp(20), dp(32))
        addView(TextView(activity).apply {
            setText(R.string.isola_stopped_several_times_your_phone_is)
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(12))
        })
        fun action(@androidx.annotation.StringRes label: Int, run: () -> Unit) = addView(Button(activity).apply {
            setText(label)
            isAllCaps = false
            setOnClickListener { run() }
        })
        action(R.string.retry, onRetry)
        action(R.string.retry_without_widgets, onRetryWithoutWidgets)
        action(R.string.choose_another_launcher) { open(Intent(Settings.ACTION_HOME_SETTINGS)) }
        addView(ListView(activity).apply {
            adapter = object : ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1, apps.map { it.first }) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View =
                    super.getView(position, convertView, parent).also { (it as? TextView)?.setTextColor(Color.WHITE) }
            }
            setOnItemClickListener { _, _, position, _ ->
                val info = apps[position].second
                open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(info.packageName, info.name))
            }
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
    }
}
