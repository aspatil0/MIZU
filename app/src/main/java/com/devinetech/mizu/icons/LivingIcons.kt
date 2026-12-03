package com.devinetech.mizu.icons

import android.content.Context
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.badgeToAnnounce
import com.devinetech.mizu.notifications.Notifier
import kotlinx.coroutines.flow.first

object LivingIcons {

    /**
     * Posts "You earned <badge>! 🏅" once for each new badge, and books the Living icon's next
     * change (the celebration's end, 24 hours later). Safe to call often. [notify] is off while the
     * app is on screen: the unlock screen shows the badge there, so only the booking happens.
     */
    suspend fun announceBadge(context: Context, notify: Boolean = true) {
        val app = context.applicationContext
        val repo = MizuRepository(app)
        val now = System.currentTimeMillis()
        if (repo.data.first().badgeToAnnounce(now) == null) return
        var badge: String? = null
        val data = repo.update { d ->
            val next = d.badgeToAnnounce(now) ?: return@update d
            badge = next
            d.copy(celebratedBadge = next)
        }
        val announced = badge ?: return
        if (notify) Notifier(app, repo).showCelebration(data, announced)
        LivingIconWorker.schedule(app, data)
    }
}
