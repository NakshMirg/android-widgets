package com.nakshmirg.loom.ui

import android.app.DatePickerDialog
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.FontManager
import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.SearchEngine
import com.nakshmirg.loom.core.WidgetConfig
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.core.WidgetVariants
import com.nakshmirg.loom.widgets.WidgetCanvasRenderer
import com.nakshmirg.loom.widgets.WidgetUpdater
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Full-featured live Widget Studio Editor with Phone/Tablet portrait & landscape preview,
 * style variant chips, Date Picker (Countdown), App Picker (Quick Dock), and Photo Picker (Photo Frame).
 */
class WidgetEditorActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var widgetType: WidgetType
    private lateinit var config: WidgetConfig
    private lateinit var previewImg: ImageView

    private var previewWidthDp = 250f
    private var previewHeightDp = 120f

    private val photoPickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        config = config.copy(photoUriString = uri.toString())
        renderPreview()
        Toast.makeText(this, "Photo selected!", Toast.LENGTH_SHORT).show()
    }

    private val bgSwatches = listOf(
        0xFF141820.toInt(), 0xFF000000.toInt(), 0xFF13172B.toInt(),
        0xFF131F19.toInt(), 0xFF2B1C17.toInt(), 0xFFF6F1E7.toInt(), 0xFFFFFFFF.toInt()
    )
    private val accentSwatches = listOf(
        0xFF7CC4FA.toInt(), 0xFFF5B971.toInt(), 0xFF8CF2B5.toInt(),
        0xFFFF3B30.toInt(), 0xFFC59BFF.toInt(), 0xFFFF9671.toInt(), 0xFF3E7B78.toInt()
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        com.nakshmirg.loom.core.AppThemes.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_editor)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val typeId = intent?.getStringExtra(EXTRA_WIDGET_TYPE)
        widgetType = if (typeId != null) WidgetType.fromId(typeId)
        else ConfigStore.getAllTrackedWidgets(this).firstOrNull { it.first == appWidgetId }?.second ?: WidgetType.DIGITAL_CLOCK

        config = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) ConfigStore.getWidgetConfig(this, appWidgetId)
        else ConfigStore.getDraftConfig(this, widgetType)

        previewWidthDp = widgetType.defaultWidthDp.toFloat()
        previewHeightDp = widgetType.defaultHeightDp.toFloat()
        findViewById<TextView>(R.id.editor_title).text = widgetType.displayName
        previewImg = findViewById(R.id.editor_preview_image)

        setupDevicePreviewToggle()
        setupStyleControls()
        setupWidgetSpecificOptions()

        findViewById<MaterialButton>(R.id.btn_editor_save).setOnClickListener {
            saveAndApply()
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            }
            Toast.makeText(this, "Saved ${widgetType.displayName}", Toast.LENGTH_SHORT).show()
            finish()
        }

        findViewById<MaterialButton>(R.id.btn_editor_pin).setOnClickListener {
            saveAndApply()
            if (!WidgetUpdater.requestPin(this, widgetType)) {
                Toast.makeText(this, "Long-press your home screen to place ${widgetType.displayName}", Toast.LENGTH_LONG).show()
            }
        }
        renderPreview()
    }

    private fun setupDevicePreviewToggle() {
        val group = findViewById<MaterialButtonToggleGroup>(R.id.editor_device_toggle)
        group.check(R.id.btn_prev_phone)
        group.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            when (checkedId) {
                R.id.btn_prev_phone -> { previewWidthDp = widgetType.defaultWidthDp.toFloat(); previewHeightDp = widgetType.defaultHeightDp.toFloat() }
                R.id.btn_prev_tablet_port -> { previewWidthDp = widgetType.defaultWidthDp * 1.18f; previewHeightDp = widgetType.defaultHeightDp * 1.25f }
                R.id.btn_prev_tablet_land -> { previewWidthDp = widgetType.defaultWidthDp * 1.55f; previewHeightDp = widgetType.defaultHeightDp * 0.92f }
            }
            renderPreview()
        }
    }

    private fun setupStyleControls() {
        findViewById<Slider>(R.id.slider_alpha).apply { value = config.bgAlpha.toFloat(); addOnChangeListener { _, v, _ -> config = config.copy(bgAlpha = v.toInt()); renderPreview() } }
        findViewById<Slider>(R.id.slider_radius).apply { value = config.cornerRadiusDp.coerceIn(0f, 48f); addOnChangeListener { _, v, _ -> config = config.copy(cornerRadiusDp = v); renderPreview() } }
        findViewById<Slider>(R.id.slider_border).apply { value = config.borderWidthDp.coerceIn(0f, 4f); addOnChangeListener { _, v, _ -> config = config.copy(borderWidthDp = v); renderPreview() } }
        findViewById<Slider>(R.id.slider_text_scale).apply { value = config.textScale.coerceIn(0.7f, 1.4f); addOnChangeListener { _, v, _ -> config = config.copy(textScale = v); renderPreview() } }

        val bgRow = findViewById<LinearLayout>(R.id.row_bg_colors)
        bgSwatches.forEach { color ->
            bgRow.addView(buildSwatch(color) {
                val light = Color.luminance(color) > 0.55f
                config = config.copy(bgColor = color, textColor = if (light) 0xFF1A1D24.toInt() else 0xFFF5F7FA.toInt(), secondaryTextColor = if (light) 0xFF5D6572.toInt() else 0xFFB0BAC9.toInt())
                renderPreview()
            })
        }
        val accentRow = findViewById<LinearLayout>(R.id.row_accent_colors)
        accentSwatches.forEach { color -> accentRow.addView(buildSwatch(color) { config = config.copy(accentColor = color); renderPreview() }) }

        val fontGroup = findViewById<ChipGroup>(R.id.chip_group_fonts)
        FontManager.options.forEach { opt ->
            fontGroup.addView(Chip(this).apply {
                text = opt.label; isCheckable = true; isChecked = opt.id == config.fontId
                setOnClickListener { config = config.copy(fontId = opt.id); renderPreview() }
            })
        }

        findViewById<MaterialSwitch>(R.id.switch_frosted).apply { isChecked = config.frostedSheen; setOnCheckedChangeListener { _, c -> config = config.copy(frostedSheen = c); renderPreview() } }
        findViewById<MaterialSwitch>(R.id.switch_grain).apply { isChecked = config.grainEnabled; setOnCheckedChangeListener { _, c -> config = config.copy(grainEnabled = c); renderPreview() } }
        findViewById<MaterialSwitch>(R.id.switch_dynamic_colors).apply { isChecked = config.useDynamicColors; setOnCheckedChangeListener { _, c -> config = config.copy(useDynamicColors = c); renderPreview() } }
    }

    private fun setupWidgetSpecificOptions() {
        val box = findViewById<LinearLayout>(R.id.widget_specific_options)
        box.removeAllViews()

        // Show quick style variant switcher if this widget has multiple curated variants
        val variants = WidgetVariants.variantsFor(widgetType)
        if (variants.size > 1) {
            box.addView(makeLabel("Style Variant"))
            val vChips = ChipGroup(this).apply { isSingleSelection = true }
            variants.forEach { v ->
                vChips.addView(Chip(this).apply {
                    text = v.title.substringAfter("· ").trim()
                    isCheckable = true
                    setOnClickListener { config = v.transform(config); renderPreview() }
                })
            }
            box.addView(vChips)
        }

        when (widgetType) {
            WidgetType.DIGITAL_CLOCK -> {
                box.addView(makeSwitch("24-hour format", config.use24Hour) { config = config.copy(use24Hour = it); renderPreview() })
                box.addView(makeSwitch("Show date below time", config.showDate) { config = config.copy(showDate = it); renderPreview() })
                box.addView(makeSwitch("Show seconds", config.showSeconds) { config = config.copy(showSeconds = it); renderPreview() })
            }
            WidgetType.ANALOG_CLOCK -> {
                box.addView(makeSwitch("Show accent second hand", config.showSeconds) { config = config.copy(showSeconds = it); renderPreview() })
            }
            WidgetType.WORLD_CLOCK -> {
                box.addView(makeSwitch("24-hour format", config.use24Hour) { config = config.copy(use24Hour = it); renderPreview() })
            }
            WidgetType.CALENDAR_MONTH -> {
                box.addView(makeSwitch("Start week on Monday", config.weekStartsMonday) { config = config.copy(weekStartsMonday = it); renderPreview() })
            }
            WidgetType.SEARCH_BAR -> {
                box.addView(makeLabel("Search Engine"))
                val chips = ChipGroup(this).apply { isSingleSelection = true }
                SearchEngine.entries.forEach { eng ->
                    chips.addView(Chip(this).apply {
                        text = eng.label; isCheckable = true; isChecked = config.searchEngine == eng.id
                        setOnClickListener { config = config.copy(searchEngine = eng.id); renderPreview() }
                    })
                }
                box.addView(chips)
                box.addView(makeSwitch("Show Voice Search button", config.searchShowVoice) { config = config.copy(searchShowVoice = it); renderPreview() })
                box.addView(makeSwitch("Show Google Lens button", config.searchShowLens) { config = config.copy(searchShowLens = it); renderPreview() })
                box.addView(makeSwitch("Show Google AI Mode button", config.searchShowAiMode) { config = config.copy(searchShowAiMode = it); renderPreview() })
                box.addView(makeSwitch("Show Gemini button", config.searchShowGemini) { config = config.copy(searchShowGemini = it); renderPreview() })
            }
            WidgetType.BATTERY -> {
                box.addView(makeSwitch("Show RAM usage", config.showRamInBattery) { config = config.copy(showRamInBattery = it); renderPreview() })
            }
            WidgetType.QUICK_DOCK -> {
                box.addView(MaterialButton(this).apply {
                    text = "Pick Dock Apps (${config.dockPackages.size} selected)"
                    setOnClickListener { showAppPickerDialog(this) }
                })
            }
            WidgetType.QUICK_CONTACT -> {
                val nameIn = makeInput("Contact label", config.contactLabel)
                val numIn = makeInput("Phone number", config.contactNumber)
                nameIn.setOnFocusChangeListener { _, f -> if (!f) { config = config.copy(contactLabel = nameIn.text?.toString().orEmpty()); renderPreview() } }
                numIn.setOnFocusChangeListener { _, f -> if (!f) { config = config.copy(contactNumber = numIn.text?.toString().orEmpty()); renderPreview() } }
                box.addView(nameIn); box.addView(numIn)
            }
            WidgetType.NOTE_QUOTE -> {
                box.addView(makeSwitch("Use custom note (off = daily quote)", config.noteMode == "note") { config = config.copy(noteMode = if (it) "note" else "quote"); renderPreview() })
                val input = makeInput("Enter your pinned note", config.noteText)
                input.setOnFocusChangeListener { _, f -> if (!f) { config = config.copy(noteText = input.text?.toString().orEmpty()); renderPreview() } }
                box.addView(input)
            }
            WidgetType.HABIT -> {
                val input = makeInput("Habit title", config.habitTitle)
                input.setOnFocusChangeListener { _, f -> if (!f) { config = config.copy(habitTitle = input.text?.toString().orEmpty()); renderPreview() } }
                box.addView(input)
            }
            WidgetType.COUNTDOWN -> {
                val titleIn = makeInput("Event title", config.countdownTitle)
                titleIn.setOnFocusChangeListener { _, f -> if (!f) { config = config.copy(countdownTitle = titleIn.text?.toString().orEmpty()); renderPreview() } }
                box.addView(titleIn)
                val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                box.addView(MaterialButton(this).apply {
                    text = if (config.countdownEpochMillis > 0L) "Target Date: ${fmt.format(Date(config.countdownEpochMillis))}" else "Pick Target Date"
                    setOnClickListener {
                        val cal = Calendar.getInstance().apply { if (config.countdownEpochMillis > 0L) timeInMillis = config.countdownEpochMillis }
                        DatePickerDialog(this@WidgetEditorActivity, { _, y, m, d ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }.timeInMillis
                            config = config.copy(countdownEpochMillis = picked)
                            text = "Target Date: ${fmt.format(Date(picked))}"
                            renderPreview()
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }
                })
            }
            WidgetType.CHECKLIST -> {
                val input = makeInput("Tasks (comma separated)", config.checklistItems.joinToString(", "))
                input.setOnFocusChangeListener { _, f ->
                    if (!f) {
                        val list = input.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(4)
                        if (list.isNotEmpty()) config = config.copy(checklistItems = list)
                        renderPreview()
                    }
                }
                box.addView(input)
            }
            WidgetType.HYDRATION -> {
                box.addView(makeLabel("Daily glass goal (${config.hydrationGoal})"))
                box.addView(Slider(this).apply {
                    valueFrom = 4f; valueTo = 16f; stepSize = 1f; value = config.hydrationGoal.toFloat().coerceIn(4f, 16f)
                    addOnChangeListener { _, v, _ -> config = config.copy(hydrationGoal = v.toInt()); renderPreview() }
                })
            }
            WidgetType.PHOTO_FRAME -> {
                box.addView(MaterialButton(this).apply {
                    text = "Pick Photo from Gallery"
                    setOnClickListener { photoPickerLauncher.launch(arrayOf("image/*")) }
                })
                val cap = makeInput("Polaroid caption", config.photoCaption)
                cap.setOnFocusChangeListener { _, f -> if (!f) { config = config.copy(photoCaption = cap.text?.toString().orEmpty()); renderPreview() } }
                box.addView(cap)
            }
            WidgetType.WEATHER -> {
                box.addView(makeSwitch("Use Celsius (°C)", config.weatherUseCelsius) { config = config.copy(weatherUseCelsius = it); renderPreview() })
                box.addView(makeSwitch("Show Sunrise / Sunset Arc", config.weatherShowSunArc) { config = config.copy(weatherShowSunArc = it); renderPreview() })
            }
            else -> Unit
        }
    }

    private fun showAppPickerDialog(button: MaterialButton) {
        val pm = packageManager
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launchIntent, 0)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
        val labels = apps.map { it.first }.toTypedArray()
        val selected = config.dockPackages.toMutableSet()
        val checked = apps.map { selected.contains(it.second) }.toBooleanArray()

        AlertDialog.Builder(this)
            .setTitle("Choose up to 6 Dock Apps")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val pkg = apps[which].second
                if (isChecked) {
                    if (selected.size < 6) selected.add(pkg)
                } else {
                    selected.remove(pkg)
                }
            }
            .setPositiveButton("Done") { _, _ ->
                config = config.copy(dockPackages = selected.toList())
                button.text = "Pick Dock Apps (${config.dockPackages.size} selected)"
                renderPreview()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun themeTextPrimary(): Int {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(R.attr.loomTextPrimary, tv, true)
        return tv.data
    }

    private fun makeLabel(text: String): TextView = TextView(this).apply {
        this.text = text; setTextColor(themeTextPrimary()); textSize = 13f
        setPadding(0, 12, 0, 4)
    }

    private fun makeInput(hint: String, value: String): TextInputEditText = TextInputEditText(this).apply {
        this.hint = hint; setText(value); setTextColor(themeTextPrimary())
    }

    private fun makeSwitch(label: String, checked: Boolean, onToggle: (Boolean) -> Unit): MaterialSwitch =
        MaterialSwitch(this).apply {
            text = label; isChecked = checked; setTextColor(themeTextPrimary())
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }

    private fun buildSwatch(color: Int, onClick: () -> Unit): View {
        val dp = resources.displayMetrics.density; val size = (34f * dp).toInt()
        return View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color); setStroke((1.5f * dp).toInt(), 0x55FFFFFF) }
            layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = (10f * dp).toInt() }
            setOnClickListener { onClick() }
        }
    }

    private fun renderPreview() {
        val density = resources.displayMetrics.density
        val size = ResponsiveSizer.computeSafePixels(previewWidthDp, previewHeightDp, density, maxLongSidePx = 760)
        previewImg.setImageBitmap(
            WidgetCanvasRenderer.render(
                context = this, type = widgetType, rawConfig = config,
                widthPx = size.widthPx, heightPx = size.heightPx, dpScale = size.scale,
                weatherSnapshot = ConfigStore.getCachedWeather(this), isPreview = true
            )
        )
    }

    private fun saveAndApply() {
        ConfigStore.setDraftConfig(this, widgetType, config)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) ConfigStore.setWidgetConfig(this, appWidgetId, widgetType, config)
        WidgetUpdater.refreshType(this, widgetType)
    }

    companion object {
        const val EXTRA_WIDGET_TYPE = "extra_widget_type"
        fun createIntent(context: Context, type: WidgetType, appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID): Intent =
            Intent(context, WidgetEditorActivity::class.java).apply {
                putExtra(EXTRA_WIDGET_TYPE, type.id)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
    }
}
