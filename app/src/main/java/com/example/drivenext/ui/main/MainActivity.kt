package com.example.drivenext.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityMainBinding
import com.example.drivenext.ui.main.favorites.FavoritesFragment
import com.example.drivenext.ui.main.home.HomeFragment
import com.example.drivenext.ui.main.search.SearchResultsFragment
import com.example.drivenext.ui.main.settings.SettingsFragment

/**
 * Главный экран с нижним навигационным меню. Вкладки — фрагменты, добавленные один раз и
 * переключаемые через show/hide, поэтому состояние (прокрутка, загруженный список) сохраняется.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .add(R.id.fragmentContainer, HomeFragment(), TAG_HOME)
                .add(R.id.fragmentContainer, FavoritesFragment(), TAG_FAVORITES)
                .add(R.id.fragmentContainer, SettingsFragment(), TAG_SETTINGS)
                .commitNow()
            showTab(TAG_HOME)
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showTab(TAG_HOME)
                R.id.nav_favorites -> showTab(TAG_FAVORITES)
                R.id.nav_settings -> showTab(TAG_SETTINGS)
                else -> return@setOnItemSelectedListener false
            }
            true
        }
        // Повторное нажатие на «Главная» возвращает из результатов поиска к списку.
        binding.bottomNav.setOnItemReselectedListener { closeSearchResults() }
    }

    private fun showTab(tag: String) {
        closeSearchResults()
        val manager = supportFragmentManager
        val transaction = manager.beginTransaction().setReorderingAllowed(true)
        TABS.forEach { name ->
            val fragment: Fragment = manager.findFragmentByTag(name) ?: return@forEach
            if (name == tag) transaction.show(fragment) else transaction.hide(fragment)
        }
        transaction.commit()
    }

    private fun closeSearchResults() {
        supportFragmentManager.popBackStack(SearchResultsFragment.TAG, FragmentManager.POP_BACK_STACK_INCLUSIVE)
    }

    private companion object {
        const val TAG_HOME = "tab_home"
        const val TAG_FAVORITES = "tab_favorites"
        const val TAG_SETTINGS = "tab_settings"
        val TABS = listOf(TAG_HOME, TAG_FAVORITES, TAG_SETTINGS)
    }
}
