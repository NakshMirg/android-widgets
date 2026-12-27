package com.nakshmirg.loom.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.AppThemes
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.widgets.WidgetUpdater

/**
 * Dual-section Themes manager separating Widget Themes (16 presets + JSON export/import)
 * from App Themes (10 dark & light themes for the Loom app UI itself).
 */
class ThemesFragment : Fragment() {

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val json = ConfigStore.exportToJson(requireContext())
            requireContext().contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            Toast.makeText(requireContext(), "Loom themes exported!", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(requireContext(), "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            val raw = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not read file")
            ConfigStore.importFromJson(requireContext(), raw).getOrThrow()
            WidgetUpdater.refreshAll(requireContext())
            Toast.makeText(requireContext(), "Themes imported & applied!", Toast.LENGTH_SHORT).show()
            renderWidgetThemes()
        }.onFailure {
            Toast.makeText(requireContext(), "Invalid JSON: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private lateinit var widgetSection: LinearLayout
    private lateinit var appSection: LinearLayout
    private lateinit var widgetListContainer: LinearLayout
    private lateinit var appListContainer: LinearLayout

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_themes, container, false)
        widgetSection = view.findViewById(R.id.section_widget_themes)
        appSection = view.findViewById(R.id.section_app_themes)
        widgetListContainer = view.findViewById(R.id.themes_list_container)
        appListContainer = view.findViewById(R.id.app_themes_list_container)

        val tabGroup = view.findViewById<MaterialButtonToggleGroup>(R.id.themes_tab_group)
        tabGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val showApp = checkedId == R.id.btn_tab_app_themes
            widgetSection.visibility = if (showApp) View.GONE else View.VISIBLE
            appSection.visibility = if (showApp) View.VISIBLE else View.GONE
        }

        view.findViewById<MaterialButton>(R.id.btn_export_json).setOnClickListener {
            exportLauncher.launch("loom-themes.json")
        }
        view.findViewById<MaterialButton>(R.id.btn_import_json).setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "text/*"))
        }

        renderWidgetThemes()
        renderAppThemes()
        return view
    }

    private fun renderWidgetThemes() {
        val ctx = requireContext()
        val activeId = ConfigStore.getGlobalConfig(ctx).themeId
        val dp = resources.displayMetrics.density
        widgetListContainer.removeAllViews()

        ThemePresets.all.forEach { preset ->
            val card = MaterialCardView(ctx).apply {
                radius = 18f * dp
                strokeWidth = (if (preset.id == activeId) 2f else 1f).times(dp).toInt()
                strokeColor = if (preset.id == activeId) preset.accentColor else 0xFF2D3748.toInt()
                setCardBackgroundColor(Color.rgb(Color.red(preset.bgColor), Color.green(preset.bgColor), Color.blue(preset.bgColor)))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (12f * dp).toInt() }
            }

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((16f * dp).toInt(), (14f * dp).toInt(), (16f * dp).toInt(), (14f * dp).toInt())
            }
            val title = TextView(ctx).apply {
                text = if (preset.id == activeId) "${preset.name}  • Active" else preset.name
                textSize = 17f
                setTextColor(preset.textColor)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val desc = TextView(ctx).apply {
                text = preset.description
                textSize = 12.5f
                setTextColor(preset.secondaryTextColor)
            }
            val swatch = View(ctx).apply {
                setBackgroundColor(preset.accentColor)
                layoutParams = LinearLayout.LayoutParams((48f * dp).toInt(), (5f * dp).toInt()).apply {
                    topMargin = (10f * dp).toInt()
                }
            }
            row.addView(title)
            row.addView(desc)
            row.addView(swatch)
            card.addView(row)

            card.setOnClickListener {
                ConfigStore.applyThemeGlobally(ctx, preset)
                WidgetUpdater.refreshAll(ctx)
                Toast.makeText(ctx, "Applied ${preset.name} to all widgets", Toast.LENGTH_SHORT).show()
                renderWidgetThemes()
            }
            widgetListContainer.addView(card)
        }
    }

    private fun renderAppThemes() {
        val ctx = requireContext()
        val activeId = ConfigStore.getAppThemeId(ctx)
        val dp = resources.displayMetrics.density
        appListContainer.removeAllViews()

        AppThemes.all.forEach { preset ->
            val isActive = preset.id == activeId
            val card = MaterialCardView(ctx).apply {
                radius = 18f * dp
                strokeWidth = (if (isActive) 2.2f else 1f).times(dp).toInt()
                strokeColor = if (isActive) preset.accentColor else (if (preset.isLight) 0xFFCFD8E3.toInt() else 0xFF2D3748.toInt())
                setCardBackgroundColor(preset.surfaceColor)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (12f * dp).toInt() }
            }

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((16f * dp).toInt(), (14f * dp).toInt(), (16f * dp).toInt(), (14f * dp).toInt())
            }
            val modeTag = if (preset.isLight) "Light" else "Dark"
            val title = TextView(ctx).apply {
                text = if (isActive) "${preset.name} ($modeTag)  • Active" else "${preset.name} ($modeTag)"
                textSize = 17f
                setTextColor(preset.textColor)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val desc = TextView(ctx).apply {
                text = preset.description
                textSize = 12.5f
                setTextColor(preset.secondaryTextColor)
            }

            // Palette preview strip (bg, surface, accent)
            val swatches = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (10f * dp).toInt() }
            }
            listOf(preset.bgColor, preset.surfaceColor, preset.accentColor).forEach { col ->
                swatches.addView(View(ctx).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(col)
                        setStroke((1f * dp).toInt(), 0x44888888)
                    }
                    val sz = (20f * dp).toInt()
                    layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = (8f * dp).toInt() }
                })
            }

            row.addView(title)
            row.addView(desc)
            row.addView(swatches)
            card.addView(row)

            card.setOnClickListener {
                if (preset.id == ConfigStore.getAppThemeId(ctx)) return@setOnClickListener
                ConfigStore.setAppThemeId(ctx, preset.id)
                Toast.makeText(ctx, "App theme: ${preset.name}", Toast.LENGTH_SHORT).show()
                activity?.recreate()
            }
            appListContainer.addView(card)
        }
    }
}
