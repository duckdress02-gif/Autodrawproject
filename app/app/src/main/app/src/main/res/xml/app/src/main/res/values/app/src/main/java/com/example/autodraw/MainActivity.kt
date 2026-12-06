package com.example.autodraw

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var sw: Switch
    private var syncing = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(60, 60, 60, 60) }
        root.addView(TextView(this).apply { text = "Auto Draw"; textSize = 28f; gravity = Gravity.CENTER })
        sw = Switch(this).apply { text = "ON / OFF   "; textSize = 20f; setPadding(0, 60, 0, 0) }
        root.addView(sw)
        root.addView(TextView(this).apply {
            text = "\nON korle Accessibility-te \"Auto Draw\" enable korte hobe (ekbar-i)."
            gravity = Gravity.CENTER
        })
        setContentView(root)
        sw.setOnCheckedChangeListener { _, on ->
            if (syncing) return@setOnCheckedChangeListener
            if (on) {
                val s = DrawService.instance
                if (s == null) {
                    Toast.makeText(this, "Accessibility-te Auto Draw ON korun", Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    setSwitch(false)
                } else s.showFloating()
            } else DrawService.instance?.hideAll()
        }
    }

    override fun onResume() {
        super.onResume()
        setSwitch(DrawService.instance?.isShowing() == true)
    }

    private fun setSwitch(v: Boolean) { syncing = true; sw.isChecked = v; syncing = false }
}
