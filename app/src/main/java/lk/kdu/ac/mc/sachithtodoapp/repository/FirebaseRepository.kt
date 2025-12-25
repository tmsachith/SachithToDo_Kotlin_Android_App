package lk.kdu.ac.mc.sachithtodoapp.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem
import lk.kdu.ac.mc.sachithtodoapp.utils.FirestoreTypeConverters

class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val _isUserLoggedIn = MutableStateFlow(auth.currentUser != null)
    val isUserLoggedIn: StateFlow<Boolean> get() = _isUserLoggedIn

    private val _userName = MutableStateFlow<String?>(null)
    val userName: StateFlow<String?> get() = _userName

    val currentUserId: String? get() = auth.currentUser?.uid

    init {
        auth.currentUser?.let { user ->
            fetchUserName(user.uid)
        }
    }

    private fun fetchUserName(userId: String) {
        db.collection("users").document(userId)
            .collection("details").document("profile").get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    _userName.value = document.getString("name")
                }
            }
    }

    // New function to save user name in Firestore
    suspend fun saveUserName(userId: String, name: String) {
        db.collection("users").document(userId)
            .collection("details").document("profile")
            .set(mapOf("name" to name))
            .await()
        _userName.value = name
    }

    suspend fun signIn(email: String, password: String): Result<Boolean> {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            _isUserLoggedIn.value = true
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUp(email: String, password: String, name: String = ""): Result<Boolean> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            _isUserLoggedIn.value = true

            // Use the new function to save user name
            try {
                authResult.user?.uid?.let { userId ->
                    saveUserName(userId, name)
                }
            } catch (e: Exception) {
                println("Failed to save user name: "+e.message)
                _userName.value = name
            }

            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        auth.signOut()
        _isUserLoggedIn.value = false
    }

    suspend fun insert(item: TodoItem) {
        try {
            currentUserId?.let { userId ->
                db.collection("users").document(userId)
                    .collection("todos").document(item.id)
                    .set(FirestoreTypeConverters.todoItemToMap(item))
                    .await()
            }
        } catch (e: Exception) {
            // Log error
        }
    }

    suspend fun update(item: TodoItem) {
        try {
            currentUserId?.let { userId ->
                db.collection("users").document(userId)
                    .collection("todos").document(item.id)
                    .set(FirestoreTypeConverters.todoItemToMap(item))
                    .await()
            }
        } catch (e: Exception) {
            // Log error
        }
    }

    suspend fun delete(item: TodoItem): Result<Boolean> {
        println("Starting Firebase deletion for task: ${item.id}")

        // Check if user is logged in
        val user = auth.currentUser
        if (user == null) {
            println("Firebase deletion error: No user logged in")
            return Result.failure(Exception("User not logged in"))
        }

        // Get the userId directly from the auth object
        val userId = user.uid
        println("Firebase user ID: $userId")

        return try {
            // Create a direct reference to the document
            val docRef = db.collection("users")
                .document(userId)
                .collection("todos")
                .document(item.id)

            println("Deleting from path: users/$userId/todos/${item.id}")

            // Execute delete operation and wait for it to complete
            docRef.delete().await()

            println("Firebase deletion success for task: ${item.id}")
            Result.success(true)
        } catch (e: Exception) {
            println("Firebase deletion error: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }

    fun getAllItems(userId: String): Flow<List<TodoItem>> {
        val flow = MutableStateFlow<List<TodoItem>>(emptyList())
        try {
            db.collection("users").document(userId)
                .collection("todos")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        flow.value = emptyList()
                        return@addSnapshotListener
                    }

                    // Use custom conversion instead of automatic conversion
                    val items = snapshot?.documents?.mapNotNull { doc ->
                        FirestoreTypeConverters.documentToTodoItem(doc)
                    } ?: emptyList()

                    flow.value = items.sortedBy { it.position }
                }
        } catch (e: Exception) {
            flow.value = emptyList()
        }
        return flow
    }
}

