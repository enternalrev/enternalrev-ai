package ai.enternalrev.assistant

import ai.enternalrev.assistant.ui.AppRoot
import ai.enternalrev.assistant.ui.EnternalrevTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val vm: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state = vm.state
            EnternalrevTheme(theme = state.settings.theme) {
                AppRoot(vm)
            }
        }
    }
}
