package com.devinetech.mizu.data

import kotlinx.serialization.Serializable

/*
 * The rules for creating an account and filling in a profile. Each error is a friendly message,
 * and null means the value is fine.
 */

/** Accounts are 18+. firestore.rules checks this too. Anyone younger can use guest mode. */
const val MIN_ACCOUNT_AGE = 18

/** The policy in docs/privacy.html, once it's on the website. */
const val PRIVACY_URL = "https://mizuprivacy.netlify.app/"

/** The web page for asking to delete an account (Google Play needs one outside the app). */
const val DELETE_ACCOUNT_URL = "https://mizudeleteacc.netlify.app/"

/** Shown above the box for agreeing to the policy. Keep it the same as docs/privacy.html. */
const val CLOUD_NOTICE =
    "Mizu will save your name, email, body details, drinks, meals, progress and purchases online with Google " +
        "Firebase, so you can get them back on any phone. While you're logged in, it also sends crash reports."

/**
 * Google Play asks health apps for this wording in the store description (see README.md), and
 * suggests showing it in the app too.
 */
const val HEALTH_NOTE =
    "Mizu's goals are general estimates. Mizu is not a medical device and does not diagnose, treat, cure, " +
        "or prevent any medical condition. Please ask a doctor or another healthcare professional for " +
        "medical advice, diagnosis or treatment."

enum class Field { NAME, EMAIL, CURRENT_PASSWORD, PASSWORD, CONFIRM, POLICY, AGE, HEIGHT, WEIGHT, TARGET }

// ---------- Email and password ----------

private val EMAIL = Regex("""[A-Za-z0-9_%+-]+(\.[A-Za-z0-9_%+-]+)*@([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,}""")

const val MIN_PASSWORD = 8

fun emailError(email: String): String? = when {
    email.isBlank() -> "Please enter your email."
    !EMAIL.matches(email.trim()) -> "That email doesn't look right. Please check it."
    else -> null
}

fun passwordError(password: String): String? = when {
    password.isEmpty() -> "Please choose a password."
    password.length < MIN_PASSWORD -> "Use at least $MIN_PASSWORD characters."
    password.none(Char::isLetter) -> "Add at least one letter."
    password.none(Char::isDigit) -> "Add at least one number."
    else -> null
}

/** @property level how many of the meter's three parts are filled. */
enum class PasswordStrength(val label: String, val level: Int) {
    WEAK("Weak", 1), GOOD("Good", 2), STRONG("Strong", 3)
}

private val COMMON_WORDS = listOf("password", "qwerty", "12345", "abc123", "iloveyou", "welcome", "mizu")

/** A guide only: [passwordError] decides what's allowed. Null for an empty password. */
fun passwordStrength(password: String): PasswordStrength? {
    if (password.isEmpty()) return null
    val common = COMMON_WORDS.any { it in password.lowercase() }
    if (passwordError(password) != null || common || password.toSet().size < 5) return PasswordStrength.WEAK
    val kinds = listOf(
        password.any { it.isLowerCase() },
        password.any { it.isUpperCase() },
        password.any { it.isDigit() },
        password.any { !it.isLetterOrDigit() }
    ).count { it }
    return if (password.length >= 12 && kinds >= 3 || password.length >= 16) PasswordStrength.STRONG
    else PasswordStrength.GOOD
}

/** Everything wrong with the sign-up form's first step. */
fun accountErrors(
    name: String, email: String, password: String, confirm: String, agreed: Boolean
): Map<Field, String> = buildMap {
    nameError(name)?.let { put(Field.NAME, it) }
    emailError(email)?.let { put(Field.EMAIL, it) }
    passwordError(password)?.let { put(Field.PASSWORD, it) }
    if (confirm != password) put(Field.CONFIRM, "The passwords don't match yet.")
    if (!agreed) put(Field.POLICY, "Please read and agree to the Privacy Policy.")
}

/** Only checks that both are filled in: an older password may not follow today's rules. */
fun loginErrors(email: String, password: String): Map<Field, String> = buildMap {
    emailError(email)?.let { put(Field.EMAIL, it) }
    if (password.isEmpty()) put(Field.PASSWORD, "Please enter your password.")
}

