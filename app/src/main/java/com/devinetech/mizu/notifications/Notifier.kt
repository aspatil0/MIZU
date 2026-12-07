package com.devinetech.mizu.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devinetech.mizu.MizuActivity
import com.devinetech.mizu.R
import com.devinetech.mizu.ui.components.badgeBitmap
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.isFocus
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.Facts
import com.devinetech.mizu.data.FixedReminder
import com.devinetech.mizu.data.IslandSpots
import com.devinetech.mizu.data.islandStage
import com.devinetech.mizu.data.IslandNotice
import com.devinetech.mizu.data.IslandNoticeKind
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.Tone
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.islandName
import com.devinetech.mizu.data.lineValues
import com.devinetech.mizu.data.livingStateFor
import com.devinetech.mizu.data.moodFor
import com.devinetech.mizu.data.pickLine
import com.devinetech.mizu.data.reminderTone
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.characters.ArtFit
import com.devinetech.mizu.ui.characters.BuddyImages
import com.devinetech.mizu.ui.components.livingBitmap
import java.time.LocalDateTime
import java.time.ZonedDateTime
import kotlin.random.Random

/** Builds and shows every notification. The rules for when to show one live in data/Reminders.kt. */
class Notifier(
    context: Context,
    private val repo: MizuRepository,
    private val random: Random = Random.Default
) {

    private val app = context.applicationContext
    private val manager = NotificationManagerCompat.from(app)

    suspend fun showWater(data: AppData, now: LocalDateTime = LocalDateTime.now()) {
        // A grumpy, thirsty or greyed-out Mizu says so. Otherwise the tone follows the time of day.
        val kind = moodLines(moodFor(data, ZonedDateTime.now())) ?: when (data.reminderTone(now)) {
            Tone.CHEERFUL -> LineKind.CHEERFUL
            Tone.PLEADING -> LineKind.PLEADING
            Tone.DRAMATIC -> LineKind.DRAMATIC
        }
        val voice = data.reminders.voice
        val (titles, lines) = reminderArrays(voice, kind)
        val text = data.pick("water", lines)
        // About one reminder in three also brings a fact, shown when it's expanded. The facts are
        // only in English, so they'd look out of place in the other voices.
        val fact = if (voice == ReminderVoice.ENGLISH && random.nextInt(3) == 0) Facts.water.random(random) else null
        val expanded = if (fact == null) text else text + "\n\n" + app.getString(R.string.did_you_know, fact)
        post(ID_WATER, base(data, CHANNEL_WATER, data.pick("water_title", titles), text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expanded))
            .withWaterProgress(data)
            .addAction(addWaterAction())
            .build())
    }

    suspend fun showFixed(data: AppData, reminder: FixedReminder) {
        val meal = reminder.meal
        if (meal == null) showStreakSaver(data) else showMeal(data, reminder, meal)
    }

    private suspend fun showMeal(data: AppData, reminder: FixedReminder, meal: MealType) {
        val (titles, lines) = reminderArrays(
            data.reminders.voice,
            when (reminder) {
                FixedReminder.BREAKFAST -> LineKind.BREAKFAST
                FixedReminder.LUNCH -> LineKind.LUNCH
                else -> LineKind.DINNER
            }
        )
        val key = meal.name
        post(ID_MEAL, base(data, CHANNEL_MEALS, data.pick("${key}_title", titles), data.pick(key, lines), meal)
            .addAction(addMealAction(meal))
            .build())
    }

    private suspend fun showStreakSaver(data: AppData) {
        val values = data.lineValues()
        val voice = data.reminders.voice
        val (titles, lines) = reminderArrays(voice, if (values.streak > 0) LineKind.STREAK else LineKind.NEW_STREAK)
        val text = data.pick("streak", lines) + " " + values.fill(app.getString(missingWaterLine(voice)))
        post(ID_STREAK, base(data, CHANNEL_STREAK, data.pick("streak_title", titles), text)
            .withWaterProgress(data)
            .addAction(addWaterAction())
            .build())
    }

    /** Swaps the reminder for a quiet confirmation after "+250 ml", so the tap feels answered. */
    fun showLogged(data: AppData, tooMuch: Boolean = false) {
        manager.cancel(ID_STREAK)
        val values = data.lineValues()
        val done = values.leftMl == 0
        val (title, text) = when {
            tooMuch -> R.string.too_much_title to R.string.too_much_text
            done -> R.string.goal_title to R.string.goal_text
            else -> R.string.logged_title to R.string.logged_text
        }
        val builder = update(data, title, text)
        // A finished goal has a celebration waiting in the app, and a warning needs time to read.
        if (!done && !tooMuch) builder.setTimeoutAfter(6_000)
        post(ID_WATER, builder.build())
    }

    /** A notification can't show a dialog, so its own button is the "Yes". Ignoring it means no. */
    fun askIfReallyDrunk(data: AppData) = post(
        ID_WATER,
        update(data, R.string.burst_title, R.string.burst_text)
            .addAction(addWaterAction(confirmed = true))
            .build()
    )

    fun showDailyCap(data: AppData) =
        post(ID_WATER, update(data, R.string.cap_title, R.string.cap_text).build())

    private fun update(data: AppData, @StringRes title: Int, @StringRes text: Int): NotificationCompat.Builder {
        val values = data.lineValues()
        return base(
            data, CHANNEL_UPDATES, values.fill(app.getString(title)), values.fill(app.getString(text))
        ).withWaterProgress(data).setSilent(true)
    }

    /** News from the island, with the buddy, the island or the new thing as its picture. */
    fun showIsland(data: AppData, notice: IslandNotice, text: String) {
        val picture = when (notice.kind) {
            IslandNoticeKind.RETURN -> buddyIcon(Buddies.byId(notice.buddy.orEmpty()))
            IslandNoticeKind.GREW -> artIcon(IslandSpots.wetArt(data.islandStage()))
            IslandNoticeKind.DEPARTED -> artIcon(IslandSpots.dryArt(data.islandStage()))
            IslandNoticeKind.SCARED -> artIcon(IslandSpots.wetArt(data.islandStage()))
        }
        val name = data.islandName().let { app.getString(it.id, *it.args) }
        post(ID_ISLAND, base(data, CHANNEL_ISLAND, name, text).setLargeIcon(picture).build())
    }

    /** The middle of a painted island scene, as a square large icon. Decoded small, to stay light. */
    private fun artIcon(art: Int): Bitmap? = runCatching {
        val size = 256
        val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = 3 }
        val source = android.graphics.BitmapFactory.decodeResource(app.resources, art, options) ?: return@runCatching null
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        // The island sits in the middle of the tall painting: take a square around it.
        val side = source.width
        val top = (source.height * 0.48f - side / 2f).toInt().coerceIn(0, source.height - side)
        Canvas(bitmap).drawBitmap(
            source, android.graphics.Rect(0, top, side, top + side), RectF(0f, 0f, size.toFloat(), size.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        bitmap
    }.getOrNull()

    /** "You earned <badge>! 🏅 Tap to see it.", with the medallion. Opening the app shows its unlock screen. */
    fun showCelebration(data: AppData, badge: String) {
        val def = badgeDef(badge) ?: return
        post(ID_BADGE, base(data, CHANNEL_UPDATES, app.getString(R.string.badge_notify_title, def.name), app.getString(R.string.badge_notify_text))
            .setLargeIcon(runCatching { badgeBitmap(app, def) }.getOrNull() ?: livingBitmap(app, LivingState.CELEBRATE))
            .build())
    }

    fun cancelAll() = manager.cancelAll()

    // ---- Building blocks ----

    /** Picks and fills in a line, and remembers it so the next one is different. */
    private suspend fun AppData.pick(key: String, @ArrayRes lines: Int): String {
        val values = lineValues()
        val line = pickLine(app.resources.getStringArray(lines).toList(), lastReminderLines[key], values.streak, random)
        repo.update { it.copy(lastReminderLines = it.lastReminderLines + (key to line)) }
        return values.fill(line)
    }

    private fun base(
        data: AppData, channel: String, title: String, text: String, openMeal: MealType? = null
    ): NotificationCompat.Builder {
        val buddy = data.todayBuddy()
        // Focus shows no characters: just the drop and its aqua.
        val focus = data.isFocus
        return NotificationCompat.Builder(app, channel)
            .setSmallIcon(R.drawable.ic_stat_drop)
            .setColor(if (focus) FOCUS_AQUA else buddy.accent.toInt())
            .apply { if (!focus) setLargeIcon(livingBitmap(app, livingStateFor(data, ZonedDateTime.now())) ?: buddyIcon(buddy)) }
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(openMeal))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
    }

    private fun NotificationCompat.Builder.withWaterProgress(data: AppData): NotificationCompat.Builder {
        val log = data.todayLog() ?: return this
        return setProgress(log.waterGoalMl, log.hydrationMl.coerceAtMost(log.waterGoalMl), false)
    }

    private fun addWaterAction(confirmed: Boolean = false) = NotificationCompat.Action.Builder(
        R.drawable.ic_stat_drop,
        app.getString(if (confirmed) R.string.action_confirm_water else R.string.action_add_water),
        PendingIntent.getBroadcast(
            // Different request codes, so the plain button never inherits the confirmation.
            app, if (confirmed) 1 else 0,
            Intent(app, AddWaterReceiver::class.java)
                .setAction(AddWaterReceiver.ACTION)
                .putExtra(AddWaterReceiver.EXTRA_CONFIRMED, confirmed),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    ).build()

    /** Opens the app on the right meal: choosing the food needs a real screen. */
    private fun addMealAction(meal: MealType) = NotificationCompat.Action.Builder(
        R.drawable.ic_stat_drop, app.getString(R.string.action_add_meal), openApp(meal)
    ).build()

    private fun openApp(meal: MealType?): PendingIntent {
        val intent = Intent(app, MizuActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (meal != null) intent.putExtra(MizuActivity.EXTRA_MEAL, meal.name)
        // The request code keeps the meals' intents from overwriting one another.
        return PendingIntent.getActivity(
            app, 100 + (meal?.ordinal ?: -1), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** The buddy on a soft circle in its own colour. */
    internal fun buddyIcon(buddy: Buddy): Bitmap? = runCatching {
        val size = 256
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = buddy.accent.toInt()
            alpha = 90
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        val h = (size * 0.86f).toInt()
        val w = h * 100 / 120
        val left = (size - w) / 2
        val top = (size - h) / 2
        val picture = BuddyImages.loadNow(app, buddy.id, BuddyImages.sizeFor(size))
        if (picture != null) {
            val fit = ArtFit(picture.width, picture.height)
            val unit = h / 120f
            val x = left + fit.left * unit
            val y = top + fit.top * unit
            paint.alpha = 255
            paint.isFilterBitmap = true
            canvas.drawBitmap(
                picture, null, RectF(x, y, x + fit.width * unit, y + fit.height * unit), paint
            )
        } else {
            ContextCompat.getDrawable(app, buddy.art)!!.apply {
                setBounds(left, top, left + w, top + h)
                draw(canvas)
            }
        }
        bitmap
    }.getOrNull() // a reminder without a picture is better than no reminder

    @SuppressLint("MissingPermission") // checked by canNotify()
    private fun post(id: Int, notification: Notification) {
        if (!canNotify(app)) return
        createChannels()
        manager.notify(id, notification)
    }

    private fun createChannels() {
        fun channel(id: String, importance: Int, name: Int, desc: Int) =
            NotificationChannelCompat.Builder(id, importance)
                .setName(app.getString(name))
                .setDescription(app.getString(desc))
                .build()

        val normal = NotificationManagerCompat.IMPORTANCE_DEFAULT
        manager.createNotificationChannelsCompat(
            listOf(
                channel(CHANNEL_WATER, normal, R.string.channel_water, R.string.channel_water_desc),
                channel(CHANNEL_MEALS, normal, R.string.channel_meals, R.string.channel_meals_desc),
                channel(
                    CHANNEL_STREAK, NotificationManagerCompat.IMPORTANCE_HIGH,
                    R.string.channel_streak, R.string.channel_streak_desc
                ),
                channel(
                    CHANNEL_UPDATES, NotificationManagerCompat.IMPORTANCE_LOW,
                    R.string.channel_updates, R.string.channel_updates_desc
                ),
                channel(CHANNEL_ISLAND, normal, R.string.channel_island, R.string.channel_island_desc)
            )
        )
    }

    companion object {
        /** Focus's aqua, for its notifications' colour. */
        private val FOCUS_AQUA = 0xFF3DD6F5.toInt()
        const val CHANNEL_WATER = "water"
        const val CHANNEL_MEALS = "meals"
        const val CHANNEL_STREAK = "streak"
        const val CHANNEL_UPDATES = "updates"
        const val ID_WATER = 1
        const val ID_MEAL = 2
        const val ID_STREAK = 3
        const val ID_BADGE = 4
        const val ID_ISLAND = 5
        const val CHANNEL_ISLAND = "island"

        /** False if the Android 13+ permission is missing or notifications are off in system settings. */
        fun canNotify(context: Context): Boolean {
            val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            return allowed && NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
}
