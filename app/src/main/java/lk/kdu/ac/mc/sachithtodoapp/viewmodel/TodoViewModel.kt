package lk.kdu.ac.mc.sachithtodoapp.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem
import lk.kdu.ac.mc.sachithtodoapp.repository.FirebaseRepository
import lk.kdu.ac.mc.sachithtodoapp.repository.TodoRepository

class TodoViewModel(
    private val repository: TodoRepository,
    private val firebaseRepository: FirebaseRepository,
    private val context: Context? = null
) : ViewModel() {
    val isUserLoggedIn: Flow<Boolean> = firebaseRepository.isUserLoggedIn
    val userName = firebaseRepository.userName
    val currentUserId: String get() = firebaseRepository.currentUserId ?: "offline_user"

    private val _isNetworkAvailable = MutableStateFlow(false)
    val isNetworkAvailable: StateFlow<Boolean> = _isNetworkAvailable.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Combine both logged in state and network availability
    val isEffectivelyOnline: Flow<Boolean> = combine(
        isUserLoggedIn,
        isNetworkAvailable
    ) { isLoggedIn, hasNetwork ->
        isLoggedIn && hasNetwork
    }

    // Whether user is logged in or not, get tasks from Room database
    val allItemsFromRoom: Flow<List<TodoItem>> = combine(
        searchQuery,
        selectedCategory
    ) { query, category ->
        Pair(query, category)
    }.flatMapLatest { (query, category) ->
        if (category != "All") {
            repository.getItemsByCategory(currentUserId, category, false)
        } else {
            repository.getAllItems(currentUserId, false)
        }.map { items ->
            var filteredItems = items
            if (query.isNotBlank()) {
                filteredItems = filteredItems.filter {
                    it.taskName.contains(query, ignoreCase = true) ||
                            (it.description?.contains(query, ignoreCase = true) ?: false)
                }
            }
            filteredItems.sortedBy { it.position }
        }
    }.catch { emit(emptyList()) }

    // Get items based on login status - from Firebase if logged in, otherwise from Room
    val allItems: Flow<List<TodoItem>> = combine(
        isUserLoggedIn,
        searchQuery,
        selectedCategory
    ) { isLoggedIn, query, category ->
        Triple(isLoggedIn, query, category)
    }.flatMapLatest { (isLoggedIn, query, category) ->
        if (category != "All") {
            repository.getItemsByCategory(currentUserId, category, isLoggedIn)
        } else {
            repository.getAllItems(currentUserId, isLoggedIn)
        }.map { items ->
            var filteredItems = items
            if (query.isNotBlank()) {
                filteredItems = filteredItems.filter {
                    it.taskName.contains(query, ignoreCase = true) ||
                            (it.description?.contains(query, ignoreCase = true) ?: false)
                }
            }
            filteredItems.sortedBy { it.position }
        }
    }.catch { emit(emptyList()) }

    val categories: Flow<List<String>> = isUserLoggedIn.flatMapLatest { isLoggedIn ->
        repository.getAllItems(currentUserId, isLoggedIn).map { items ->
            listOf("All") + items.mapNotNull { it.category }.distinct()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun insert(item: TodoItem) {
        viewModelScope.launch {
            isUserLoggedIn.first().let { isLoggedIn ->
                val userId = if (isLoggedIn) currentUserId else "offline_user"
                val itemWithUserId = item.copy(userId = userId)
                _isLoading.value = true
                try {
                    repository.insert(itemWithUserId, isLoggedIn)
                    _errorMessage.value = null
                } catch (e: Exception) {
                    _errorMessage.value = "Failed to add task: ${e.message}"
                    println("Error inserting task: ${e.message}")
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun update(item: TodoItem) {
        viewModelScope.launch {
            isUserLoggedIn.first().let { isLoggedIn ->
                val userId = if (isLoggedIn) currentUserId else "offline_user"
                _isLoading.value = true
                try {
                    repository.update(
                        TodoItem(
                            id = item.id,
                            taskName = item.taskName,
                            dueDate = item.dueDate,
                            dueTime = item.dueTime,
                            description = item.description,
                            category = item.category,
                            isCompleted = item.isCompleted,
                            userId = userId,
                            position = item.position
                        ),
                        isLoggedIn
                    )
                    _errorMessage.value = null
                } catch (e: Exception) {
                    _errorMessage.value = "Failed to update task: ${e.message}"
                    println("Error updating task: ${e.message}")
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val isLoggedIn = isUserLoggedIn.first()

                // Just directly call deleteById instead of trying to find the item first
                println("Attempting to delete task with ID: $id, logged in: $isLoggedIn")
                val result = repository.deleteById(id, isLoggedIn)

                if (result.isSuccess) {
                    _errorMessage.value = null
                    println("Task deleted successfully. Task ID: $id")
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = "Failed to delete task: ${exception?.message}"
                    println("Error deleting task: ${exception?.message}")
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete task: ${e.message}"
                println("Error deleting task: ${e.message}")
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun moveItem(items: List<TodoItem>, from: Int, to: Int) {
        viewModelScope.launch {
            isUserLoggedIn.first().let { isLoggedIn ->
                _isLoading.value = true
                try {
                    val reorderedItems = items.toMutableList()
                    val item = reorderedItems.removeAt(from)
                    reorderedItems.add(to, item)
                    reorderedItems.forEachIndexed { index, todo ->
                        if (isLoggedIn) {
                            repository.update(
                                TodoItem(
                                    id = todo.id,
                                    taskName = todo.taskName,
                                    dueDate = todo.dueDate,
                                    dueTime = todo.dueTime,
                                    description = todo.description,
                                    category = todo.category,
                                    isCompleted = todo.isCompleted,
                                    userId = todo.userId,
                                    position = index
                                ),
                                isLoggedIn
                            )
                        } else {
                            repository.updatePosition(todo.id, index, isLoggedIn)
                        }
                    }
                    _errorMessage.value = null
                } catch (e: Exception) {
                    _errorMessage.value = "Failed to reorder tasks: ${e.message}"
                    println("Error reordering tasks: ${e.message}")
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun signIn(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = firebaseRepository.signIn(email, password)
                when {
                    result.isSuccess -> {
                        repository.clearOfflineData()
                        repository.syncOfflineData(currentUserId)
                        _errorMessage.value = null
                        onResult(true, null)
                    }
                    result.isFailure -> {
                        val error = result.exceptionOrNull()?.message
                        _errorMessage.value = error
                        onResult(false, error)
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Sign-in failed: ${e.message}"
                onResult(false, e.message)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signUp(email: String, password: String, name: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = firebaseRepository.signUp(email, password, name)
                when {
                    result.isSuccess -> {
                        repository.clearOfflineData()
                        _errorMessage.value = null
                        onResult(true, null)
                    }
                    result.isFailure -> {
                        val error = result.exceptionOrNull()?.message
                        _errorMessage.value = error
                        onResult(false, error)
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Sign-up failed: ${e.message}"
                onResult(false, e.message)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                firebaseRepository.signOut()
                repository.clearOfflineData()
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Sign-out failed: ${e.message}"
                println("Error signing out: ${e.message}")
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    init {
        context?.let {
            val connectivityManager = it.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val networkCapabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
            _isNetworkAvailable.value = networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }
    }
}
