package com.nakshmirg.loom.ui

import android.graphics.Color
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
import com.google.android.material.card.MaterialCardView
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.ThemePresets
import com.nakshmirg.loom.widgets.WidgetUpdater

/**
 * Built-in theme presets manager + JSON preset export/import via SAF.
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
            renderThemes()
        }.onFailure {
            Toast.makeText(requireContext(), "Invalid JSON: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private lateinit var listContainer: LinearLayout

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_themes, container, false)
        listContainer = view.findViewById(R.id.themes_list_container)
        view.findViewById<MaterialButton>(R.id.btn_export_json).setOnClickListener {
            exportLauncher.launch("loom-themes.json")
        }
        view.findViewById<MaterialButton>(R.id.btn_import_json).setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "text/*"))
        }
        renderThemes()
        return view
    }

    private fun renderThemes() {
        val ctx = requireContext()
        val activeId = ConfigStore.getGlobalConfig(ctx).themeId
        val dp = resources.displayMetrics.density
        listContainer.removeAllViews()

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
            row.addView(title)
            row.addView(desc)

            // Accent swatch bar
            val swatch = View(ctx).apply {
                setBackgroundColor(preset.accentColor)
                layoutParams = LinearLayout.LayoutParams((48f * dp).toInt(), (5f * dp).toInt()).apply {
                    topMargin = (10f * dp).toInt()
                }
            }
            row.addView(swatch)
            card.addView(row)

            card.setOnClickListener {
                ConfigStore.applyThemeGlobally(ctx, preset)
                WidgetUpdater.refreshAll(ctx)
                Toast.makeText(ctx, "Applied ${preset.name} to all widgets", Toast.LENGTH_SHORT).show()
                renderThemes()
            }
            listContainer.addView(card)
        }
    }
}
