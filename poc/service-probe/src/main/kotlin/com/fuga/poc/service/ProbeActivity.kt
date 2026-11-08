package com.fuga.poc.service

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * DISPOSABLE PoC-4 activity. Extras (adb): act = start | stop | battexempt, sticky = true | false.
 * Starting the service from here is the "visible activity" case.
 */
class ProbeActivity : Activity() {
    private lateinit var info: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 64, 32, 32) }
        info = TextView(this).apply { text = "Service probe"; textSize = 18f }
        root.addView(info)
        fun btn(label: String, onClick: () -> Unit) = Button(this).apply {
            text = label; setOnClickListener { onClick() }; root.addView(this)
        }
        btn("Start (sticky)") { P4.startService(this, "activity_btn", true) }
        btn("Start (not sticky)") { P4.startService(this, "activity_btn", false) }
        btn("Stop") { stopService(Intent(this, MonitorProbeService::class.java)) }
        btn("Battery exemption") { requestExemption() }
        setContentView(root)
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        val ex = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        P4.log(this, "life.tsv", "ACT_RESUME\t${P4.stamp()}\tbattExempt=$ex")
        info.text = "Service probe\nexempt=$ex"
    }

    private fun handle(i: Intent?) {
        when (i?.getStringExtra("act")) {
            "start" -> P4.startService(this, "activity", if (i.hasExtra("sticky")) i.getBooleanExtra("sticky", true) else null)
            "stop" -> stopService(Intent(this, MonitorProbeService::class.java))
            "battexempt" -> requestExemption()
        }
    }

    private fun requestExemption() {
        P4.log(this, "life.tsv", "EXEMPT_REQUEST\t${P4.stamp()}")
        startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
    }
}
