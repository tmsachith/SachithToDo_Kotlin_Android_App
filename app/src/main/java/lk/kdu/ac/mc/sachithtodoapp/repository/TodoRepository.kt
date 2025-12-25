package lk.kdu.ac.mc.sachithtodoapp.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import lk.kdu.ac.mc.sachithtodoapp.database.TodoDao
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem

class TodoRepository(
    private val todoDao: TodoDao,
    private val firebaseRepository: FirebaseRepository
) {
    fun getAllItems(userId: String, isOnline: Boolean): Flow<List<TodoItem>> {
        return if (isOnline) {
            firebaseRepository.getAllItems(userId)
        } else {
            todoDao.getAllItems(userId)
        }
    }

    fun getItemsByCategory(userId: String, category: String, isOnline: Boolean): Flow<List<TodoItem>> {
        return if (isOnline) {
            firebaseRepository.getAllItems(userId).map { items ->
                items.filter { it.category == category }.sortedBy { it.position }
            }
        } else {
            todoDao.getItemsByCategory(userId, category)
        }
    }

    suspend fun insert(item: TodoItem, isOnline: Boolean) {
        // Always save to local database for offline access
        todoDao.insert(item)

        // If online, also save to Firebase
        if (isOnline) {
            firebaseRepository.insert(item)
        }
    }

    suspend fun update(item: TodoItem, isOnline: Boolean) {
        // Always update local database for offline access
        todoDao.update(item)

        // If online, also update Firebase
        if (isOnline) {
            firebaseRepository.update(item)
        }
    }

    suspend fun delete(item: TodoItem, isOnline: Boolean): Result<Boolean> {
        try {
            // Always delete from local database first
            todoDao.delete(item)
            println("Task deleted from local database: ${item.id}")

            // If online, also delete from Firebase
            if (isOnline) {
                println("User is online, attempting Firebase deletion")
                try {
                    val result = firebaseRepository.delete(item)
                    if (result.isSuccess) {
                        println("Successfully deleted task from Firebase: ${item.id}")
                    } else {
                        val exception = result.exceptionOrNull()
                        println("Failed to delete task from Firebase: ${exception?.message}")
                        return Result.failure(exception ?: Exception("Unknown Firebase error"))
                    }
                } catch (e: Exception) {
                    println("Exception during Firebase deletion: ${e.message}")
                    e.printStackTrace()
                    return Result.failure(e)
                }
            } else {
                println("User is offline, skipping Firebase deletion")
            }

            return Result.success(true)
        } catch (e: Exception) {
            println("Exception during repository deletion: ${e.message}")
            e.printStackTrace()
            return Result.failure(e)
        }
    }

    suspend fun updatePosition(id: String, newPosition: Int, isOnline: Boolean) {
        // Always update position in local database
        todoDao.updatePosition(id, newPosition)

        // If online, we'd handle Firebase position updates differently
        // through the individual item updates
    }

    suspend fun clearOfflineData() {
        todoDao.deleteAll()
    }

    suspend fun syncOfflineData(userId: String) {
        // Get all locally saved items
        val localItems = todoDao.getAllItemsList(userId)

        // Push local items to Firebase
        for (item in localItems) {
            firebaseRepository.insert(item)
        }
    }

    suspend fun updateAll(items: List<TodoItem>, isOnline: Boolean) {
        // Always update local database
        for (item in items) {
            todoDao.update(item)
        }

        // If online, also update Firebase
        if (isOnline) {
            for (item in items) {
                firebaseRepository.update(item)
            }
        }
    }

    suspend fun deleteById(id: String, isOnline: Boolean): Result<Unit> {
        return try {
            if (isOnline) {
                // Delete from Firestore
                val firebaseUser = FirebaseAuth.getInstance().currentUser
                firebaseUser?.let { user ->
                    val db = FirebaseFirestore.getInstance()
                    db.collection("users")
                        .document(user.uid)
                        .collection("todos")
                        .document(id)
                        .delete()
                        .await()
                }
            }

            // Always delete from local database
            todoDao.deleteById(id)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}


