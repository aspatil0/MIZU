package com.devinetech.mizu.billing

import com.devinetech.mizu.data.Premium
import java.security.MessageDigest

/**
 * The unlock codes, stored only as SHA-256 hashes. Never write a real code anywhere in this
 * repository, including tests, docs and commit messages.
 *
 * This keeps the codes out of plain sight, but it isn't strong protection: there are only
 * 10,000 four-digit codes, so anyone with the app can try them all against these hashes.
 */
object UnlockCodes {

    private val plans: Map<String, Premium> = mapOf(
        "d1a8801225ff219730258f0ddc1febee76e5da87df82dbee33b8eac1ab146140" to Premium.STARTER,
        "98715c63cb09001f35be4283fa7740126fe456538614405139944937bfa97ffb" to Premium.PRO,
        "e3ddd04bb0a8ca43b7d0acb1352eed64047dd634a95007e3c4d3bd274ee97155" to Premium.LEGEND
    )

    val hashes: Set<String> get() = plans.keys

    /** The package a code unlocks, or null if the code is wrong. */
    fun planFor(code: String): Premium? = plans[sha256(code)]

    fun sha256(text: String): String = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}
