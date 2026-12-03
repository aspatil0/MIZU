package com.devinetech.mizu.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devinetech.mizu.MizuActivity
import com.devinetech.mizu.R
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.WidgetState
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.widgetState
import com.devinetech.mizu.notifications.AddWaterReceiver
import com.devinetech.mizu.ui.components.livingBitmap
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/*
 * Mizu on the home screen, in two sizes: 2 x 2 (Mizu and today's %) and 4 x 2 (Mizu, ml of the
 * goal, the streak and a +250 ml button). It reads the saved data only, so it works for guests
 * and offline. It's refreshed after every drink, while the app is open, and every 30 minutes.
 */

private val Sky = Color(0xFFE1F1FF)
private val Navy = Color(0xFF0B2A5B)
private val Muted = Color(0xFF3F5A7A)
private val Blue = Color(0xFF1F6FE0)

abstract class MizuWidget(private val wide: Boolean) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext
        val repo = MizuRepository(app)
        val first = repo.data.first()
        provideContent {
            val data by repo.data.collectAsState(first)
            val state = widgetState(data, ZonedDateTime.now())
            val face = remember(state.living) { livingBitmap(app, state.living, 192) }
            WidgetContent(state, face, wide)
        }
    }

    companion object {
        /** Draws both widgets again. Does nothing if none is on the home screen. */
        suspend fun refresh(context: Context) {
            runCatching {
                SmallWidget().updateAll(context)
                WideWidget().updateAll(context)
            }
        }

        /** Whether any Mizu widget is on the home screen. */
        fun anyPlaced(context: Context): Boolean = runCatching {
            val manager = AppWidgetManager.getInstance(context)
            listOf(SmallWidgetReceiver::class.java, WideWidgetReceiver::class.java).any {
                manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty()
            }
        }.getOrDefault(false)
    }
}

class SmallWidget : MizuWidget(wide = false)
class WideWidget : MizuWidget(wide = true)

@Composable
private fun WidgetContent(state: WidgetState, face: Bitmap?, wide: Boolean) {
    val context = LocalContext.current
    Box(
        GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Sky))
            .cornerRadius(24.dp)
            .clickable(actionStartActivity<MizuActivity>())
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!state.ready) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Face(face, 72)
                Text(context.getString(R.string.widget_open), style = TextStyle(color = ColorProvider(Navy), fontSize = 13.sp))
            }
        } else if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Face(face, 96)
                Spacer(GlanceModifier.width(12.dp))
                Column {
                    Text(
                        "${formatMl(state.ml)} / ${formatMl(state.goalMl)} ml",
                        style = TextStyle(color = ColorProvider(Navy), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "${state.percent}% · 🔥 ${state.streak}",
                        style = TextStyle(color = ColorProvider(Muted), fontSize = 14.sp)
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Button(
                        context.getString(R.string.action_add_water),
                        onClick = actionRunCallback<AddWaterAction>(),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = ColorProvider(Blue), contentColor = ColorProvider(Color.White)
                        )
                    )
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Face(face, 84)
                Text(
                    "${state.percent}%",
                    style = TextStyle(color = ColorProvider(Navy), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun Face(face: Bitmap?, size: Int) {
    val provider = if (face != null) ImageProvider(face) else ImageProvider(R.drawable.ic_launcher_fg)
    Image(provider, contentDescription = null, modifier = GlanceModifier.size(size.dp))
}

/** The widget's +250 ml: the same rules as the notification button (double taps, the daily cap). */
class AddWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        AddWaterReceiver.addWater(context.applicationContext)
    }
}

open class MizuWidgetReceiver(widget: GlanceAppWidget) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = widget

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!MizuWidget.anyPlaced(context)) WidgetWorker.cancel(context)
    }
}

class SmallWidgetReceiver : MizuWidgetReceiver(SmallWidget())
class WideWidgetReceiver : MizuWidgetReceiver(WideWidget())

/** Redraws the widgets every 30 minutes, so Mizu's mood follows the time of day. */
class WidgetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        MizuWidget.refresh(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "widget_refresh"

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NAME, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetWorker>(30, TimeUnit.MINUTES).build()
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
        }
    }
}
