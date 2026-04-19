package com.bignerdranch.android.criminalintent

import android.content.Context
import androidx.room.Room
import com.bignerdranch.android.criminalintent.database.CrimeDatabase
import com.bignerdranch.android.criminalintent.database.migration_1_2
import com.bignerdranch.android.criminalintent.database.migration_2_3
import java.util.UUID

private const val DATABASE_NAME = "crime-database"

class CrimeRepository private constructor(context: Context) {
    private val database: CrimeDatabase = Room.databaseBuilder(
        context.applicationContext,
        CrimeDatabase::class.java,
        DATABASE_NAME
    )
        .addMigrations(migration_1_2, migration_2_3)
        .build()

    suspend fun getCrime(): Crime? {
        return database.crimeDao().getCrime()
    }

    suspend fun getCrime(crimeId: UUID): Crime? {
        return database.crimeDao().getCrime(crimeId)
    }

    suspend fun getCrimes(): List<Crime> {
        return database.crimeDao().getCrimes()
    }

    suspend fun updateCrime(crime: Crime) {
        database.crimeDao().updateCrime(crime)
    }

    suspend fun addCrime(crime: Crime) {
        database.crimeDao().addCrime(crime)
    }

    suspend fun deleteCrime(crime: Crime) {
        database.crimeDao().deleteCrime(crime)
    }

    companion object {
        private var INSTANCE: CrimeRepository? = null

        fun initialize(context: Context) {
            if (INSTANCE == null) {
                INSTANCE = CrimeRepository(context)
            }
        }

        fun get(): CrimeRepository {
            return checkNotNull(INSTANCE) {
                "CrimeRepository must be initialized"
            }
        }
    }
}
