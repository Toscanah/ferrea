package com.ferrea.core.ui.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.DecimalFormatSymbols
import com.ferrea.domain.text.Words

/**
 * Shows the device's decimal separator in a number field. The stored text keeps its dot,
 * so parsing does not depend on the locale. Same length, so the cursor needs no mapping.
 */
object DecimalSeparatorTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val separator = DecimalFormatSymbols.getInstance(Words.numberLocale()).decimalSeparator
        return TransformedText(AnnotatedString(text.text.replace('.', separator)), OffsetMapping.Identity)
    }
}
