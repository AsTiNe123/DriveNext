package com.example.drivenext.ui.common

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.drivenext.databinding.ActivityPlaceholderBinding

/**
 * Экран-заглушка для разделов, которые реализуются в следующих лабораторных работах
 * («Мои бронирования», «Оформление аренды», «Детали», добавление автомобиля).
 */
class PlaceholderActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityPlaceholderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTitle.text = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        binding.tvSubtitle.text = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.tvSubtitle.visibility = if (binding.tvSubtitle.text.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
        binding.btnBack.setOnClickListener { finish() }
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"

        fun intent(context: Context, title: String, subtitle: String? = null): Intent =
            Intent(context, PlaceholderActivity::class.java)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_SUBTITLE, subtitle)
    }
}
