package lk.kdu.ac.mc.sachithtodoapp.utils

import com.google.firebase.firestore.DocumentSnapshot
import lk.kdu.ac.mc.sachithtodoapp.models.TodoItem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Utility class to convert between Firestore types and custom types
 */
object FirestoreTypeConverters {

    /**
     * Convert a Firestore DocumentSnapshot to a TodoItem with proper type conversions
     */
    fun documentToTodoItem(document: DocumentSnapshot): TodoItem? {
        if (!document.exists()) {
            return null
        }

        val id = document.id
        val taskName = document.getString("taskName") ?: ""
        val description = document.getString("description")
        val category = document.getString("category")
        val isCompleted = document.getBoolean("isCompleted") ?: false
        val userId = document.getString("userId") ?: ""
        val position = document.getLong("position")?.toInt() ?: 0

        // Convert Long timestamp to LocalDate
        val dueDateTimestamp = document.getLong("dueDate")
        val dueDate = dueDateTimestamp?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }

        // Convert String time to LocalTime
        val dueTimeString = document.getString("dueTime")
        val dueTime = dueTimeString?.let {
            LocalTime.parse(it, DateTimeFormatter.ISO_LOCAL_TIME)
        }

        return TodoItem(
            id = id,
            taskName = taskName,
            dueDate = dueDate,
            dueTime = dueTime,
            description = description,
            category = category,
            isCompleted = isCompleted,
            userId = userId,
            position = position
        )
    }

    /**
     * Convert a TodoItem to a Map for Firestore storage
     */
    fun todoItemToMap(todoItem: TodoItem): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>()
        map["taskName"] = todoItem.taskName
        map["description"] = todoItem.description
        map["category"] = todoItem.category
        map["isCompleted"] = todoItem.isCompleted
        map["userId"] = todoItem.userId
        map["position"] = todoItem.position

        // Convert LocalDate to Long timestamp
        todoItem.dueDate?.let {
            map["dueDate"] = it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

        // Convert LocalTime to String
        todoItem.dueTime?.let {
            map["dueTime"] = it.format(DateTimeFormatter.ISO_LOCAL_TIME)
        }

        return map
    }
}
