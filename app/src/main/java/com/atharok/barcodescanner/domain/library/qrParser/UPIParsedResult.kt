package com.atharok.barcodescanner.domain.library.qrParser

import com.google.zxing.client.result.ParsedResult
import com.google.zxing.client.result.ParsedResultType

class UPIParsedResult(
    val uri: String,
    val payeeAddress: String?,         // pa (VPA)
    val payeeName: String?,            // pn
    val amount: String?,               // am
    val currency: String?,             // cu
    val note: String?,                 // tn
) : ParsedResult(ParsedResultType.URI) {

    override fun getDisplayResult(): String = buildString {
        payeeName?.let { append(it).append('\n') }
        append(payeeAddress)
        amount?.let { append('\n').append(currency ?: "INR").append(' ').append(it) }
        note?.let { append('\n').append(it) }
    }
}