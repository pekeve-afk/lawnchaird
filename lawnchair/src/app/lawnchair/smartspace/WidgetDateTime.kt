package app.lawnchair.smartspace

import android.app.AlertDialog
import android.appwidget.AppWidgetHostView
import android.content.Context
import android.view.View
import app.lawnchair.smartspace.model.SmartspaceTimeFormat
import kotlinx.coroutines.flow.MutableStateFlow

/** Date and time choices that belong to one placed At a Glance widget. */
object WidgetDateTime {
    /** Changes when a widget's choices are edited, so its views redraw. */
    val revision = MutableStateFlow(0)

    fun widgetId(view: View): Int? = generateSequence(view.parent) { it.parent }
        .filterIsInstance<AppWidgetHostView>()
        .firstOrNull()
        ?.appWidgetId

    private fun prefs(context: Context) =
        context.getSharedPreferences("smartspace_widgets", Context.MODE_PRIVATE)

    /** Copies the main settings the first time, then keeps the widget's own values. */
    fun resolve(context: Context, id: Int, global: DateTimeOptions): DateTimeOptions {
        val saved = prefs(context)
        if (!saved.contains("$id:date")) {
            val twentyFour = global.timeFormat is SmartspaceTimeFormat.TwentyFourHourFormat ||
                global.timeFormat is SmartspaceTimeFormat.FollowSystem &&
                android.text.format.DateFormat.is24HourFormat(context)
            saved.edit()
                .putBoolean("$id:date", global.showDate)
                .putBoolean("$id:time", global.showTime)
                .putBoolean("$id:24h", twentyFour)
                .apply()
        }
        return DateTimeOptions(
            saved.getBoolean("$id:date", true),
            saved.getBoolean("$id:time", false),
            if (saved.getBoolean("$id:24h", false)) {
                SmartspaceTimeFormat.TwentyFourHourFormat
            } else {
                SmartspaceTimeFormat.TwelveHourFormat
            },
        )
    }

    fun showDialog(context: Context, id: Int) {
        val keys = arrayOf("date", "time", "24h")
        val saved = prefs(context)
        val checked = BooleanArray(keys.size) { saved.getBoolean("$id:${keys[it]}", false) }
        AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("This widget")
            .setMultiChoiceItems(arrayOf("Show date", "Show time", "24-hour time"), checked) { _, which, on ->
                checked[which] = on
            }
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val edit = saved.edit()
                keys.forEachIndexed { i, key -> edit.putBoolean("$id:$key", checked[i]) }
                edit.apply()
                revision.value++
            }
            .show()
    }
}
