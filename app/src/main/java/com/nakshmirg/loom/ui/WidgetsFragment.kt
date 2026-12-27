package com.nakshmirg.loom.ui

import android.os.Bundle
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
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.ResponsiveSizer
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.widgets.WidgetCanvasRenderer
import com.nakshmirg.loom.widgets.WidgetUpdater

/**
 * Displays all 12 Loom widgets with live themed Canvas previews.
 * Uses 1 column on phones and 2–3 columns on tablets automatically.
 */
class WidgetsFragment : Fragment() {

    private lateinit var recycler: RecyclerView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_widgets, container, false)
        recycler = view.findViewById(R.id.widgets_recycler)
        val widthDp = resources.configuration.screenWidthDp
        val spanCount = when {
            widthDp >= 900 -> 3
            widthDp >= 600 -> 2
            else -> 1
        }
        recycler.layoutManager = GridLayoutManager(requireContext(), spanCount)
        recycler.adapter = WidgetGalleryAdapter(WidgetType.entries)
        return view
    }

    override fun onResume() {
        super.onResume()
        recycler.adapter?.notifyDataSetChanged()
    }

    private inner class WidgetGalleryAdapter(
        private val items: List<WidgetType>
    ) : RecyclerView.Adapter<WidgetGalleryAdapter.VH>() {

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
            val type = items[position]
            val config = ConfigStore.getDraftConfig(ctx, type)
            val density = ctx.resources.displayMetrics.density
            val size = ResponsiveSizer.computeSafePixels(
                type.defaultWidthDp.toFloat(),
                type.defaultHeightDp.toFloat(),
                density,
                maxLongSidePx = 640
            )
            holder.preview.setImageBitmap(
                WidgetCanvasRenderer.render(
                    context = ctx,
                    type = type,
                    rawConfig = config,
                    widthPx = size.widthPx,
                    heightPx = size.heightPx,
                    dpScale = size.scale,
                    weatherSnapshot = ConfigStore.getCachedWeather(ctx),
                    isPreview = true
                )
            )
            holder.title.text = type.displayName
            holder.desc.text = type.description
            holder.itemView.setOnClickListener {
                startActivity(WidgetEditorActivity.createIntent(ctx, type))
            }
            holder.pinBtn.setOnClickListener {
                val ok = WidgetUpdater.requestPin(ctx, type)
                if (!ok) {
                    Toast.makeText(ctx, "Long-press your home screen to add ${type.displayName}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
