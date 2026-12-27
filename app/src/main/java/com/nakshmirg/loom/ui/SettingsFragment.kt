package com.nakshmirg.loom.ui

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.CalendarRepository
import com.nakshmirg.loom.data.MediaListenerService
import com.nakshmirg.loom.data.WeatherRepository
import com.nakshmirg.loom.widgets.WidgetUpdater
import java.util.concurrent.Executors

/**
 * Optional permissions dashboard, Open-Meteo city search, and global refresh trigger.
 */
class SettingsFragment : Fragment() {

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var cityStatus: TextView
    private lateinit var calBtn: MaterialButton
    private lateinit var mediaBtn: MaterialButton

    private val calPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            WidgetUpdater.refreshType(requireContext(), WidgetType.CALENDAR_AGENDA)
            Toast.makeText(requireContext(), "Calendar Agenda enabled!", Toast.LENGTH_SHORT).show()
        }
        updatePermissionButtons()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)
        calBtn = view.findViewById(R.id.btn_perm_calendar)
        mediaBtn = view.findViewById(R.id.btn_perm_media)
        cityStatus = view.findViewById(R.id.txt_weather_city_status)
        val cityInput = view.findViewById<TextInputEditText>(R.id.input_weather_city)

        calBtn.setOnClickListener {
            calPermLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
        mediaBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        view.findViewById<MaterialButton>(R.id.btn_set_weather_city).setOnClickListener {
            val query = cityInput.text?.toString()?.trim().orEmpty()
            if (query.length < 2) {
                Toast.makeText(requireContext(), "Enter a city name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Toast.makeText(requireContext(), "Looking up $query…", Toast.LENGTH_SHORT).show()
            executor.execute {
                val ctx = context ?: return@execute
                val matches = WeatherRepository.searchCities(query)
                val first = matches.firstOrNull()
                if (first == null) {
                    activity?.runOnUiThread {
                        Toast.makeText(ctx, "City not found", Toast.LENGTH_SHORT).show()
                    }
                    return@execute
                }
                ConfigStore.setWeatherLocation(ctx, first.name, first.lat, first.lon)
                WeatherRepository.refreshIfNeeded(ctx, force = true)
                WidgetUpdater.refreshType(ctx, WidgetType.WEATHER)
                activity?.runOnUiThread {
                    cityStatus.text = "City: ${first.displayLabel}"
                    Toast.makeText(ctx, "Weather updated for ${first.name}!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        view.findViewById<MaterialButton>(R.id.btn_refresh_all).setOnClickListener {
            WidgetUpdater.refreshAll(requireContext())
            Toast.makeText(requireContext(), "Refreshed all Loom widgets", Toast.LENGTH_SHORT).show()
        }

        updateCityStatus()
        updatePermissionButtons()
        return view
    }

    override fun onResume() {
        super.onResume()
        updatePermissionButtons()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun updateCityStatus() {
        val loc = ConfigStore.getWeatherLocation(requireContext())
        cityStatus.text = if (loc != null) "City: ${loc.first}" else "City: Not set (search below)"
    }

    private fun updatePermissionButtons() {
        val ctx = context ?: return
        val hasCal = CalendarRepository.hasPermission(ctx)
        calBtn.text = if (hasCal) "Calendar Access: Granted ✓" else "Grant Calendar Access (Agenda)"
        val hasMedia = MediaListenerService.isPermissionGranted(ctx)
        mediaBtn.text = if (hasMedia) "Notification Access: Granted ✓" else "Grant Notification Access (Media)"
    }
}
