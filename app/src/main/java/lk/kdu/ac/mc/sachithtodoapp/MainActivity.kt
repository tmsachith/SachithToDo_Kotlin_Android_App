package lk.kdu.ac.mc.sachithtodoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import lk.kdu.ac.mc.sachithtodoapp.database.TodoDatabase
import lk.kdu.ac.mc.sachithtodoapp.repository.FirebaseRepository
import lk.kdu.ac.mc.sachithtodoapp.repository.TodoRepository
import lk.kdu.ac.mc.sachithtodoapp.ui.ToDoApp
import lk.kdu.ac.mc.sachithtodoapp.ui.theme.SachithToDoAppTheme
import lk.kdu.ac.mc.sachithtodoapp.viewmodel.TodoViewModel
import lk.kdu.ac.mc.sachithtodoapp.viewmodel.TodoViewModelFactory

class MainActivity : ComponentActivity() {
    private lateinit var todoViewModel: TodoViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = TodoDatabase.getDatabase(this)
        val firebaseRepository = FirebaseRepository()
        val repository = TodoRepository(database.todoDao(), firebaseRepository)
        todoViewModel = ViewModelProvider(
            this,
            TodoViewModelFactory(repository, firebaseRepository, applicationContext)
        )[TodoViewModel::class.java]

        setContent {
            SachithToDoAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ToDoApp(todoViewModel)
                }
            }
        }
    }
}

