package lk.kdu.ac.mc.sachithtodoapp.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import lk.kdu.ac.mc.sachithtodoapp.repository.FirebaseRepository
import lk.kdu.ac.mc.sachithtodoapp.repository.TodoRepository

class TodoViewModelFactory(
    private val repository: TodoRepository,
    private val firebaseRepository: FirebaseRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TodoViewModel(repository, firebaseRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

