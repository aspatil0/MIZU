package com.devinetech.mizu.data

import androidx.annotation.StringRes

/**
 * Text in the app's language: a string resource and the values that fill it in. The rules in
 * data/ return this instead of English, so they stay testable and the screens can translate
 * them. Like Buddies.kt, it only refers to R and never needs Android itself.
 */
class Txt(@StringRes val id: Int, vararg val args: Any) {
    override fun equals(other: Any?) = other is Txt && other.id == id && other.args.contentEquals(args)
    override fun hashCode() = 31 * id + args.contentHashCode()
    override fun toString() = "Txt($id, ${args.toList()})"
}
