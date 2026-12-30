package com.example.drivenext.ui.auth.register

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.drivenext.databinding.ActivityRegistrationSuccessBinding
import com.example.drivenext.ui.main.MainActivity

class RegistrationSuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrationSuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrationSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Переход на главный экран с очисткой стека навигации.
        binding.btnNext.setOnClickListener { openMainScreen() }
    }

    @Deprecated("Назад ведёт на главный экран, а не на завершённую регистрацию")
    override fun onBackPressed() = openMainScreen()

    private fun openMainScreen() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
