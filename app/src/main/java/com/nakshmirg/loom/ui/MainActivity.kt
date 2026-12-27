package com.nakshmirg.loom.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigationrail.NavigationRailView
import com.nakshmirg.loom.R
import com.nakshmirg.loom.data.WeatherJobService

/**
 * Responsive shell supporting BottomNavigationView on phones and NavigationRailView on tablets.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        com.nakshmirg.loom.core.AppThemes.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (com.nakshmirg.loom.core.ConfigStore.getWeatherLocation(this) != null) {
            WeatherJobService.schedule(this)
        }

        if (savedInstanceState == null) {
            showFragment(WidgetsFragment())
        }

        findViewById<BottomNavigationView>(R.id.bottom_nav)?.setOnItemSelectedListener { item ->
            handleNavSelection(item.itemId)
        }
        findViewById<NavigationRailView>(R.id.nav_rail)?.setOnItemSelectedListener { item ->
            handleNavSelection(item.itemId)
        }
    }

    private fun handleNavSelection(itemId: Int): Boolean {
        val fragment = when (itemId) {
            R.id.nav_widgets -> WidgetsFragment()
            R.id.nav_themes -> ThemesFragment()
            R.id.nav_wallpapers -> WallpaperFragment()
            R.id.nav_settings -> SettingsFragment()
            else -> return false
        }
        showFragment(fragment)
        return true
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.main_fragment_container, fragment)
            .commit()
    }
}
