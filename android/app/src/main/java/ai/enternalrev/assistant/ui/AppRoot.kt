package ai.enternalrev.assistant.ui

import ai.enternalrev.assistant.ChatViewModel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AppRoot(vm: ChatViewModel) {
    val state = vm.state
    var screen by rememberSaveable { mutableStateOf("chat") }
    val snackbar = remember { SnackbarHostState() }

    BackHandler(enabled = screen != "chat") { screen = "chat" }

    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(error)
        vm.dismissError()
    }
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(notice)
        vm.dismissNotice()
    }

    Box(Modifier.fillMaxSize()) {
        when (screen) {
            "settings" -> SettingsScreen(vm, onBack = { screen = "chat" })
            "history" -> HistoryScreen(
                vm,
                onBack = { screen = "chat" },
                onOpen = { id ->
                    vm.selectConversation(id)
                    screen = "chat"
                },
            )
            else -> ChatScreen(
                vm,
                onOpenSettings = { screen = "settings" },
                onOpenHistory = { screen = "history" },
            )
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp, start = 8.dp, end = 8.dp),
        )
    }
}
