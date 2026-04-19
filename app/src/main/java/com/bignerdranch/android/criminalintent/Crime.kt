package com.bignerdranch.android.criminalintent

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

@Entity
data class Crime(
    @PrimaryKey val id: UUID = UUID.randomUUID(),
    val date: Date = Date(),
    var title: String = "",
    var isSolved: Boolean = false,
    var suspect: String = "",
    var suspectPhoneNumber: String = ""
)
