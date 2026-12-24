package com.eyadmkv.pantryloop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eyadmkv.pantryloop.ui.PantryApp
import com.eyadmkv.pantryloop.ui.PantryViewModel
import com.eyadmkv.pantryloop.widget.PantryWidgetProvider
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import com.eyadmkv.pantryloop.ui.theme.ProvideAppLanguage

class MainActivity : ComponentActivity() {
    /**
     * A widget is only useful if it is current: leaving the app is the moment the
     * inventory changed and the home screen is about to be looked at.
     */
    override fun onStop() {
        super.onStop()
        PantryWidgetProvider.refresh(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PantryViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            ProvideAppLanguage(prefs.language) {
                PantryLoopTheme(theme = prefs.theme) {
                    PantryApp(vm = vm)
                }
            }
        }
    }
}
