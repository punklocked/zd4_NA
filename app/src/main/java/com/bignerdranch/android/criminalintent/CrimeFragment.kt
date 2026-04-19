package com.bignerdranch.android.criminalintent

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val DATE_FORMAT = "EEE, MMM, dd"
private const val ARG_CRIME_ID = "crime_id"

class CrimeFragment : Fragment() {
    private var crime: Crime? = null
    private var isPersistedCrime = false
    private var isUpdatingUi = false
    private var canPickContact = false

    private lateinit var crimeRepository: CrimeRepository
    private lateinit var titleField: EditText
    private lateinit var dateButton: Button
    private lateinit var solvedCheckBox: CheckBox
    private lateinit var suspectButton: Button
    private lateinit var reportButton: Button
    private lateinit var callSuspectButton: Button
    private lateinit var crimeListButton: Button
    private lateinit var noSelectionText: TextView

    private val pickContact = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != android.app.Activity.RESULT_OK) {
            return@registerForActivityResult
        }

        val contactUri = result.data?.data ?: return@registerForActivityResult
        fetchContact(contactUri)
    }

    private val requestContactsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchPickContact()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        crimeRepository = CrimeRepository.get()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_crime, container, false)
        titleField = view.findViewById(R.id.crime_title)
        dateButton = view.findViewById(R.id.crime_date)
        solvedCheckBox = view.findViewById(R.id.crime_solved)
        suspectButton = view.findViewById(R.id.crime_suspect)
        reportButton = view.findViewById(R.id.crime_report)
        callSuspectButton = view.findViewById(R.id.crime_call_suspect)
        crimeListButton = view.findViewById(R.id.crime_list)
        noSelectionText = view.findViewById(R.id.crime_no_selection)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configureListeners()
        loadCrime()
    }

    override fun onResume() {
        super.onResume()
        if (view != null) {
            loadCrime()
        }
    }

    private fun configureListeners() {
        titleField.doOnTextChanged { text, _, _, _ ->
            if (isUpdatingUi) return@doOnTextChanged
            val currentCrime = crime ?: return@doOnTextChanged
            if (!isPersistedCrime) return@doOnTextChanged
            currentCrime.title = text?.toString().orEmpty()
            saveCrime(currentCrime)
        }

        solvedCheckBox.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            val currentCrime = crime ?: return@setOnCheckedChangeListener
            if (!isPersistedCrime) return@setOnCheckedChangeListener
            currentCrime.isSolved = isChecked
            saveCrime(currentCrime)
        }

        reportButton.setOnClickListener {
            val currentCrime = crime ?: return@setOnClickListener
            val reportIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getCrimeReport(currentCrime))
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.crime_report_text))
            }

            val chooserIntent = Intent.createChooser(reportIntent, getString(R.string.send_report))
            startActivity(chooserIntent)
        }

        suspectButton.setOnClickListener {
            if (hasReadContactsPermission()) {
                launchPickContact()
            } else {
                requestContactsPermission.launch(Manifest.permission.READ_CONTACTS)
            }
        }

        callSuspectButton.setOnClickListener {
            val phoneNumber = crime?.suspectPhoneNumber.orEmpty()
            if (phoneNumber.isBlank()) {
                return@setOnClickListener
            }

            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
            startActivity(dialIntent)
        }

        crimeListButton.setOnClickListener {
            (activity as? MainActivity)?.showCrimeList()
        }

        val pickContactIntent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
        canPickContact = requireActivity().packageManager.resolveActivity(
            pickContactIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        ) != null
    }

    private fun loadCrime() {
        val requestedCrimeId = arguments?.getString(ARG_CRIME_ID)?.let(UUID::fromString)
        viewLifecycleOwner.lifecycleScope.launch {
            val loadedCrimeResult = withContext(Dispatchers.IO) {
                when {
                    requestedCrimeId != null -> {
                        val existingCrime = crimeRepository.getCrime(requestedCrimeId)
                        (existingCrime ?: Crime()) to (existingCrime != null)
                    }
                    else -> {
                        val existingCrime = crimeRepository.getCrime()
                        (existingCrime ?: Crime()) to (existingCrime != null)
                    }
                }
            }
            val loadedCrime = loadedCrimeResult.first
            crime = loadedCrime
            isPersistedCrime = loadedCrimeResult.second
            updateUI(loadedCrime)
        }
    }

    private fun launchPickContact() {
        val pickContactIntent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
        pickContact.launch(pickContactIntent)
    }

    private fun fetchContact(contactUri: Uri) {
        val contentResolver = requireActivity().contentResolver
        viewLifecycleOwner.lifecycleScope.launch {
            val currentCrime = crime ?: return@launch

            val updatedCrime = withContext(Dispatchers.IO) {
                val queryFields = arrayOf(
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.Contacts._ID
                )

                contentResolver.query(
                    contactUri,
                    queryFields,
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (!cursor.moveToFirst()) {
                        return@withContext currentCrime
                    }

                    currentCrime.suspect = cursor.getString(0)
                    currentCrime.suspectPhoneNumber = fetchPhoneNumber(cursor.getString(1))
                    if (isPersistedCrime) {
                        crimeRepository.updateCrime(currentCrime)
                    }
                }

                currentCrime
            }

            crime = updatedCrime
            updateUI(updatedCrime)
        }
    }

    private fun fetchPhoneNumber(contactId: String): String {
        val contentResolver = requireActivity().contentResolver
        val phoneUri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
        val selection = "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"
        val selectionArgs = arrayOf(contactId)

        contentResolver.query(
            phoneUri,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getString(0)
            }
        }

        return ""
    }

    private fun saveCrime(currentCrime: Crime) {
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            crimeRepository.updateCrime(currentCrime)
        }
    }

    private fun updateUI(currentCrime: Crime) {
        isUpdatingUi = true
        noSelectionText.visibility = if (isPersistedCrime) View.GONE else View.VISIBLE
        titleField.setText(currentCrime.title)
        dateButton.apply {
            text = currentCrime.date.toString()
            isEnabled = false
        }
        solvedCheckBox.isChecked = currentCrime.isSolved
        titleField.isEnabled = isPersistedCrime
        solvedCheckBox.isEnabled = isPersistedCrime
        suspectButton.text = if (currentCrime.suspect.isBlank()) {
            getString(R.string.crime_suspect_text)
        } else {
            currentCrime.suspect
        }
        suspectButton.isEnabled = isPersistedCrime && canPickContact
        reportButton.isEnabled = isPersistedCrime
        callSuspectButton.isEnabled = isPersistedCrime && currentCrime.suspectPhoneNumber.isNotBlank()
        isUpdatingUi = false
    }

    private fun hasReadContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun getCrimeReport(currentCrime: Crime): String {
        val solvedString = if (currentCrime.isSolved) {
            getString(R.string.crime_report_solved)
        } else {
            getString(R.string.crime_report_unsolved)
        }

        val dateString = DateFormat.format(DATE_FORMAT, currentCrime.date).toString()
        val suspect = if (currentCrime.suspect.isBlank()) {
            getString(R.string.crime_report_no_suspect)
        } else {
            getString(R.string.crime_report_suspect, currentCrime.suspect)
        }

        return getString(
            R.string.crime_report,
            currentCrime.title.ifBlank { getString(R.string.app_name) },
            dateString,
            solvedString,
            suspect
        )
    }

    companion object {
        fun newInstance(crimeId: UUID): CrimeFragment {
            return CrimeFragment().apply {
                arguments = bundleOf(ARG_CRIME_ID to crimeId.toString())
            }
        }
    }
}
