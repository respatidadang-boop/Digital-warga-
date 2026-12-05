package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.KasWargaEntity
import com.example.data.model.PengaduanEntity
import com.example.data.model.PengumumanEntity
import com.example.data.model.PengurusEntity
import com.example.data.model.SuratPengantarEntity
import com.example.data.model.WargaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PengumumanDao {
    @Query("SELECT * FROM pengumuman ORDER BY dipin DESC, updatedAt DESC")
    fun observeAll(): Flow<List<PengumumanEntity>>

    @Query("SELECT * FROM pengumuman ORDER BY dipin DESC, updatedAt DESC")
    suspend fun getAll(): List<PengumumanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PengumumanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PengumumanEntity>)

    @Query("DELETE FROM pengumuman WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pengumuman")
    suspend fun deleteAll()
}

@Dao
interface SuratPengantarDao {
    @Query("SELECT * FROM surat_pengantar ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SuratPengantarEntity>>

    @Query("SELECT * FROM surat_pengantar ORDER BY updatedAt DESC")
    suspend fun getAll(): List<SuratPengantarEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SuratPengantarEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SuratPengantarEntity>)

    @Query("DELETE FROM surat_pengantar WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM surat_pengantar")
    suspend fun deleteAll()
}

@Dao
interface KasWargaDao {
    @Query("SELECT * FROM kas_warga ORDER BY tanggal DESC, updatedAt DESC")
    fun observeAll(): Flow<List<KasWargaEntity>>

    @Query("SELECT * FROM kas_warga ORDER BY tanggal DESC, updatedAt DESC")
    suspend fun getAll(): List<KasWargaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: KasWargaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<KasWargaEntity>)

    @Query("DELETE FROM kas_warga WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM kas_warga")
    suspend fun deleteAll()
}

@Dao
interface WargaDao {
    @Query("SELECT * FROM warga ORDER BY blokRumah ASC, namaLengkap ASC")
    fun observeAll(): Flow<List<WargaEntity>>

    @Query("SELECT * FROM warga ORDER BY blokRumah ASC, namaLengkap ASC")
    suspend fun getAll(): List<WargaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WargaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<WargaEntity>)

    @Query("DELETE FROM warga WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM warga")
    suspend fun deleteAll()
}

@Dao
interface PengaduanDao {
    @Query("SELECT * FROM pengaduan ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PengaduanEntity>>

    @Query("SELECT * FROM pengaduan ORDER BY updatedAt DESC")
    suspend fun getAll(): List<PengaduanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PengaduanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PengaduanEntity>)

    @Query("DELETE FROM pengaduan WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pengaduan")
    suspend fun deleteAll()
}

@Dao
interface PengurusDao {
    @Query("SELECT * FROM pengurus ORDER BY urutan ASC, nama ASC")
    fun observeAll(): Flow<List<PengurusEntity>>

    @Query("SELECT * FROM pengurus ORDER BY urutan ASC, nama ASC")
    suspend fun getAll(): List<PengurusEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PengurusEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PengurusEntity>)

    @Query("DELETE FROM pengurus WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pengurus")
    suspend fun deleteAll()
}

@Database(
    entities = [
        PengumumanEntity::class,
        SuratPengantarEntity::class,
        KasWargaEntity::class,
        WargaEntity::class,
        PengaduanEntity::class,
        PengurusEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pengumumanDao(): PengumumanDao
    abstract fun suratPengantarDao(): SuratPengantarDao
    abstract fun kasWargaDao(): KasWargaDao
    abstract fun wargaDao(): WargaDao
    abstract fun pengaduanDao(): PengaduanDao
    abstract fun pengurusDao(): PengurusDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "digital_warga.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
