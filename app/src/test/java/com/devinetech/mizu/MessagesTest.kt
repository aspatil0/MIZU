package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.data.PasswordStrength
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.ProfileDraft
import com.devinetech.mizu.data.accountErrors
import com.devinetech.mizu.data.emailError
import com.devinetech.mizu.data.loginErrors
import com.devinetech.mizu.data.nameError
import com.devinetech.mizu.data.newPasswordErrors
import com.devinetech.mizu.data.passwordError
import com.devinetech.mizu.ui.components.MESSAGES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Every English message that screens translate with translated() is in the list, word for word. */
@RunWith(RobolectricTestRunner::class)
class MessagesTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun everyMessage(): Set<String> = buildSet {
        CloudError.entries.forEach { add(it.message) }
        SyncStatus.entries.forEach { add(it.label) }
        PasswordStrength.entries.forEach { add(it.label) }
        Premium.entries.forEach { addAll(it.perks) }
        listOf("", "nope", "a@b").forEach { e -> emailError(e)?.let(::add) }
        listOf("", "abc", "abcdefgh", "12345678").forEach { p -> passwordError(p)?.let(::add) }
        nameError("")?.let(::add)
        addAll(accountErrors("", "", "", "x", agreed = false).values)
        addAll(loginErrors("", "").values)
        addAll(newPasswordErrors("", "abc", "x").values)
        addAll(newPasswordErrors("river-Lotus42", "river-Lotus42", "river-Lotus42").values)
        addAll(ProfileDraft(age = "2", height = "20", weight = "1", target = "1").bodyErrors().values)
    }

    @Test
    fun `every message is listed, with the same English`() {
        val missing = everyMessage() - MESSAGES.keys
        assertTrue("not in MESSAGES: $missing", missing.isEmpty())
        MESSAGES.forEach { (english, id) -> assertEquals(english, app.getString(id)) }
    }

    @Test
    fun `the view model's own messages are listed too`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
        val vm = File(root, "app/src/main/java/com/devinetech/mizu/ui/MizuViewModel.kt").readText()
        Regex("\"(Check your inbox![^\"]*)\"").findAll(vm).forEach { assertTrue(it.groupValues[1], it.groupValues[1] in MESSAGES) }
    }
}
