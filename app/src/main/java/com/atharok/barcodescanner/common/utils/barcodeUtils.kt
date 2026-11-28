package com.atharok.barcodescanner.common.utils

import com.atharok.barcodescanner.domain.entity.barcode.Barcode
import com.atharok.barcodescanner.domain.entity.barcode.BarcodeType
import com.atharok.barcodescanner.domain.entity.barcode.QrCodeErrorCorrectionLevel
import com.atharok.barcodescanner.domain.library.qrParser.UPIParsedResult
import com.atharok.barcodescanner.domain.library.qrParser.UPIResultParser
import com.google.zxing.Result
import com.google.zxing.ResultMetadataType
import com.google.zxing.client.result.ParsedResult
import com.google.zxing.client.result.ParsedResultType
import com.google.zxing.client.result.ResultParser

private val upiParser by lazy { UPIResultParser() }

fun parseBarcode(barcode: Barcode): ParsedResult {
    val result = Result(barcode.contents, null, null, barcode.getBarcodeFormat())
    return upiParser.parse(result) ?: ResultParser.parseResult(result)
}

fun findBarcodeType(barcode: Barcode): BarcodeType {
    return when {
        barcode.is1DProductBarcodeFormat -> {
            if(barcode.isBookBarcode()) BarcodeType.BOOK else BarcodeType.UNKNOWN_PRODUCT
        }
        barcode.is1DIndustrialBarcodeFormat -> BarcodeType.INDUSTRIAL
        else -> {
            val parsedResult = parseBarcode(barcode)
            when(parsedResult.type){
                ParsedResultType.ADDRESSBOOK -> BarcodeType.CONTACT
                ParsedResultType.EMAIL_ADDRESS -> BarcodeType.MAIL
                ParsedResultType.PRODUCT -> BarcodeType.UNKNOWN_PRODUCT
                ParsedResultType.URI -> {
                    when(parsedResult) {
                        is UPIParsedResult -> BarcodeType.UPI
                        else -> BarcodeType.URL
                    }
                }
                ParsedResultType.TEXT -> BarcodeType.TEXT
                ParsedResultType.GEO -> BarcodeType.LOCALISATION
                ParsedResultType.TEL -> BarcodeType.PHONE
                ParsedResultType.SMS -> BarcodeType.SMS
                ParsedResultType.CALENDAR -> BarcodeType.AGENDA
                ParsedResultType.WIFI -> BarcodeType.WIFI
                ParsedResultType.ISBN -> BarcodeType.BOOK
                ParsedResultType.VIN -> BarcodeType.TEXT
                else -> BarcodeType.UNKNOWN
            }
        }
    }
}

fun getQrCodeErrorCorrectionLevel(errorCorrectionLevel: String?): QrCodeErrorCorrectionLevel =
    when(errorCorrectionLevel){
        "L" -> QrCodeErrorCorrectionLevel.L
        "M" -> QrCodeErrorCorrectionLevel.M
        "Q" -> QrCodeErrorCorrectionLevel.Q
        "H" -> QrCodeErrorCorrectionLevel.H
        else -> QrCodeErrorCorrectionLevel.NONE
    }

fun getQrCodeErrorCorrectionLevel(result: Result): QrCodeErrorCorrectionLevel {
    var errorCorrectionLevel: QrCodeErrorCorrectionLevel = QrCodeErrorCorrectionLevel.NONE
    result.resultMetadata?.let { metadata ->
        val errorCorrectionLevelStr = metadata[ResultMetadataType.ERROR_CORRECTION_LEVEL] as? String
        errorCorrectionLevel = getQrCodeErrorCorrectionLevel(errorCorrectionLevelStr)
    }
    return errorCorrectionLevel
}