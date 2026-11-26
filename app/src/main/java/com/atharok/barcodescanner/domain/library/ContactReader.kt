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

package com.atharok.barcodescanner.domain.library

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import com.atharok.barcodescanner.domain.entity.Contact

class ContactReader(private val context: Context) {

    class ContactReadException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private fun Cursor.getIntOrDefault(index: Int, default: Int): Int =
        if (index >= 0 && !isNull(index)) getInt(index) else default

    suspend fun readFromContactUri(uri: Uri): Contact? {

        val projection = arrayOf(
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Data.MIMETYPE, // Type of data (StructuredName, Phone, Email, etc...)
            ContactsContract.Data.DATA1, // The actual data (PhoneNumber, Email, etc...)
            ContactsContract.Data.DATA2, // EmailType, NumberType, FirstName (StructuredName)
            ContactsContract.Data.DATA3, // LastName (StructuredName)
        )

        // We use 'LOOKUP_KEY' as a unique ID to aggregate all contact info related to a same person
        val contactsMap = mutableMapOf<String, Contact>()

        val queryUri = if (Build.VERSION.SDK_INT >= 37) {
            uri
        } else {
            Uri.withAppendedPath(uri, ContactsContract.Contacts.Data.CONTENT_DIRECTORY)
        }

        try {
            val cursor = context.contentResolver.query(queryUri, projection, null, null, null)
                ?: throw ContactReadException("No cursor returned for $queryUri")

            cursor.use {

                // Required columns: throw if missing
                val lookupKeyIdx = it.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
                val mimeTypeIdx = it.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
                val nameIdx = it.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)

                // Optional columns: -1 if missing, handled below
                val data1Idx = it.getColumnIndex(ContactsContract.Data.DATA1)
                val data2Idx = it.getColumnIndex(ContactsContract.Data.DATA2)
                val data3Idx = it.getColumnIndex(ContactsContract.Data.DATA3)

                while (it.moveToNext()) {
                    val lookupKey = it.getString(lookupKeyIdx) ?: continue
                    val mimeType = it.getString(mimeTypeIdx) ?: continue
                    val name = it.getString(nameIdx).orEmpty()
                    val data1 = it.getString(data1Idx).orEmpty()

                    val isStructuredName = mimeType == ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    val firstName = if (isStructuredName && data2Idx >= 0) it.getString(data2Idx) else null
                    val lastName = if (isStructuredName && data3Idx >= 0) it.getString(data3Idx) else null

                    val organization = if (mimeType == ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE) data1 else null

                    val website = if (mimeType == ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE) data1 else null

                    val isEmail = mimeType == ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE
                    val email = if (isEmail) Pair(data1, it.getIntOrDefault(data2Idx, ContactsContract.CommonDataKinds.Email.TYPE_OTHER)) else null

                    val isPhone = mimeType == ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    val phone = if (isPhone) Pair(data1, it.getIntOrDefault(data2Idx, ContactsContract.CommonDataKinds.Phone.TYPE_OTHER)) else null

                    val structuredPostal = if (mimeType == ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE) data1 else null

                    val existingContact = contactsMap[lookupKey]
                    if (existingContact != null) {
                        contactsMap[lookupKey] = existingContact.copy(
                            firstName = firstName ?: existingContact.firstName,
                            lastName = lastName ?: existingContact.lastName,
                            organization = organization ?: existingContact.organization,
                            website = website ?: existingContact.website,
                            emails = if (email != null) existingContact.emails + email else existingContact.emails,
                            phones = if (phone != null) existingContact.phones + phone else existingContact.phones,
                            structuredPostal = structuredPostal ?: existingContact.structuredPostal
                        )
                    } else {
                        contactsMap[lookupKey] = Contact(
                            lookupKey = lookupKey,
                            name = name,
                            firstName = firstName.orEmpty(),
                            lastName = lastName.orEmpty(),
                            organization = organization.orEmpty(),
                            website = website.orEmpty(),
                            emails = if (email != null) listOf(email) else emptyList(),
                            phones = if (phone != null) listOf(phone) else emptyList(),
                            structuredPostal = structuredPostal.orEmpty()
                        )
                    }
                }
            }
        } catch (e: SecurityException) {
            throw ContactReadException("Permission denied while reading contact", e)
        } catch (e: IllegalArgumentException) {
            // Invalid column, invalid URI, missing required column...
            throw ContactReadException("Invalid contact query: ${e.message}", e)
        }

        return contactsMap.values.firstOrNull()
    }
}