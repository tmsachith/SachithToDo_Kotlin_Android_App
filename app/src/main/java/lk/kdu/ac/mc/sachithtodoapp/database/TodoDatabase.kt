package lk.kdu.ac.mc.sachithtodoapp.database

import android.content.Context
import androidx.room.*
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem
import lk.kdu.ac.mc.sachithtodoapp.utils.Converters

@Database(
    entities = [TodoItem::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao

    companion object {
        @Volatile
        private var INSTANCE: TodoDatabase? = null

        fun getDatabase(context: Context): TodoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TodoDatabase::class.java,
                    "todo_database"
                )
                    .allowMainThreadQueries() // Remove in production
                    .fallbackToDestructiveMigration() // Handle schema changes by recreating the database
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

