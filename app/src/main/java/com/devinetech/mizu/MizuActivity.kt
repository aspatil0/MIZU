package com.devinetech.mizu

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.isFocus
import com.devinetech.mizu.data.shownTheme
import com.devinetech.mizu.icons.AppIconSwitcher
import com.devinetech.mizu.ui.MizuApp
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.theme.MizuTheme
import com.devinetech.mizu.ui.theme.isDarkTheme

/*
 * The app's only activity. AppCompat, so the app's own language can be chosen in Settings on
 * every Android version. The launcher opens it through an activity-alias, one for each app icon;
 * the classic one is still called MainActivity, the activity's old name, so home-screen icons
 * keep working after the update.
 */
class MizuActivity : AppCompatActivity() {

    private val vm: MizuViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Android's splash shows the icon's empty drop. SplashOverlay takes over from it.
        installSplashScreen().setOnExitAnimationListener { it.remove() }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            openRequestedMeal(intent)
            vm.onAppOpened()
        }
        setContent {
            // Skip the animation when a notification asked for a meal: go straight there.
            val coldStart = savedInstanceState == null && !intent.hasExtra(EXTRA_MEAL)
            val data by vm.data.collectAsStateWithLifecycle()
            val dark = isDarkTheme(data?.shownTheme ?: AppTheme.LIGHT)
            val focus = data?.isFocus ?: false
            // Status and navigation bar icons have to stand out against the app's theme, which
            // can be different from the phone's.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MizuTheme(dark, focus) { MizuApp(vm, showSplash = coldStart) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequestedMeal(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.ensureToday() // starts a new day (and a new buddy) after midnight
        // A promo code redeemed in the Play Store while Mizu was closed or behind it arrives here.
        vm.onResumed()
    }

    override fun onStop() {
        super.onStop()
        vm.onBackground() // saves anything that's waiting
        // The app is leaving the screen, so the launcher icon can change now (never while it's on screen).
        if (!isChangingConfigurations) vm.data.value?.let { AppIconSwitcher.sync(applicationContext, it, leaving = true) }
    }

    /** A notification's "+ Meal" button says which meal to open. */
    private fun openRequestedMeal(intent: Intent) {
        val name = intent.getStringExtra(EXTRA_MEAL) ?: return
        MealType.entries.firstOrNull { it.name == name }?.let(vm::requestMeal)
    }

    companion object {
        const val EXTRA_MEAL = "com.devinetech.mizu.MEAL"
    }
}
