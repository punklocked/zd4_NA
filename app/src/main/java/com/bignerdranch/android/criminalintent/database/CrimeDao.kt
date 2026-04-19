package com.bignerdranch.android.criminalintent.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bignerdranch.android.criminalintent.Crime
import java.util.UUID

@Dao
interface CrimeDao {
    @Query("SELECT * FROM Crime ORDER BY date LIMIT 1")
    suspend fun getCrime(): Crime?

    @Query("SELECT * FROM Crime WHERE id = :crimeId LIMIT 1")
    suspend fun getCrime(crimeId: UUID): Crime?

    @Query("SELECT * FROM Crime ORDER BY date DESC")
    suspend fun getCrimes(): List<Crime>

    @Insert
    suspend fun addCrime(crime: Crime)

    @Update
    suspend fun updateCrime(crime: Crime)

    @Delete
    suspend fun deleteCrime(crime: Crime)
}
