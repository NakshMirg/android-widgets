package com.nakshmirg.loom.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.WidgetCategory
import com.nakshmirg.loom.core.WidgetVariant
import com.nakshmirg.loom.core.WidgetVariants
import com.nakshmirg.loom.widgets.WidgetCanvasRenderer
import com.nakshmirg.loom.widgets.WidgetUpdater

/**
 * Searchable, category-filtered gallery displaying all 38 curated widget style variants
 * across 22 Loom widget types. Adapts columns cleanly across phone & tablet screens.
 */
class WidgetsFragment : Fragment() {

    private lateinit var recycler: RecyclerView
    private lateinit var adapter: WidgetGalleryAdapter
    private var selectedCategory: WidgetCategory? = null
    private var searchQuery: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_widgets, container, false)
        val ctx = requireContext()

        recycler = view.findViewById(R.id.widgets_recycler)
        val widthDp = resources.configuration.screenWidthDp
        val spanCount = when {
            widthDp >= 900 -> 3
            widthDp >= 600 -> 2
            else -> 1
        }
        recycler.layoutManager = GridLayoutManager(ctx, spanCount)
        adapter = WidgetGalleryAdapter(WidgetVariants.gallery)
        recycler.adapter = adapter

        val chipGroup = view.findViewById<ChipGroup>(R.id.gallery_category_chips)
        chipGroup.addView(Chip(ctx).apply {
            text = "All"
            isCheckable = true
            isChecked = true
            setOnClickListener { selectedCategory = null; applyFilter() }
        })
        WidgetCategory.entries.forEach { cat ->
            chipGroup.addView(Chip(ctx).apply {
                text = cat.label
                isCheckable = true
                setOnClickListener { selectedCategory = cat; applyFilter() }
            })
        }

        view.findViewById<TextInputEditText>(R.id.gallery_search_input).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        return view
    }

    override fun onResume() {
        super.onResume()
        adapter.notifyDataSetChanged()
    }

    private fun applyFilter() {
        val q = searchQuery.lowercase()
        val filtered = WidgetVariants.gallery.filter { v ->
            val catOk = selectedCategory == null || v.type.category == selectedCategory
            val qOk = q.isEmpty() || v.title.lowercase().contains(q) || v.subtitle.lowercase().contains(q) || v.type.displayName.lowercase().contains(q)
            catOk && qOk
        }
        adapter.submit(filtered)
    }

    private inner class WidgetGalleryAdapter(
        private var items: List<WidgetVariant>
    ) : RecyclerView.Adapter<WidgetGalleryAdapter.VH>() {

        fun submit(newItems: List<WidgetVariant>) {
            items = newItems
            notifyDataSetChanged()
        }

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val preview: ImageView = v.findViewById(R.id.card_widget_preview)
            val title: TextView = v.findViewById(R.id.card_widget_title)
            val desc: TextView = v.findViewById(R.id.card_widget_desc)
            val pinBtn: MaterialButton = v.findViewById(R.id.card_widget_pin_btn)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_widget_card, parent, false))

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val ctx = holder.itemView.context
            val variant = items[position]
            val baseConfig = ConfigStore.getGlobalConfig(ctx)
            val previewCfg = variant.transform(baseConfig)
            val density = ctx.resources.displayMetrics.density
            val size = ResponsiveSizer.computeSafePixels(
                variant.type.defaultWidthDp.toFloat(),
                variant.type.defaultHeightDp.toFloat(),
                density,
                maxLongSidePx = 620
            )
            holder.preview.setImageBitmap(
                WidgetCanvasRenderer.render(
                    context = ctx,
                    type = variant.type,
                    rawConfig = previewCfg,
                    widthPx = size.widthPx,
                    heightPx = size.heightPx,
                    dpScale = size.scale,
                    weatherSnapshot = ConfigStore.getCachedWeather(ctx),
                    isPreview = true
                )
            )
            holder.title.text = variant.title
            holder.desc.text = variant.subtitle
            holder.itemView.setOnClickListener {
                ConfigStore.setDraftConfig(ctx, variant.type, previewCfg)
                startActivity(WidgetEditorActivity.createIntent(ctx, variant.type))
            }
            holder.pinBtn.setOnClickListener {
                ConfigStore.setDraftConfig(ctx, variant.type, previewCfg)
                val ok = WidgetUpdater.requestPin(ctx, variant.type)
                if (!ok) {
                    Toast.makeText(ctx, "Long-press your home screen to add ${variant.type.displayName}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
