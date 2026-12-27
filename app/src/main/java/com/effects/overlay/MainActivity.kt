package com.effects.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var mainSwitch: Switch
    private var selectedEffect = "SNOW"
    private var selectedIntensity = 1 // 0 - Легкий, 1 - Звичайний, 2 - Сильний
    private var enableDrifts = true
    private var enableGarland = true

    private val effectButtons = mutableMapOf<String, LinearLayout>()
    private val intensityButtons = mutableListOf<TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("EffectsPrefs", Context.MODE_PRIVATE)
        selectedEffect = prefs.getString("effect", "SNOW") ?: "SNOW"
        selectedIntensity = prefs.getInt("intensity", 1)
        enableDrifts = prefs.getBoolean("drifts", true)
        enableGarland = prefs.getBoolean("garland", true)
        val isRunning = prefs.getBoolean("running", false)

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1B2A"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(45, 70, 45, 70)
        }

        // Верхня панель із перемикачем
        val headerCard = createRoundedBox("#1B263B", 45f).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(45, 40, 45, 40)
        }

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val titleText = TextView(this).apply {
            text = "❄️ Ефекти"
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val subTitleText = TextView(this).apply {
            text = "Обери настрій екрана"
            textSize = 14f
            setTextColor(Color.parseColor("#A0B2C6"))
        }

        titleBox.addView(titleText)
        titleBox.addView(subTitleText)

        mainSwitch = Switch(this).apply {
            isChecked = isRunning
            setOnCheckedChangeListener { _, checked ->
                if (checked) {
                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                        isChecked = false
                        Toast.makeText(this@MainActivity, "Дозвольте відображення поверх інших вікон!", Toast.LENGTH_LONG).show()
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                        startActivity(intent)
                    } else {
                        saveAndUpdateService(true)
                    }
                } else {
                    saveAndUpdateService(false)
                }
            }
        }

        headerCard.addView(titleBox)
        headerCard.addView(mainSwitch)
        container.addView(headerCard)

        // Сітка ефектів
        val effectsData = listOf(
            Triple("SNOW", "❄️ Сніг", "#3A86FF"),
            Triple("RAIN", "🌧️ Дощ", "#2B5876"),
            Triple("SAKURA", "🌸 Сакура", "#C86D98"),
            Triple("STARS", "✨ Зірки", "#4B3F72"),
            Triple("FIRE", "🔥 Вогонь", "#D95D39")
        )

        val grid = GridLayout(this).apply {
            columnCount = 3
            setPadding(0, 35, 0, 20)
        }

        for ((id, label, colorHex) in effectsData) {
            val btn = createRoundedBox(colorHex, 35f).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(20, 45, 20, 45)
                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = LinearLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(12, 12, 12, 12)
                }
                layoutParams = params

                val tv = TextView(this@MainActivity).apply {
                    text = label
                    textSize = 15f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
                addView(tv)

                setOnClickListener {
                    selectedEffect = id
                    updateSelectionUI()
                    if (mainSwitch.isChecked) saveAndUpdateService(true)
                }
            }
            effectButtons[id] = btn
            grid.addView(btn)
        }
        container.addView(grid)

        // Блок "СИЛА"
        val powerLabel = TextView(this).apply {
            text = "СИЛА"
            textSize = 13f
            setTextColor(Color.parseColor("#8D99AE"))
            setPadding(15, 25, 0, 15)
        }
        container.addView(powerLabel)

        val powerRow = createRoundedBox("#1B263B", 35f).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(15, 15, 15, 15)
        }

        val intensities = listOf("Легкий", "Звичайний", "Сильний")
        intensities.forEachIndexed { index, textLabel ->
            val tab = TextView(this).apply {
                text = textLabel
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(10, 25, 10, 25)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    selectedIntensity = index
                    updateSelectionUI()
                    if (mainSwitch.isChecked) saveAndUpdateService(true)
                }
            }
            intensityButtons.add(tab)
            powerRow.addView(tab)
        }
        container.addView(powerRow)

        // Блок "ДЕТАЛІ СНІГУ ТА ДЕКОР"
        val detailsLabel = TextView(this).apply {
            text = "ДЕТАЛІ ТА ДЕКОР"
            textSize = 13f
            setTextColor(Color.parseColor("#8D99AE"))
            setPadding(15, 35, 0, 15)
        }
        container.addView(detailsLabel)

        val detailsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val btnDrifts = createToggleChip("🏔️ Кучугури", enableDrifts) { active ->
            enableDrifts = active
            if (mainSwitch.isChecked) saveAndUpdateService(true)
        }
        val btnGarland = createToggleChip("💡 Гірлянда", enableGarland) { active ->
            enableGarland = active
            if (mainSwitch.isChecked) saveAndUpdateService(true)
        }
        val btnClean = createRoundedBox("#2B3A4A", 30f).apply {
            gravity = Gravity.CENTER
            setPadding(20, 30, 20, 30)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(10, 0, 0, 0)
            }
            addView(TextView(this@MainActivity).apply {
                text = "🧹 Прибирання"
                setTextColor(Color.WHITE)
                textSize = 13f
                gravity = Gravity.CENTER
            })
            setOnClickListener {
                val intent = Intent(this@MainActivity, OverlayService::class.java).apply {
                    action = "CLEAR_DRIFTS"
                }
                startService(intent)
                Toast.makeText(this@MainActivity, "Сніг прибрано!", Toast.LENGTH_SHORT).show()
            }
        }

        detailsRow.addView(btnDrifts)
        detailsRow.addView(btnGarland)
        detailsRow.addView(btnClean)
        container.addView(detailsRow)

        updateSelectionUI()
        root.addView(container)
        setContentView(root)
    }

    private fun createToggleChip(label: String, initialState: Boolean, onToggle: (Boolean) -> Unit): LinearLayout {
        var state = initialState
        return createRoundedBox(if (state) "#3A86FF" else "#1B263B", 30f).apply {
            gravity = Gravity.CENTER
            setPadding(20, 30, 20, 30)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(0, 0, 10, 0)
            }
            val tv = TextView(this@MainActivity).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 13f
                gravity = Gravity.CENTER
            }
            addView(tv)
            setOnClickListener {
                state = !state
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (state) "#3A86FF" else "#1B263B"))
                    cornerRadius = 30f
                }
                onToggle(state)
            }
        }
    }

    private fun updateSelectionUI() {
        effectButtons.forEach { (id, view) ->
            val bg = view.background as GradientDrawable
            if (id == selectedEffect) {
                bg.setStroke(6, Color.WHITE)
            } else {
                bg.setStroke(0, Color.TRANSPARENT)
            }
        }

        intensityButtons.forEachIndexed { index, textView ->
            if (index == selectedIntensity) {
                textView.background = GradientDrawable().apply {
                    setColor(Color.parseColor("#3A86FF"))
                    cornerRadius = 25f
                }
                textView.setTextColor(Color.WHITE)
            } else {
textView.background = null
textView.setTextColor(Color.parseColor("#A0B2C6"))
}
}
}
private fun saveAndUpdateService(start: Boolean) {
getSharedPreferences("EffectsPrefs", Context.MODE_PRIVATE).edit()
.putString("effect", selectedEffect)
.putInt("intensity", selectedIntensity)
.putBoolean("drifts", enableDrifts)
.putBoolean("garland", enableGarland)
.putBoolean("running", start)
.apply()
val intent = Intent(this, OverlayService::class.java)
if (start) {
intent.action = "UPDATE_CONFIG"
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
startForegroundService(intent)
} else {
startService(intent)
}
} else {
stopService(intent)
}
}
private fun createRoundedBox(hexColor: String, radius: Float): LinearLayout {
return LinearLayout(this).apply {
background = GradientDrawable().apply {
setColor(Color.parseColor(hexColor))
cornerRadius = radius
}
}
}
}
