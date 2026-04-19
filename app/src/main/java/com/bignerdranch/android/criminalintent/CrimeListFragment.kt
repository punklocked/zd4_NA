package com.bignerdranch.android.criminalintent

import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LIST_DATE_FORMAT = "EEE, MMM, dd"

class CrimeListFragment : Fragment() {
    private lateinit var crimeRepository: CrimeRepository
    private lateinit var addCrimeButton: Button
    private lateinit var crimeRecyclerView: RecyclerView
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        crimeRepository = CrimeRepository.get()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_crime_list, container, false)
        addCrimeButton = view.findViewById(R.id.add_crime_button)
        crimeRecyclerView = view.findViewById(R.id.crime_recycler_view)
        emptyView = view.findViewById(R.id.crime_empty_view)
        crimeRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        addCrimeButton.setOnClickListener {
            createCrime()
        }
        return view
    }

    override fun onResume() {
        super.onResume()
        loadCrimes()
    }

    private fun loadCrimes() {
        viewLifecycleOwner.lifecycleScope.launch {
            val crimes = withContext(Dispatchers.IO) {
                crimeRepository.getCrimes()
            }
            crimeRecyclerView.adapter = CrimeAdapter(crimes)
            emptyView.visibility = if (crimes.isEmpty()) View.VISIBLE else View.GONE
            crimeRecyclerView.visibility = if (crimes.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun createCrime() {
        viewLifecycleOwner.lifecycleScope.launch {
            val newCrime = withContext(Dispatchers.IO) {
                Crime().also { crimeRepository.addCrime(it) }
            }
            (activity as? MainActivity)?.showCrime(newCrime.id)
        }
    }

    private inner class CrimeHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val titleTextView: TextView = view.findViewById(R.id.crime_item_title)
        private val dateTextView: TextView = view.findViewById(R.id.crime_item_date)
        private val deleteButton: Button = view.findViewById(R.id.crime_item_delete)

        fun bind(crime: Crime) {
            titleTextView.text = crime.title.ifBlank { getString(R.string.crime_item_untitled) }
            dateTextView.text = DateFormat.format(LIST_DATE_FORMAT, crime.date).toString()

            itemView.setOnClickListener {
                (activity as? MainActivity)?.showCrime(crime.id)
            }

            deleteButton.setOnClickListener {
                viewLifecycleOwner.lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        crimeRepository.deleteCrime(crime)
                    }
                    loadCrimes()
                }
            }
        }
    }

    private inner class CrimeAdapter(
        private val crimes: List<Crime>
    ) : RecyclerView.Adapter<CrimeHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CrimeHolder {
            val view = layoutInflater.inflate(R.layout.list_item_crime, parent, false)
            return CrimeHolder(view)
        }

        override fun onBindViewHolder(holder: CrimeHolder, position: Int) {
            holder.bind(crimes[position])
        }

        override fun getItemCount(): Int = crimes.size
    }
}
