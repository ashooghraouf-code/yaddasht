package ir.yaddasht.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY dueDate ASC")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks")
    suspend fun allTasksSync(): List<Task>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY dueDate ASC LIMIT 3")
    suspend fun getRecentTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND deletedAt IS NULL")
    suspend fun getActiveTasksSync(): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): Task?

    @Query("UPDATE tasks SET isCompleted = 1 WHERE id = :id")
    suspend fun markCompleted(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Query("SELECT * FROM tasks WHERE remoteId = :remoteId LIMIT 1")
    suspend fun taskByRemoteId(remoteId: String): Task?

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL AND remoteId IS NULL ORDER BY dueDate ASC")
    suspend fun tasksWithoutRemoteId(): List<Task>

    @Query("UPDATE tasks SET remoteId = :remoteId WHERE id = :id")
    suspend fun setRemoteId(id: Long, remoteId: String)

    // ABORT: اگرremote_id از قبل بود خطا می‌دهد و تکراری درج نمی‌شود.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRemote(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM tasks WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashedTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    suspend fun trashedTasksSync(): List<Task>

    @Query("UPDATE tasks SET deletedAt = :at WHERE id = :id")
    suspend fun trashById(id: Long, at: Long)

    @Query("UPDATE tasks SET deletedAt = NULL WHERE id = :id")
    suspend fun restoreById(id: Long)

    @Query("SELECT * FROM task_attachments WHERE taskId = :taskId")
    fun observeTaskAttachments(taskId: Long): Flow<List<TaskAttachment>>

    @Query("SELECT * FROM task_attachments WHERE taskId = :taskId")
    suspend fun taskAttachmentsByTask(taskId: Long): List<TaskAttachment>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskAttachment(attachment: TaskAttachment): Long

    @Delete
    suspend fun deleteTaskAttachment(attachment: TaskAttachment)
}
