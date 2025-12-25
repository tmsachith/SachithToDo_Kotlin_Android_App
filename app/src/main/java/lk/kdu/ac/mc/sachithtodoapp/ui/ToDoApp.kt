package lk.kdu.ac.mc.sachithtodoapp.ui

import androidx.compose.runtime.*
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem
import lk.kdu.ac.mc.sachithtodoapp.ui.screens.AddEditItemScreen
import lk.kdu.ac.mc.sachithtodoapp.ui.screens.AuthScreen
import lk.kdu.ac.mc.sachithtodoapp.ui.screens.HomeScreen
import lk.kdu.ac.mc.sachithtodoapp.ui.screens.TodoListScreen
import lk.kdu.ac.mc.sachithtodoapp.viewmodel.TodoViewModel

@Composable
fun ToDoApp(viewModel: TodoViewModel) {
    var currentScreen by remember { mutableStateOf("home") }
    var selectedItem by remember { mutableStateOf<TodoItem?>(null) }

    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState(initial = false)

    LaunchedEffect(isUserLoggedIn) {
        if (!isUserLoggedIn && currentScreen !in listOf("home", "auth", "list", "add", "edit")) {
            currentScreen = "home"
        }
    }

    when (currentScreen) {
        "home" -> HomeScreen(
            isUserLoggedIn = isUserLoggedIn,
            onGoToListsClick = {
                // Allow access to list screen even when not logged in
                currentScreen = "list"
            },
            onAuthClick = { currentScreen = "auth" },
            onSignOutClick = {
                viewModel.signOut()
                currentScreen = "home"
            }
        )
        "auth" -> AuthScreen(
            viewModel = viewModel,
            onAuthSuccess = { currentScreen = "list" },
            onBackClick = { currentScreen = "home" }
        )
        "list" -> TodoListScreen(
            viewModel = viewModel,
            onItemClick = { item ->
                selectedItem = item
                currentScreen = "edit"
            },
            onAddClick = {
                selectedItem = null
                currentScreen = "add"
            },
            onBackToHome = { currentScreen = "home" }
        )
        "add" -> AddEditItemScreen(
            item = null,
            onSave = { newItem ->
                viewModel.insert(newItem)
                currentScreen = "list"
            },
            onCancel = { currentScreen = "list" }
        )
        "edit" -> AddEditItemScreen(
            item = selectedItem,
            onSave = { updatedItem ->
                selectedItem?.let { item ->
                    viewModel.update(updatedItem.copy(id = item.id))
                }
                currentScreen = "list"
            },
            onCancel = { currentScreen = "list" }
        )
    }
}

