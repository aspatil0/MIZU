package com.devinetech.mizu.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.ColorFilter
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
import com.devinetech.mizu.data.AppTheme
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
            if (state.focus) {
                val dark = when (state.theme) {
                    AppTheme.DARK -> true
                    AppTheme.LIGHT -> false
                    AppTheme.SYSTEM -> (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                        Configuration.UI_MODE_NIGHT_YES
                }
                val ring = remember(state.percent, dark) { focusRingBitmap(state.percent, dark) }
                FocusWidgetContent(state, ring, wide, dark)
            } else {
                val face = remember(state.living) { livingBitmap(app, state.living, 192) }
                WidgetContent(state, face, wide)
            }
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

/** Focus's widget colours: its dark and light surfaces, with the aqua accent. */
private class FocusWidgetColors(dark: Boolean) {
    val surface = Color(if (dark) 0xFF101318 else 0xFFFFFFFF)
    val text = Color(if (dark) 0xFFF2F5F9 else 0xFF0B1F3A)
    val muted = Color(if (dark) 0xFF8A94A3 else 0xFF5B6B80)
    // The orange, with dark ink: white on it would be too faint.
    val button = Color(0xFFFF7A1A)
    val onButton = Color(0xFF1A0B00)
}

/** Focus: a ring with today's percent, and in the wide one ml of the goal, the streak and +250 ml. */
@Composable
private fun FocusWidgetContent(state: WidgetState, ring: Bitmap, wide: Boolean, dark: Boolean) {
    val context = LocalContext.current
    val c = FocusWidgetColors(dark)
    Box(
        GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(c.surface))
            .cornerRadius(16.dp)
            .clickable(actionStartActivity<MizuActivity>())
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!state.ready) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    ImageProvider(R.drawable.sym_drop), contentDescription = null, modifier = GlanceModifier.size(40.dp),
                    colorFilter = ColorFilter.tint(ColorProvider(c.button))
                )
                Text(context.getString(R.string.widget_open), style = TextStyle(color = ColorProvider(c.text), fontSize = 13.sp))
            }
        } else if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RingWithPercent(ring, state.percent, 92, c)
                Spacer(GlanceModifier.width(14.dp))
                Column {
                    Text(
                        "${formatMl(state.ml)} / ${formatMl(state.goalMl)} ml",
                        style = TextStyle(color = ColorProvider(c.text), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        context.getString(R.string.focus_streak_label, state.streak),
                        style = TextStyle(color = ColorProvider(c.muted), fontSize = 13.sp)
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Button(
                        context.getString(R.string.action_add_water),
                        onClick = actionRunCallback<AddWaterAction>(),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = ColorProvider(c.button), contentColor = ColorProvider(c.onButton)
                        )
                    )
                }
            }
        } else {
            RingWithPercent(ring, state.percent, 104, c)
        }
    }
}

@Composable
private fun RingWithPercent(ring: Bitmap, percent: Int, size: Int, c: FocusWidgetColors) {
    Box(GlanceModifier.size(size.dp), contentAlignment = Alignment.Center) {
        Image(ImageProvider(ring), contentDescription = null, modifier = GlanceModifier.size(size.dp))
        Text("$percent %", style = TextStyle(color = ColorProvider(c.text), fontSize = 18.sp, fontWeight = FontWeight.Bold))
    }
}

/**
 * Focus's progress ring as a picture, since widgets can't draw arcs: a track and an aqua-to-blue
 * arc from the top. Used by the widget and its screenshot.
 */
internal fun focusRingBitmap(percent: Int, dark: Boolean, px: Int = 240): Bitmap {
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val stroke = px * 0.09f
    val r = (px - stroke) / 2f
    val c = px / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = (if (dark) 0xFF1D232C else 0xFFE3EAF3).toInt()
    }
    canvas.drawCircle(c, c, r, paint)
    val sweep = 360f * percent.coerceIn(0, 100) / 100f
    if (sweep > 0f) {
        val aqua = 0xFF3D8BFF.toInt()
        val blue = 0xFF1F6BFF.toInt()
        paint.shader = SweepGradient(c, c, intArrayOf(aqua, blue), null)
        canvas.save()
        canvas.rotate(-90f, c, c)
        canvas.drawArc(RectF(c - r, c - r, c + r, c + r), 0f, sweep, false, paint)
        canvas.restore()
        // Round ends as dots, each in its own colour (a round cap would take the gradient's far end).
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        dot.color = aqua
        canvas.drawCircle(c, c - r, stroke / 2, dot)
        val t = sweep / 360f
        dot.color = ColorUtils.blendARGB(aqua, blue, t)
        val angle = Math.toRadians(sweep - 90.0)
        canvas.drawCircle(c + r * Math.cos(angle).toFloat(), c + r * Math.sin(angle).toFloat(), stroke / 2, dot)
    }
    return bitmap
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
