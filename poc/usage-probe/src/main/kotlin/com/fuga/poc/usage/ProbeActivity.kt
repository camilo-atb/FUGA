package com.fuga.poc.usage

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/** Plain activity used only as "the FUGA probe" foreground app in switch scenarios. */
class ProbeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = "FUGA probe (PoC)"; textSize = 24f; setPadding(48, 96, 48, 48) })
    }
}
