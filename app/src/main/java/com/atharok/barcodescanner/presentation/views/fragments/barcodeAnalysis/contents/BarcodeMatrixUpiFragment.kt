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

package com.atharok.barcodescanner.presentation.views.fragments.barcodeAnalysis.contents

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.atharok.barcodescanner.databinding.FragmentBarcodeMatrixUpiBinding
import com.atharok.barcodescanner.domain.entity.analysis.BarcodeAnalysis
import com.atharok.barcodescanner.domain.library.qrParser.UPIParsedResult
import com.google.zxing.client.result.ParsedResult
import com.google.zxing.client.result.ParsedResultType

/**
 * A simple [Fragment] subclass.
 */
class BarcodeMatrixUpiFragment: AbstractBarcodeMatrixFragment() {

    private var _binding: FragmentBarcodeMatrixUpiBinding? = null
    private val viewBinding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBarcodeMatrixUpiBinding.inflate(inflater, container, false)
        return viewBinding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun start(product: BarcodeAnalysis, parsedResult: ParsedResult) {
        if(parsedResult is UPIParsedResult && parsedResult.type == ParsedResultType.URI) {
            viewBinding.fragmentBarcodeMatrixUpiUriLayout.setContentsText(parsedResult.uri)
            viewBinding.fragmentBarcodeMatrixUpiIdLayout.setContentsText(parsedResult.payeeAddress)
            viewBinding.fragmentBarcodeMatrixUpiPayeeNameLayout.setContentsText(parsedResult.payeeName)
            viewBinding.fragmentBarcodeMatrixUpiAmountLayout.setContentsText(parsedResult.amount)
            viewBinding.fragmentBarcodeMatrixUpiCurrencyLayout.setContentsText(parsedResult.currency)
            viewBinding.fragmentBarcodeMatrixUpiDescriptionLayout.setContentsText(parsedResult.note)
        } else {
            viewBinding.root.visibility = View.GONE
        }
    }
}