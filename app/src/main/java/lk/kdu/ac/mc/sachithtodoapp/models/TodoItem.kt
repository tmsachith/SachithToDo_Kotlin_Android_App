package lk.kdu.ac.mc.sachithtodoapp.models

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Entity(tableName = "todo_items")
data class TodoItem(
    @PrimaryKey @DocumentId val id: String = "",
    val taskName: String = "",

    @get:Exclude
    val dueDate: LocalDate? = null,

    @get:Exclude
    val dueTime: LocalTime? = null,

    val description: String? = null,
    val category: String? = null,
    val isCompleted: Boolean = false,
    val userId: String = "",
    val position: Int = 0
) {
    @Ignore
    constructor() : this("", "", null, null, null, null, false, "", 0)

    @PropertyName("dueDate")
    fun getFirestoreDueDate(): Long? {
        return dueDate?.atStartOfDay(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    }

    @PropertyName("dueDate")
    fun setFirestoreDueDate(value: Long?) {
        if (value != null) {
            val instant = Instant.ofEpochMilli(value)
            val newDueDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
            // We can't actually set the dueDate here since it's a val in a data class
        }
    }
}
