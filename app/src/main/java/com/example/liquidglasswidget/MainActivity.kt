package com.example.liquidglasswidget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView

/**
 * Not the widget itself — just a one-time setup screen, since a home-screen
 * widget has no way to request permissions on its own. Its only job is to
 * send the user to the system's Notification Access screen, where they pick
 * this app, and to point them at the home-screen widget picker afterwards.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<TextView>(R.id.instructions).text = getString(R.string.main_instructions)

        findViewById<Button>(R.id.grant_access_button).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }
}
