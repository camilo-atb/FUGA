package com.fuga.poc.notif

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

// Control surface for adb: am broadcast -n com.fuga.poc.notif/.CtlReceiver --es cmd <name> [--es ch .. --ei id .. --es body .. --ez big .. --el timeout ..]
class CtlReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        when (i.getStringExtra("cmd")) {
            "channels" -> N7.ensureChannels(ctx)
            "delchannels" -> N7.deleteChannels(ctx)
            "post" -> N7.post(ctx, i.getStringExtra("ch") ?: "def", i.getIntExtra("id", 1),
                i.getStringExtra("body") ?: "short", i.getBooleanExtra("big", false), i.getLongExtra("timeout", 0L))
            "cancel" -> { N7.nm(ctx).cancel(i.getIntExtra("id", 1)); N7.log(ctx, "cancel", "id=${i.getIntExtra("id", 1)}") }
            "cancelall" -> { N7.nm(ctx).cancelAll(); N7.log(ctx, "cancelall") }
            "active" -> N7.listActive(ctx, i.getStringExtra("label") ?: "")
            "state" -> N7.state(ctx)
            "mark" -> N7.log(ctx, "mark", i.getStringExtra("label") ?: "")
            "clearlog" -> java.io.File(ctx.filesDir, "n7.log").delete()
        }
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val id = i.getIntExtra("id", -1)
        when (i.action) {
            N7.ACT_LATER -> { N7.log(ctx, "action", "name=later id=$id"); N7.nm(ctx).cancel(id) }
            N7.ACT_NOTNOW -> { N7.log(ctx, "action", "name=notnow id=$id"); N7.nm(ctx).cancel(id) }
            N7.ACT_DISMISS -> N7.log(ctx, "dismiss_intent", "id=$id")
        }
    }
}

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        l.addView(TextView(this).apply { text = "PoC-7 probe (main)"; textSize = 20f })
        l.addView(Button(this).apply {
            text = "Calibration button"; textSize = 24f
            layoutParams = LinearLayout.LayoutParams(-1, 600)
            setOnClickListener { N7.log(this@MainActivity, "calib_click") }
        })
        setContentView(l)
    }

    override fun onResume() {
        super.onResume()
        N7.log(this, "main_resumed")
        if (intent.getBooleanExtra("askperm", false)) {
            intent.removeExtra("askperm")
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
            N7.log(this, "perm_requested")
        }
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, r: IntArray) {
        N7.log(this, "perm_result", "granted=${r.firstOrNull() == PackageManager.PERMISSION_GRANTED}")
    }
}

class OptionsActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(TextView(this).apply { text = "Options screen (placeholder)"; textSize = 20f })
        N7.log(this, "options_created", "src=${intent.getStringExtra("src")}")
    }

    override fun onResume() {
        super.onResume()
        val id = intent.getIntExtra("id", -1)
        N7.log(this, "options_resumed", "src=${intent.getStringExtra("src")} id=$id")
        N7.nm(this).cancel(id)
    }
}
