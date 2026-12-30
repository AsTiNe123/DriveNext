package com.example.drivenext.ui.cars

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import com.example.drivenext.R
import com.example.drivenext.domain.model.Car

/** «2500 ₽ в день»: сумма жирным, подпись мельче и серым. */
fun priceWithSuffix(context: android.content.Context, price: Int): CharSequence {
    val value = context.getString(R.string.price_format, price)
    val suffix = context.getString(R.string.price_per_day_suffix)
    return SpannableStringBuilder().apply {
        append(value)
        setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val start = length
        append(suffix)
        setSpan(
            ForegroundColorSpan(ContextCompat.getColor(context, R.color.text_secondary)),
            start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        setSpan(AbsoluteSizeSpan(12, true), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

val Car.fullTitle: String get() = "$brand $model"
