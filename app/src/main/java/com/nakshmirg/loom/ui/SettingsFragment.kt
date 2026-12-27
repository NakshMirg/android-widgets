package com.nakshmirg.loom.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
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
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.data.CalendarRepository
import com.nakshmirg.loom.data.MediaListenerService
import com.nakshmirg.loom.data.WeatherRepository
import com.nakshmirg.loom.widgets.WidgetUpdater
import java.net.URLEncoder
import java.util.concurrent.Executors

/**
 * Settings dashboard with Reviews & Feature Requests card at top, optional permissions,
 * Open-Meteo city search, and global refresh trigger.
 */
class SettingsFragment : Fragment() {

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var cityStatus: TextView
    private lateinit var calBtn: MaterialButton
    private lateinit var mediaBtn: MaterialButton
    private lateinit var feedbackHistory: TextView

    private var selectedStars = 5
    private var selectedSentiment = "Love it"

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
        setupFeedbackCard(view)

        calBtn = view.findViewById(R.id.btn_perm_calendar)
        mediaBtn = view.findViewById(R.id.btn_perm_media)
        cityStatus = view.findViewById(R.id.txt_weather_city_status)
        val cityInput = view.findViewById<TextInputEditText>(R.id.input_weather_city)

        calBtn.setOnClickListener { calPermLauncher.launch(Manifest.permission.READ_CALENDAR) }
        mediaBtn.setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }

        view.findViewById<MaterialButton>(R.id.btn_set_weather_city).setOnClickListener {
            val query = cityInput.text?.toString()?.trim().orEmpty()
            if (query.length < 2) {
                Toast.makeText(requireContext(), "Enter a city name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Toast.makeText(requireContext(), "Looking up $query…", Toast.LENGTH_SHORT).show()
            executor.execute {
                val ctx = context ?: return@execute
                val first = WeatherRepository.searchCities(query).firstOrNull()
                if (first == null) {
                    activity?.runOnUiThread { Toast.makeText(ctx, "City not found", Toast.LENGTH_SHORT).show() }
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

    private fun setupFeedbackCard(view: View) {
        val ctx = requireContext()
        val starGroup = view.findViewById<ChipGroup>(R.id.feedback_rating_chips)
        (1..5).forEach { stars ->
            starGroup.addView(Chip(ctx).apply {
                text = "$stars★"
                isCheckable = true
                isChecked = stars == selectedStars
                setOnClickListener { selectedStars = stars }
            })
        }

        val sentGroup = view.findViewById<ChipGroup>(R.id.feedback_sentiment_chips)
        listOf("Love it", "Good", "Needs work").forEach { label ->
            sentGroup.addView(Chip(ctx).apply {
                text = label
                isCheckable = true
                isChecked = label == selectedSentiment
                setOnClickListener { selectedSentiment = label }
            })
        }

        val featureInput = view.findViewById<TextInputEditText>(R.id.input_feedback_feature)
        val commentsInput = view.findViewById<TextInputEditText>(R.id.input_feedback_comments)
        feedbackHistory = view.findViewById(R.id.txt_feedback_history)

        view.findViewById<MaterialButton>(R.id.btn_feedback_github).setOnClickListener {
            val feature = featureInput.text?.toString()?.trim().orEmpty()
            val comments = commentsInput.text?.toString()?.trim().orEmpty()
            val title = URLEncoder.encode("[Feedback] $selectedStars★ · ${feature.ifBlank { selectedSentiment }}", "UTF-8")
            val body = URLEncoder.encode(
                "### Loom Feedback (v1.1.0)\n" +
                    "- **Rating:** $selectedStars / 5\n" +
                    "- **Feel:** $selectedSentiment\n" +
                    "- **Widget / Feature Idea:** ${feature.ifBlank { "(none)" }}\n\n" +
                    "### Thoughts\n${comments.ifBlank { "(none)" }}",
                "UTF-8"
            )
            ConfigStore.saveFeedbackNote(ctx, "$selectedStars★ ($selectedSentiment): ${feature.ifBlank { comments }.ifBlank { "Rated Loom" }}")
            renderFeedbackHistory()
            val url = "https://github.com/NakshMirg/android-widgets/issues/new?title=$title&body=$body"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        view.findViewById<MaterialButton>(R.id.btn_feedback_share).setOnClickListener {
            val feature = featureInput.text?.toString()?.trim().orEmpty()
            val comments = commentsInput.text?.toString()?.trim().orEmpty()
            val text = "Loom v1.1.0 Feedback\nRating: $selectedStars/5 ($selectedSentiment)\n" +
                "Requested Widget/Feature: ${feature.ifBlank { "None" }}\nComments: ${comments.ifBlank { "None" }}"
            ConfigStore.saveFeedbackNote(ctx, "$selectedStars★ ($selectedSentiment): ${feature.ifBlank { comments }.ifBlank { "Shared feedback" }}")
            renderFeedbackHistory()
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Loom Feedback ($selectedStars★)")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(share, "Send Loom Feedback"))
        }

        renderFeedbackHistory()
    }

    private fun renderFeedbackHistory() {
        val ctx = context ?: return
        val history = ConfigStore.getFeedbackHistory(ctx)
        if (history.isEmpty()) {
            feedbackHistory.visibility = View.GONE
        } else {
            feedbackHistory.visibility = View.VISIBLE
            feedbackHistory.text = "Recent local feedback:\n• " + history.take(3).joinToString("\n• ")
        }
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
        calBtn.text = if (CalendarRepository.hasPermission(ctx)) "Calendar Access: Granted ✓" else "Grant Calendar Access (Agenda)"
        mediaBtn.text = if (MediaListenerService.isPermissionGranted(ctx)) "Notification Access: Granted ✓" else "Grant Notification Access (Media)"
    }
}
