package com.atharok.barcodescanner.domain.entity

/**
 * Useful when retrieving a contact in order to generate a QR code from it.
 */
data class Contact(
    val lookupKey: String,
    val name: String,
    val firstName: String,
    val lastName: String,
    val organization: String,
    val website: String,
    val emails: List<Pair<String, Int>>,
    val phones: List<Pair<String, Int>>,
    val structuredPostal: String
)
