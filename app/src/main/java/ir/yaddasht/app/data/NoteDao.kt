package ir.yaddasht.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun allNotesSync(): List<Note>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeNote(id: Long): Flow<Note?>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 3")
    suspend fun getRecentNotes(): List<Note>

    @Query("SELECT COUNT(*) FROM attachments WHERE noteId = :noteId")
    suspend fun attachmentCount(noteId: Long): Int

    @Query("SELECT noteId, COUNT(*) as count FROM attachments GROUP BY noteId")
    fun observeAttachmentCounts(): Flow<List<AttachmentCount>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId")
    suspend fun attachmentsByNote(noteId: Long): List<Attachment>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId")
    fun observeAttachments(noteId: Long): Flow<List<Attachment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: Note): Long

    @Query("SELECT * FROM notes WHERE remoteId = :remoteId LIMIT 1")
    suspend fun noteByRemoteId(remoteId: String): Note?

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL AND remoteId IS NULL ORDER BY createdAt ASC")
    suspend fun notesWithoutRemoteId(): List<Note>

    @Query("UPDATE notes SET remoteId = :remoteId WHERE id = :id")
    suspend fun setRemoteId(id: Long, remoteId: String)

    // ABORT: اگرremote_id از قبل بود خطا می‌دهد و تکراری درج نمی‌شود.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRemote(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM notes WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashedNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    suspend fun trashedNotesSync(): List<Note>

    @Query("UPDATE notes SET deletedAt = :at WHERE id = :id")
    suspend fun trashById(id: Long, at: Long)

    @Query("UPDATE notes SET deletedAt = NULL WHERE id = :id")
    suspend fun restoreById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: Attachment): Long

    @Delete
    suspend fun deleteAttachment(attachment: Attachment)
}
