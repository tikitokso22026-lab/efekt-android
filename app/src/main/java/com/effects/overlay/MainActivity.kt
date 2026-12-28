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
    private var selectedIntensity = 1
    private var enableGarland = false
    private var currentLang = "UK"

    private val effectButtons = mutableMapOf<String, LinearLayout>()
    private val intensityButtons = mutableListOf<TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("EffectsPrefs", Context.MODE_PRIVATE)
        selectedEffect = prefs.getString("effect", "SNOW") ?: "SNOW"
        selectedIntensity = prefs.getInt("intensity", 1)
        enableGarland = prefs.getBoolean("garland", false)
        currentLang = prefs.getString("lang", "UK") ?: "UK"
        val isRunning = prefs.getBoolean("running", false)

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1B2A"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(45, 60, 45, 70)
        }

        val langRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, 0, 0, 25)
        }

        val languages = listOf("UK" to "🇺🇦 УКР", "RU" to "🇷🇺 РУС", "EN" to "🇬🇧 ENG")
        for ((code, label) in languages) {
            val langBtn = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(Color.WHITE)
                setPadding(24, 14, 24, 14)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (currentLang == code) "#3A86FF" else "#1B263B"))
                    cornerRadius = 25f
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(10, 0, 0, 0)
                }
                setOnClickListener {
                    if (currentLang != code) {
                        prefs.edit().putString("lang", code).apply()
                        if (mainSwitch.isChecked) saveAndUpdateService(true)
                        recreate()
                    }
                }
            }
            langRow.addView(langBtn)
        }
        container.addView(langRow)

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
            text = when (currentLang) {
                "RU" -> "❄️ Эффекты"
                "EN" -> "❄️ Effects"
                else -> "❄️ Ефекти"
            }
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val subTitleText = TextView(this).apply {
            text = when (currentLang) {
                "RU" -> "Выбери настроение экрана"
                "EN" -> "Choose screen mood"
                else -> "Обери настрій екрана"
            }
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
                        val msg = when (currentLang) {
                            "RU" -> "Разрешите отображение поверх других окон!"
                            "EN" -> "Allow display over other apps!"
                            else -> "Дозвольте відображення поверх інших вікон!"
                        }
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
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

        val effectsData = when (currentLang) {
            "RU" -> listOf(
                Triple("SNOW", "❄️ Снег", "#3A86FF"),
                Triple("RAIN", "🌧️ Дождь", "#2B5876"),
                Triple("SAKURA", "🌸 Сакура", "#C86D98"),
                Triple("STARS", "✨ Звёзды", "#4B3F72"),
                Triple("FIRE", "🔥 Огонь", "#D95D39")
            )
            "EN" -> listOf(
                Triple("SNOW", "❄️ Snow", "#3A86FF"),
                Triple("RAIN", "🌧️ Rain", "#2B5876"),
                Triple("SAKURA", "🌸 Sakura", "#C86D98"),
                Triple("STARS", "✨ Stars", "#4B3F72"),
                Triple("FIRE", "🔥 Fire", "#D95D39")
            )
            else -> listOf(
                Triple("SNOW", "❄️ Сніг", "#3A86FF"),
                Triple("RAIN", "🌧️ Дощ", "#2B5876"),
                Triple("SAKURA", "🌸 Сакура", "#C86D98"),
                Triple("STARS", "✨ Зірки", "#4B3F72"),
                Triple("FIRE", "🔥 Вогонь", "#D95D39")
            )
        }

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

        val powerLabel = TextView(this).apply {
            text = when (currentLang) {
                "RU" -> "СИЛА"
                "EN" -> "INTENSITY"
                else -> "СИЛА"
            }
            textSize = 13f
            setTextColor(Color.parseColor("#8D99AE"))
            setPadding(15, 25, 0, 15)
        }
        container.addView(powerLabel)

        val powerRow = createRoundedBox("#1B263B", 35f).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(15, 15, 15, 15)
        }

        val intensities = when (currentLang) {
            "RU" -> listOf("Лёгкий", "Обычный", "Сильный")
            "EN" -> listOf("Light", "Normal", "Heavy")
            else -> listOf("Легкий", "Звичайний", "Сильний")
        }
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

        val detailsLabel = TextView(this).apply {
            text = when (currentLang) {
                "RU" -> "ДЕКОР"
                "EN" -> "DECOR"
                else -> "ДЕКОР"
            }
            textSize = 13f
            setTextColor(Color.parseColor("#8D99AE"))
            setPadding(15, 35, 0, 15)
        }
        container.addView(detailsLabel)

        val garlandText = when (currentLang) {
            "RU" -> "💡 Гирлянда по краям экрана"
            "EN" -> "💡 Screen edge garland"
            else -> "💡 Гірлянда по краях екрана"
        }

        val btnGarland = createToggleChip(garlandText, enableGarland) { active ->
            enableGarland = active
            saveAndUpdateService(mainSwitch.isChecked)
        }
        container.addView(btnGarland)

        updateSelectionUI()
root.addView(container)
setContentView(root)
}
private fun createToggleChip(label: String, initialState: Boolean, onToggle: (Boolean) -> Unit): LinearLayout {
var state = initialState
return createRoundedBox(if (state) "#3A86FF" else "#1B263B", 35f).apply {
gravity = Gravity.CENTER
setPadding(30, 35, 30, 35)
layoutParams = LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT,
LinearLayout.LayoutParams.WRAP_CONTENT
)
val tv = TextView(this@MainActivity).apply {
text = label
setTextColor(Color.WHITE)
textSize = 15f
gravity = Gravity.CENTER
setTypeface(null, android.graphics.Typeface.BOLD)
}
addView(tv)
setOnClickListener {
state = !state
background = GradientDrawable().apply {
setColor(Color.parseColor(if (state) "#3A86FF" else "#1B263B"))
cornerRadius = 35f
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
