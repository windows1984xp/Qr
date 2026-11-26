/*
 * Barcode Scanner
 * Copyright (C) 2026  Atharok
 *
 * This file is part of Barcode Scanner.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.atharok.barcodescanner.presentation.views.fragments.barcodeFormCreator

import android.Manifest
import android.app.Activity.RESULT_OK
import android.content.Intent
import android.content.Intent.EXTRA_USE_SYSTEM_CONTACTS_PICKER
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.ContactsPickerSessionContract.ACTION_PICK_CONTACTS
import android.provider.ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.RadioButton
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.atharok.barcodescanner.R
import com.atharok.barcodescanner.common.utils.showSimpleDialog
import com.atharok.barcodescanner.databinding.FragmentBarcodeFormCreatorQrContactBinding
import com.atharok.barcodescanner.domain.entity.Contact
import com.atharok.barcodescanner.domain.library.ContactReader
import com.atharok.barcodescanner.domain.library.EzvcardBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import ezvcard.Ezvcard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * Fragment that generates a QR code containing a contact (vCard).
 */
class BarcodeFormCreatorQrContactFragment : AbstractBarcodeFormCreatorQrFragment() {

    private val contactReader: ContactReader by inject()

    private var _binding: FragmentBarcodeFormCreatorQrContactBinding? = null
    private val viewBinding get() = _binding!!

    private var alertDialog: AlertDialog? = null

    private val mailTypes by lazy {
        listOf(
            getString(R.string.spinner_type_work),
            getString(R.string.spinner_type_home),
            getString(R.string.spinner_type_other)
        )
    }

