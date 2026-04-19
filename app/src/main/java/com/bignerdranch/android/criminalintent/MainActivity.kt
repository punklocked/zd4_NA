package com.bignerdranch.android.criminalintent

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import java.util.UUID

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
        if (currentFragment == null) {
            val fragment = CrimeFragment()
            supportFragmentManager.beginTransaction().add(R.id.fragment_container, fragment).commit()
        }
    }

    fun showCrimeList() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, CrimeListFragment())
            .addToBackStack(null)
            .commit()
    }

    fun showCrime(crimeId: UUID) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, CrimeFragment.newInstance(crimeId))
            .addToBackStack(null)
            .commit()
    }
}
