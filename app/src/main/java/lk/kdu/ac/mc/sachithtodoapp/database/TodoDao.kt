package lk.kdu.ac.mc.sachithtodoapp.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_items WHERE userId = :userId ORDER BY position ASC")
    fun getAllItems(userId: String): Flow<List<TodoItem>>

    @Query("SELECT * FROM todo_items WHERE userId = :userId ORDER BY position ASC")
    suspend fun getAllItemsList(userId: String): List<TodoItem>

    @Query("SELECT * FROM todo_items WHERE userId = :userId AND category = :category ORDER BY position ASC")
    fun getItemsByCategory(userId: String, category: String): Flow<List<TodoItem>>

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TodoItem)

    @Update
    suspend fun update(item: TodoItem)

    @Transaction
    suspend fun updateAll(items: List<TodoItem>) {
        for (item in items) {
            update(item)
        }
    }

    @Delete
    suspend fun delete(item: TodoItem)

    @Query("UPDATE todo_items SET position = :newPosition WHERE id = :id")
    suspend fun updatePosition(id: String, newPosition: Int)

    @Query("DELETE FROM todo_items")
    suspend fun deleteAll()
}

