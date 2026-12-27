package com.nakshmirg.loom.ui

import android.app.WallpaperManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.nakshmirg.loom.R
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.wallpaper.WallpaperGenerator
import java.util.concurrent.Executors

/**
 * Procedural on-device wallpaper studio supporting Phone Portrait, Tablet Portrait,
 * and Landscape generation + Gallery PNG export.
 */
class WallpaperFragment : Fragment() {

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var previewImg: ImageView
    private var currentStyleId = "mesh_gradient"
    private var currentSeed = 42L
    private var targetW = 1080
    private var targetH = 2400
    private var grain = true
    private var orientLabel = "portrait"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_wallpaper, container, false)
        val ctx = requireContext()

        previewImg = view.findViewById(R.id.wallpaper_preview_image)
        currentStyleId = ConfigStore.getWallpaperStyle(ctx)
        currentSeed = ConfigStore.getWallpaperSeed(ctx)

        val chipGroup = view.findViewById<ChipGroup>(R.id.wallpaper_style_chips)
        WallpaperGenerator.styles.forEach { style ->
            val chip = Chip(ctx).apply {
                text = style.label
                isCheckable = true
                isChecked = style.id == currentStyleId
                setOnClickListener {
                    currentStyleId = style.id
                    ConfigStore.setWallpaperStyle(ctx, style.id)
                    refreshPreview()
                }
            }
            chipGroup.addView(chip)
        }

        val orientGroup = view.findViewById<MaterialButtonToggleGroup>(R.id.wallpaper_orientation_group)
        orientGroup.check(R.id.btn_orient_portrait)
        orientGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            when (checkedId) {
                R.id.btn_orient_portrait -> { targetW = 1080; targetH = 2400; orientLabel = "phone_portrait" }
                R.id.btn_orient_tablet_port -> { targetW = 1600; targetH = 2560; orientLabel = "tablet_portrait" }
                R.id.btn_orient_landscape -> { targetW = 2560; targetH = 1600; orientLabel = "landscape" }
            }
            refreshPreview()
        }

        view.findViewById<MaterialSwitch>(R.id.switch_wallpaper_grain).setOnCheckedChangeListener { _, checked ->
            grain = checked
            refreshPreview()
        }

        view.findViewById<MaterialButton>(R.id.btn_wallpaper_shuffle).setOnClickListener {
            currentSeed = System.currentTimeMillis()
            ConfigStore.setWallpaperSeed(ctx, currentSeed)
            refreshPreview()
        }

        view.findViewById<MaterialButton>(R.id.btn_wallpaper_save).setOnClickListener {
            exportWallpaper()
        }

        view.findViewById<MaterialButton>(R.id.btn_wallpaper_apply_home).setOnClickListener {
            applyWallpaper(WallpaperManager.FLAG_SYSTEM)
        }

        view.findViewById<MaterialButton>(R.id.btn_wallpaper_apply_both).setOnClickListener {
            applyWallpaper(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        }

        refreshPreview()
        return view
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun refreshPreview() {
        val ctx = context ?: return
        val cfg = ConfigStore.getGlobalConfig(ctx)
        val pw = if (targetW > targetH) 720 else 420
        val ph = if (targetW > targetH) 450 else 740
        executor.execute {
            val bmp = WallpaperGenerator.generate(currentStyleId, pw, ph, currentSeed, cfg, grain)
            activity?.runOnUiThread { previewImg.setImageBitmap(bmp) }
        }
    }

    private fun applyWallpaper(flags: Int) {
        val ctx = context ?: return
        val cfg = ConfigStore.getGlobalConfig(ctx)
        Toast.makeText(ctx, "Generating wallpaper…", Toast.LENGTH_SHORT).show()
        executor.execute {
            val bmp = WallpaperGenerator.generate(currentStyleId, targetW, targetH, currentSeed, cfg, grain)
            val result = WallpaperGenerator.applyToDevice(ctx, bmp, flags)
            activity?.runOnUiThread {
                val msg = if (result.isSuccess) "Wallpaper applied!" else "Failed: ${result.exceptionOrNull()?.message}"
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportWallpaper() {
        val ctx = context ?: return
        val cfg = ConfigStore.getGlobalConfig(ctx)
        Toast.makeText(ctx, "Saving PNG…", Toast.LENGTH_SHORT).show()
        executor.execute {
            val bmp = WallpaperGenerator.generate(currentStyleId, targetW, targetH, currentSeed, cfg, grain)
            val result = WallpaperGenerator.saveToGallery(ctx, bmp, "${currentStyleId}_$orientLabel")
            activity?.runOnUiThread {
                val msg = result.fold(
                    onSuccess = { "Saved Pictures/Loom/$it" },
                    onFailure = { "Save failed: ${it.message}" }
                )
                Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
