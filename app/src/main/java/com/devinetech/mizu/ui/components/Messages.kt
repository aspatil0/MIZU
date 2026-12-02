package com.devinetech.mizu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.devinetech.mizu.R

/*
 * Some messages are made in English by code that can't use Android's resources, such as the
 * form checks, cloud errors and sync status. Screens translate them here when they show them.
 * Anything not listed is shown as it is. MessagesTest checks that every such message is listed.
 */
internal val MESSAGES: Map<String, Int> = mapOf(
    "This email already has an account. Log in instead?" to R.string.msg_email_in_use,
    "That email doesn't look right. Please check it." to R.string.msg_invalid_email,
    "Please choose a stronger password." to R.string.msg_weak_password,
    "That password isn't right. Please try again." to R.string.msg_wrong_password,
    "We couldn't find an account with that email." to R.string.msg_no_account,
    "That email and password don't match. Check them, or reset your password." to R.string.msg_wrong_login,
    "This account has been turned off." to R.string.msg_disabled,
    "Accounts are only for people aged 18 or over." to R.string.msg_under_age,
    "We couldn't connect. Check your internet and try again." to R.string.msg_no_internet,
    "Too many tries. Please wait a few minutes, then try again." to R.string.msg_too_many,
    "The cloud couldn't save this. Please try again later." to R.string.msg_not_allowed,
    "You're no longer signed in. Please log in again." to R.string.msg_signed_out,
    "Some progress isn't in the cloud yet. Connect to the internet and try again, or you'll lose it." to R.string.msg_unsaved,
    "Your progress was saved by a newer version of Mizu. Please update the app." to R.string.msg_update_needed,
    "The leaderboard isn't ready yet. Please try again later." to R.string.msg_not_ready,
    "Cloud not configured" to R.string.msg_not_configured,
    "Something went wrong. Please try again." to R.string.msg_unknown,
    "Please enter your email." to R.string.msg_enter_email,
    "Please choose a password." to R.string.msg_choose_password,
    "Use at least 8 characters." to R.string.msg_min_chars,
    "Add at least one letter." to R.string.msg_add_letter,
    "Add at least one number." to R.string.msg_add_number,
    "The passwords don't match yet." to R.string.msg_no_match,
    "Please read and agree to the Privacy Policy." to R.string.msg_agree,
    "Please enter your password." to R.string.msg_enter_password,
    "Please enter your current password." to R.string.msg_enter_current,
    "Choose a password you aren't using now." to R.string.msg_new_password,
    "What should Mizu call you?" to R.string.msg_name,
    "Enter an age from 5 to 100." to R.string.msg_age,
    "Enter 90 to 230 cm." to R.string.msg_height,
    "Enter 15 to 250 kg." to R.string.msg_weight,
    "Weak" to R.string.msg_weak,
    "Good" to R.string.msg_good,
    "Strong" to R.string.msg_strong,
    "All progress saved ✓" to R.string.msg_sync_saved,
    "Saving…" to R.string.msg_sync_saving,
    "Offline – will sync" to R.string.msg_sync_offline,
    "Not saving. Please log in again." to R.string.msg_sync_signed_out,
    "Not saving. Please update Mizu." to R.string.msg_sync_update,
    "Not saved yet. Mizu will try again." to R.string.msg_sync_failed,
    "Check your inbox! If that email has an account, we've sent a link to reset its password." to R.string.msg_reset_sent,
    "The first 20 buddies" to R.string.perk_first_20,
    "The Buddy theme" to R.string.perk_buddy_theme,
    "Standard reminders" to R.string.perk_standard_reminders,
    "Buddies 1–40" to R.string.perk_buddies_40,
    "Tree theme" to R.string.perk_tree_theme,
    "All 60 buddies" to R.string.perk_all_60,
    "All fill themes" to R.string.perk_all_themes,
    "Custom reminders" to R.string.perk_custom_reminders,
    "Discipline score" to R.string.perk_discipline,
    "Everything in Pro" to R.string.perk_everything_pro,
    "Golden skins for Legendary buddies" to R.string.perk_golden,
    "A Legend badge in the Dojo" to R.string.perk_legend_badge
)

/** [message] in the app's language, if it's one of the known ones. */
@Composable
fun translated(message: String): String = MESSAGES[message]?.let { stringResource(it) } ?: message
