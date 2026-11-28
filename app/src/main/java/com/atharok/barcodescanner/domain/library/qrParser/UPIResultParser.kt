package com.atharok.barcodescanner.domain.library.qrParser

import androidx.core.net.toUri
import com.google.zxing.Result
import com.google.zxing.client.result.ResultParser

class UPIResultParser : ResultParser() {

    override fun parse(result: Result): UPIParsedResult? {
        val rawText = getMassagedText(result).trim()
        if (!rawText.startsWith("upi://", ignoreCase = true)) return null

        val uri = rawText.toUri()
        fun p(key: String) = uri.getQueryParameter(key)?.trim()?.takeIf { it.isNotEmpty() }

        return UPIParsedResult(
            uri = rawText,
            payeeAddress = p("pa"),
            payeeName = p("pn"),
            amount = p("am"),
            currency = p("cu"),
            note = p("tn")
        )
    }
}