    private val phoneTypes by lazy {
        listOf(
            getString(R.string.spinner_type_mobile),
            getString(R.string.spinner_type_work),
            getString(R.string.spinner_type_home),
            getString(R.string.spinner_type_fax),
            getString(R.string.spinner_type_other)
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBarcodeFormCreatorQrContactBinding.inflate(inflater, container, false)
        configureMenu()
        return viewBinding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        alertDialog?.dismiss()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configureMailAutoCompleteTextView()
        configurePhoneAutoCompleteTextView()
        configureOnClickImportFromContact()
    }

    override fun getBarcodeTextFromForm(): String {
        hideSoftKeyboard()

        val vCard = EzvcardBuilder().apply {

            createStructuredName(
                viewBinding.fragmentBarcodeFormCreatorQrContactNameInputEditText.text.toString(),
                viewBinding.fragmentBarcodeFormCreatorQrContactFirstNameInputEditText.text.toString(),
                getCivil()
            )
            createOrganization(viewBinding.fragmentBarcodeFormCreatorQrContactOrganisationInputEditText.text.toString())
            createJobTitle(viewBinding.fragmentBarcodeFormCreatorQrContactJobTitleInputEditText.text.toString())
            createUrl(viewBinding.fragmentBarcodeFormCreatorQrContactWebSiteInputEditText.text.toString())
            addEmail(requireContext(),
                viewBinding.fragmentBarcodeFormCreatorQrContactMail1InputEditText.text.toString(),
                viewBinding.contactMail1AutoCompleteTextView.text.toString()
            )
            addEmail(requireContext(),
                viewBinding.fragmentBarcodeFormCreatorQrContactMail2InputEditText.text.toString(),
                viewBinding.contactMail2AutoCompleteTextView.text.toString()
            )
            addEmail(requireContext(),
                viewBinding.fragmentBarcodeFormCreatorQrContactMail3InputEditText.text.toString(),
                viewBinding.contactMail3AutoCompleteTextView.text.toString()
            )
            addPhone(requireContext(),
                viewBinding.fragmentBarcodeFormCreatorQrContactPhone1InputEditText.text.toString(),
                viewBinding.contactPhone1AutoCompleteTextView.text.toString()
            )
            addPhone(requireContext(),
                viewBinding.fragmentBarcodeFormCreatorQrContactPhone2InputEditText.text.toString(),
                viewBinding.contactPhone2AutoCompleteTextView.text.toString()
            )
            addPhone(requireContext(),
                viewBinding.fragmentBarcodeFormCreatorQrContactPhone3InputEditText.text.toString(),
                viewBinding.contactPhone3AutoCompleteTextView.text.toString()
            )
            createAddress(
                mStreet = viewBinding.fragmentBarcodeFormCreatorQrContactStreetAddressInputEditText.text.toString(),
                mPostalCode = viewBinding.fragmentBarcodeFormCreatorQrContactPostalCodeInputEditText.text.toString(),
                mCity = viewBinding.fragmentBarcodeFormCreatorQrContactCityInputEditText.text.toString(),
                mCountry = viewBinding.fragmentBarcodeFormCreatorQrContactCountryInputEditText.text.toString(),
                mRegion = viewBinding.fragmentBarcodeFormCreatorQrContactRegionInputEditText.text.toString()
            )
            createNote(viewBinding.fragmentBarcodeFormCreatorQrContactNotesInputEditText.text.toString())
        }.build()

        return Ezvcard.write(vCard).prodId(false).go()
    }

    private fun configureMailAutoCompleteTextView(){
        configureAutoCompleteTextView(
            values = mailTypes,
            autoCompleteTextView1 = viewBinding.contactMail1AutoCompleteTextView,
            autoCompleteTextView2 = viewBinding.contactMail2AutoCompleteTextView,
            autoCompleteTextView3 = viewBinding.contactMail3AutoCompleteTextView,
        )
    }

    private fun configurePhoneAutoCompleteTextView(){
        configureAutoCompleteTextView(
            values = phoneTypes,
            autoCompleteTextView1 = viewBinding.contactPhone1AutoCompleteTextView,
            autoCompleteTextView2 = viewBinding.contactPhone2AutoCompleteTextView,
            autoCompleteTextView3 = viewBinding.contactPhone3AutoCompleteTextView,
        )
    }

    private fun configureAutoCompleteTextView(
        values: List<String>,
        autoCompleteTextView1: MaterialAutoCompleteTextView,
        autoCompleteTextView2: MaterialAutoCompleteTextView,
        autoCompleteTextView3: MaterialAutoCompleteTextView,
    ){
        val adapter = ArrayAdapter<String>(requireContext(), R.layout.template_spinner_item, values)
        adapter.setDropDownViewResource(R.layout.template_spinner_item)
        autoCompleteTextView1.apply {
            setAdapter(adapter)
            setText(adapter.getItem(0), false)
        }
        autoCompleteTextView2.apply {
            setAdapter(adapter)
            setText(adapter.getItem(0), false)
        }
        autoCompleteTextView3.apply {
            setAdapter(adapter)
            setText(adapter.getItem(0), false)
        }
    }

    private fun getCivil(): String {
        val civilText = viewBinding.fragmentBarcodeFormCreatorQrContactCivilRadioGroup
            .findViewById<RadioButton>(viewBinding.fragmentBarcodeFormCreatorQrContactCivilRadioGroup.checkedRadioButtonId)
            .text.toString()

        return if(civilText == getString(R.string.qr_code_text_radio_button_label_none)) "" else civilText
    }

    // ---- Import from Contact --------------------------------------------------------------------

    private fun configureOnClickImportFromContact(){
        viewBinding.fragmentBarcodeFormCreatorQrContactImportationButton.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                val requestedFields = arrayListOf(
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
                    //ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
                )
                val intent = Intent(ACTION_PICK_CONTACTS).apply {
                    putExtra(EXTRA_USE_SYSTEM_CONTACTS_PICKER, true)
                    putStringArrayListExtra(
                        EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS,
                        requestedFields
                    )
                }
                pickContact.launch(intent)
            } else {
                requestPermission.launch(Manifest.permission.READ_CONTACTS)
            }
        }
    }

    private fun fillAllField(contact: Contact) {
        clearAllInputs()

        viewBinding.fragmentBarcodeFormCreatorQrContactNameInputEditText.setText(contact.lastName)

        viewBinding.fragmentBarcodeFormCreatorQrContactFirstNameInputEditText.setText(contact.firstName)

        viewBinding.fragmentBarcodeFormCreatorQrContactOrganisationInputEditText.setText(contact.organization)

        viewBinding.fragmentBarcodeFormCreatorQrContactWebSiteInputEditText.setText(contact.website)

        if (contact.emails.isNotEmpty())
            fillEmailField(
                viewBinding.fragmentBarcodeFormCreatorQrContactMail1InputEditText,
                viewBinding.contactMail1AutoCompleteTextView,
                contact.emails.first()
            )

        if (contact.emails.size > 1)
            fillEmailField(
                viewBinding.fragmentBarcodeFormCreatorQrContactMail2InputEditText,
                viewBinding.contactMail2AutoCompleteTextView,
                contact.emails[1]
            )

        if (contact.emails.size > 2)
            fillEmailField(
                viewBinding.fragmentBarcodeFormCreatorQrContactMail3InputEditText,
                viewBinding.contactMail3AutoCompleteTextView,
                contact.emails[2]
            )

        if (contact.phones.isNotEmpty())
            fillPhoneField(
                viewBinding.fragmentBarcodeFormCreatorQrContactPhone1InputEditText,
                viewBinding.contactPhone1AutoCompleteTextView,
                contact.phones.first()
            )

        if (contact.phones.size > 1)
            fillPhoneField(
                viewBinding.fragmentBarcodeFormCreatorQrContactPhone2InputEditText,
                viewBinding.contactPhone2AutoCompleteTextView,
                contact.phones[1]
            )

        if (contact.phones.size > 2)
            fillPhoneField(
                viewBinding.fragmentBarcodeFormCreatorQrContactPhone3InputEditText,
                viewBinding.contactPhone3AutoCompleteTextView,
                contact.phones[2]
            )

        viewBinding.fragmentBarcodeFormCreatorQrContactStreetAddressInputEditText.setText(contact.structuredPostal)
    }

    private fun fillEmailField(editText: TextInputEditText, autoCompleteTextView: MaterialAutoCompleteTextView, email: Pair<String, Int>) {
        editText.setText(email.first)

        val typeIndex = when(email.second) {
            ContactsContract.CommonDataKinds.Email.TYPE_WORK -> 0
            ContactsContract.CommonDataKinds.Email.TYPE_HOME -> 1
            else -> 2
        }

        autoCompleteTextView.setText(mailTypes[typeIndex], false)
    }

    private fun fillPhoneField(editText: TextInputEditText, autoCompleteTextView: MaterialAutoCompleteTextView, phone: Pair<String, Int>) {
        editText.setText(phone.first)

        val typeIndex = when(phone.second) {
            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> 0
            ContactsContract.CommonDataKinds.Phone.TYPE_WORK -> 1
            ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> 2
            ContactsContract.CommonDataKinds.Phone.TYPE_FAX_HOME, ContactsContract.CommonDataKinds.Phone.TYPE_FAX_WORK, ContactsContract.CommonDataKinds.Phone.TYPE_OTHER_FAX -> 3
            else -> 4
        }

        autoCompleteTextView.setText(phoneTypes[typeIndex], false)
    }

    // ---- Contact Activity ----

    private val pickContact: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if(result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri ->
                    lifecycleScope.launch {
                        try {
                            val contact = withContext(Dispatchers.IO) { contactReader.readFromContactUri(uri) }
                            if (contact != null) {
                                fillAllField(contact)
                            } else {
                                showDialog(
                                    titleRes = R.string.error,
                                    message = getString(
                                        R.string.scan_error_exception_label,
                                        "No data found."
                                    )
                                )
                            }
                        } catch (e: ContactReader.ContactReadException) {
                            showDialog(
                                titleRes = R.string.error,
                                message = getString(
                                    R.string.scan_error_exception_label,
                                    "Failed to read contact : $e"
                                )
                            )
                        }
                    }
                }
            }
        }


    // ---- Permissions (Android 16 or less) ----

    private val requestPermission: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            if(it) {
                val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
                pickContact.launch(intent)
            } else {
                Snackbar.make(
                    viewBinding.root,
                    getString(R.string.snack_bar_message_permission_refused),
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }

    // ----

    private fun clearAllInputs(){

        viewBinding.fragmentBarcodeFormCreatorQrContactNameInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactFirstNameInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactOrganisationInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactJobTitleInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactWebSiteInputEditText.setText("")

        viewBinding.fragmentBarcodeFormCreatorQrContactMail1InputEditText.setText("")
        viewBinding.contactMail1AutoCompleteTextView.setText(mailTypes[0], false)
        viewBinding.fragmentBarcodeFormCreatorQrContactMail2InputEditText.setText("")
        viewBinding.contactMail2AutoCompleteTextView.setText(mailTypes[0], false)
        viewBinding.fragmentBarcodeFormCreatorQrContactMail3InputEditText.setText("")
        viewBinding.contactMail3AutoCompleteTextView.setText(mailTypes[0], false)

        viewBinding.fragmentBarcodeFormCreatorQrContactPhone1InputEditText.setText("")
        viewBinding.contactPhone1AutoCompleteTextView.setText(phoneTypes[0], false)
        viewBinding.fragmentBarcodeFormCreatorQrContactPhone2InputEditText.setText("")
        viewBinding.contactPhone2AutoCompleteTextView.setText(phoneTypes[0], false)
        viewBinding.fragmentBarcodeFormCreatorQrContactPhone3InputEditText.setText("")
        viewBinding.contactPhone3AutoCompleteTextView.setText(phoneTypes[0], false)

        viewBinding.fragmentBarcodeFormCreatorQrContactStreetAddressInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactPostalCodeInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactCityInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactCountryInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactRegionInputEditText.setText("")
        viewBinding.fragmentBarcodeFormCreatorQrContactNotesInputEditText.setText("")
    }

    // ---- AlertDialog ----

    private fun showDialog(@StringRes titleRes: Int, message: String) {
        alertDialog = showSimpleDialog(requireActivity(), titleRes, message)
    }
}