package com.eyadmkv.pantryloop

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eyadmkv.pantryloop.ui.PantryApp
import com.eyadmkv.pantryloop.ui.PantryViewModel
import com.eyadmkv.pantryloop.widget.PantryWidgetProvider
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import com.eyadmkv.pantryloop.ui.theme.ProvideAppLanguage

class MainActivity : ComponentActivity() {

    /**
     * The link this activity was opened or brought forward with. A value rather
     * than a one-shot read of the intent, so a warm start through onNewIntent
     * lands the same way a cold start does (DEC-046).
     */
    private val incomingLink = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingLink.value = intent.dataString
    }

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
        incomingLink.value = intent?.dataString
        setContent {
            val vm: PantryViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            ProvideAppLanguage(prefs.language) {
                PantryLoopTheme(theme = prefs.theme) {
                    PantryApp(
                        vm = vm,
                        deepLink = incomingLink.value,
                        onDeepLinkHandled = { incomingLink.value = null },
                    )
                }
            }
        }
    }
}
