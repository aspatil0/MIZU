package com.devinetech.mizu

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.ui.MizuApp
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.theme.MizuTheme

class MainActivity : ComponentActivity() {

    private val vm: MizuViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            openRequestedMeal(intent)
            vm.syncReminders()
        }
        setContent {
            MizuTheme { MizuApp(vm) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequestedMeal(intent)
    }

    override fun onResume() {
        super.onResume()
        vm.ensureToday() // starts a new day (and a new buddy) after midnight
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
