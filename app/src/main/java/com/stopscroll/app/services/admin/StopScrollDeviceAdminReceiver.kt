package com.stopscroll.app.services.admin

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast

class StopScrollDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(
            context,
            "StopScroll Uninstall Protection is now active",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling Uninstall Protection allows StopScroll to be removed during a doom-scrolling urge. Stay strong!"
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(
            context,
            "StopScroll Uninstall Protection disabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context, StopScrollDeviceAdminReceiver::class.java)
        }
    }
}
