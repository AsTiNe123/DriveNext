package com.example.drivenext.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.drivenext.databinding.ActivityAuthChoiceBinding
import com.example.drivenext.ui.auth.login.LoginActivity
import com.example.drivenext.ui.auth.register.RegistrationActivity

/** Экран выбора действия: войти или зарегистрироваться. */
class AuthChoiceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthChoiceBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthChoiceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSignIn.setOnClickListener { startActivity(Intent(this, LoginActivity::class.java)) }
        binding.btnSignUp.setOnClickListener { startActivity(Intent(this, RegistrationActivity::class.java)) }
    }
}
