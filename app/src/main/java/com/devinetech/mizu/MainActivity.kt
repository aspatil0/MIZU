package com.devinetech.mizu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.devinetech.mizu.ui.MizuApp
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.theme.MizuTheme

class MainActivity : ComponentActivity() {

    private val vm: MizuViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MizuTheme { MizuApp(vm) }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.ensureToday() // starts a new day (and a new buddy) after midnight
    }
}