fun newPasswordErrors(current: String, new: String, confirm: String): Map<Field, String> = buildMap {
    if (current.isEmpty()) put(Field.CURRENT_PASSWORD, "Please enter your current password.")
    val problem = passwordError(new)
    if (problem != null) put(Field.PASSWORD, problem)
    else if (new == current) put(Field.PASSWORD, "Choose a password you aren't using now.")
    if (confirm != new) put(Field.CONFIRM, "The passwords don't match yet.")
}

// ---------- Profile ----------

fun nameError(name: String): String? = if (name.isBlank()) "What should Mizu call you?" else null

/** A profile as it's typed in. Numbers stay as text until [toProfile]. */
@Serializable
data class ProfileDraft(
    val name: String = "",
    val age: String = "",
    val sex: Sex = Sex.MALE,
    val height: String = "",
    val weight: String = "",
    val target: String = "",
    val goal: Goal = Goal.MAINTAIN,
    val activity: Activity = Activity.MODERATE,
    val climate: Climate = Climate.HOT
) {
    private val years: Int? get() = age.trim().toIntOrNull()?.takeIf { it in AGES }

    /** Kid mode has no target weight, weight goal or calories. */
    val isKid: Boolean get() = years?.let { it < 14 } == true

    val isTooYoungForAccount: Boolean get() = years?.let { it < MIN_ACCOUNT_AGE } == true

    /** Everything wrong with the body details. The target weight is optional. */
    fun bodyErrors(): Map<Field, String> = buildMap {
        if (years == null) put(Field.AGE, "Enter an age from ${AGES.first} to ${AGES.last}.")
        if (height.trim().toIntOrNull() !in HEIGHTS) {
            put(Field.HEIGHT, "Enter ${HEIGHTS.first} to ${HEIGHTS.last} cm.")
        }
        if (!isWeight(weight)) put(Field.WEIGHT, WEIGHT_ERROR)
        if (!isKid && target.isNotBlank() && !isWeight(target)) put(Field.TARGET, WEIGHT_ERROR)
    }

    /** Null until everything needed is filled in. */
    fun toProfile(): Profile? {
        if (nameError(name) != null || bodyErrors().isNotEmpty()) return null
        val kg = number(weight) ?: return null
        return Profile(
            name = name.trim(),
            age = years ?: return null,
            sex = sex,
            heightCm = height.trim().toIntOrNull() ?: return null,
            weightKg = kg,
            targetWeightKg = if (isKid) kg else number(target) ?: kg,
            goal = if (isKid) Goal.MAINTAIN else goal,
            activity = activity,
            climate = climate
        )
    }

    companion object {
        val AGES = 5..100
        val HEIGHTS = 90..230
        private const val MIN_KG = 15f
        private const val MAX_KG = 250f
        private const val WEIGHT_ERROR = "Enter 15 to 250 kg."

        private fun number(text: String): Float? =
            text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }

        private fun isWeight(text: String): Boolean = number(text)?.let { it in MIN_KG..MAX_KG } == true
    }
}

// ---------- Signing up ----------

/** True if this profile may have an account. Anyone younger can only use guest mode. */
val Profile.canHaveAccount: Boolean get() = age >= MIN_ACCOUNT_AGE

/** The youngest age this user can choose. Account users can't change theirs to under 18. */
val AppData.profileMinAge: Int
    get() = if (mode == AppMode.ACCOUNT) MIN_ACCOUNT_AGE else ProfileDraft.AGES.first

/** Opens the app in account mode. Call it only once the profile is known to be in the cloud. */
fun AppData.withAccount(account: Account, profile: Profile, now: Long = System.currentTimeMillis()): AppData =
    copy(
        mode = AppMode.ACCOUNT,
        account = account,
        pendingSignUp = null,
        unfinishedAccount = null,
        introSeen = true
    ).withProfile(profile, now)

/**
 * What's left on the phone after logging out or deleting the account. Only the wait after wrong
 * codes stays: otherwise logging out would be a way around it.
 */
fun AppData.afterLogOut() =
    AppData(codeFails = codeFails, codeLockedUntil = codeLockedUntil, introSeen = true)
