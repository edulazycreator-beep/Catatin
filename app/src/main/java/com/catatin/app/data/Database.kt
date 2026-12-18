package com.catatin.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM contact WHERE archived = 0 ORDER BY name COLLATE NOCASE")
    fun observeActive(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contact WHERE id = :id")
    fun observe(id: Long): Flow<ContactEntity?>

    @Query("SELECT * FROM contact")
    suspend fun all(): List<ContactEntity>

    @Insert
    suspend fun insert(contact: ContactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contacts: List<ContactEntity>)

    @Update
    suspend fun update(contact: ContactEntity)

    @Query("DELETE FROM contact")
    suspend fun clear()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY date, createdAt")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY date, createdAt")
    suspend fun allActive(): List<TransactionEntity>

    @Query("SELECT * FROM transactions")
    suspend fun all(): List<TransactionEntity>

    @Insert
    suspend fun insert(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<TransactionEntity>)

    @Query("UPDATE transactions SET deletedAt = :at WHERE id = :id")
    suspend fun softDelete(id: Long, at: Long?)

    @Query("DELETE FROM transactions")
    suspend fun clear()
}

class Converters {
    @TypeConverter fun contactTypeToString(v: ContactType): String = v.name
    @TypeConverter fun stringToContactType(v: String): ContactType = ContactType.valueOf(v)
    @TypeConverter fun txKindToString(v: TxKind): String = v.name
    @TypeConverter fun stringToTxKind(v: String): TxKind = TxKind.valueOf(v)
}

@Database(entities = [ContactEntity::class, TransactionEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "catatin.db").build()
    }
}
